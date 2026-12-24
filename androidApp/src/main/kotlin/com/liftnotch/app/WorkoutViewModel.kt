package com.liftnotch.app

import android.app.Application
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Connects the shared workout code to Compose. The rules live in the shared module; this only passes things along. */
class WorkoutViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as LiftnotchApplication
    private val workout = app.activeWorkout
    private val restTimer = app.restTimer
    private val healthStore = app.healthStore

    val state: StateFlow<WorkoutState> = workout.state
    val restSeconds: StateFlow<Int> = restTimer.remainingSeconds

    /** Finished workouts, newest first. Null until they are loaded. */
    val history: StateFlow<List<SavedWorkout>?> =
        app.repository.history().stateIn(viewModelScope, whileVisible, null)

    /** The built-in exercises and the user's own. */
    val exercises: StateFlow<List<Exercise>> =
        app.repository.exercises().stateIn(viewModelScope, whileVisible, ExerciseCatalog.exercises)

    private val _healthAvailability = MutableStateFlow(HealthAvailability.Unavailable)
    val healthAvailability: StateFlow<HealthAvailability> = _healthAvailability.asStateFlow()

    private val _errorMessage = MutableStateFlow<Int?>(null)

    /** A string resource. */
    val errorMessage: StateFlow<Int?> = _errorMessage.asStateFlow()

    /** The user may have changed something in Health Connect while the app was in the background. */
    fun onResume() {
        viewModelScope.launch { _healthAvailability.value = healthStore.availability() }
        app.exportPending()
    }

    suspend fun needsHealthPermission(): Boolean =
        healthStore.availability() == HealthAvailability.Available && !healthStore.hasAllPermissions()

    fun start() {
        viewModelScope.launch {
            val bodyWeightKg = healthStore.latestBodyWeightOrNull()
            showErrorUnless(workout.start(bodyWeightKg), R.string.error_start)
        }
    }

    /** Returns true if the set was logged. */
    fun logSet(exercise: Exercise, weightKg: Double, reps: Int): Boolean {
        _errorMessage.value = when (workout.logSet(exercise, weightKg, reps)) {
            LogSetResult.Logged -> {
                restTimer.start(REST_SECONDS)
                return true
            }
            LogSetResult.InvalidReps -> R.string.error_reps
            LogSetResult.InvalidWeight -> R.string.error_weight
            LogSetResult.NotSaved -> R.string.error_set_not_saved
            LogSetResult.NoActiveWorkout -> R.string.error_no_workout
        }
        return false
    }

    /** [index] counts only the sets of [exercise]. */
    fun removeSet(exercise: Exercise, index: Int) {
        showErrorUnless(workout.removeSet(exercise, index), R.string.error_set_not_removed)
    }

    fun addExercise(name: String, isBodyweight: Boolean): AddExerciseResult =
        app.repository.addExercise(name, isBodyweight)

    fun skipRest() {
        restTimer.stop()
    }

    fun finish() {
        val finished = workout.finish()
        if (finished) {
            restTimer.stop()
            app.exportPending()
        }
        showErrorUnless(finished, R.string.error_finish)
    }

    fun discard() {
        val discarded = workout.discard()
        if (discarded) restTimer.stop()
        showErrorUnless(discarded, R.string.error_discard)
    }

    fun closeSummary() {
        workout.closeFinished()
    }

    fun errorShown() {
        _errorMessage.value = null
    }

    private fun showErrorUnless(succeeded: Boolean, @StringRes message: Int) {
        if (!succeeded) _errorMessage.value = message
    }
}

/** Stops reading the database when the app is in the background, but not during a rotation. */
private val whileVisible = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000)
