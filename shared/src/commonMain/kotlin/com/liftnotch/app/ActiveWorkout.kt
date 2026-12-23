package com.liftnotch.app

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class Exercise(val name: String, val isBodyweight: Boolean)

data class LoggedSet(val exercise: Exercise, val set: WorkoutSet)

sealed interface WorkoutState {
    data object Idle : WorkoutState
    data class InProgress(val bodyWeightKg: Double?, val sets: List<LoggedSet> = emptyList()) : WorkoutState
    data class Finished(val sets: List<LoggedSet>) : WorkoutState
}

sealed interface LogSetResult {
    data object Logged : LogSetResult
    data object NoActiveWorkout : LogSetResult
    data object InvalidReps : LogSetResult
    data object InvalidWeight : LogSetResult
}

/** Holds the workout being logged. Call it from the main thread. */
class ActiveWorkout {
    private val _state = MutableStateFlow<WorkoutState>(WorkoutState.Idle)
    val state: StateFlow<WorkoutState> = _state.asStateFlow()

    /** Does nothing if a workout is already in progress, so its sets are never lost. */
    fun start(bodyWeightKg: Double?) {
        if (_state.value is WorkoutState.InProgress) return
        _state.value = WorkoutState.InProgress(bodyWeightKg)
    }

    /** For bodyweight exercises, [weightKg] is the weight added on top of body weight. */
    fun logSet(exercise: Exercise, weightKg: Double, reps: Int): LogSetResult {
        val workout = _state.value as? WorkoutState.InProgress ?: return LogSetResult.NoActiveWorkout
        if (reps < 1) return LogSetResult.InvalidReps
        if (!weightKg.isFinite() || weightKg < 0) return LogSetResult.InvalidWeight

        val load = if (exercise.isBodyweight) {
            Load.Bodyweight(workout.bodyWeightKg, addedKg = weightKg)
        } else {
            Load.Weighted(weightKg)
        }
        _state.value = workout.copy(sets = workout.sets + LoggedSet(exercise, WorkoutSet(load, reps)))
        return LogSetResult.Logged
    }

    /** A workout without sets has nothing to save, so it goes back to idle. */
    fun finish() {
        val workout = _state.value as? WorkoutState.InProgress ?: return
        _state.value = if (workout.sets.isEmpty()) WorkoutState.Idle else WorkoutState.Finished(workout.sets)
    }

    fun discard() {
        if (_state.value is WorkoutState.InProgress) _state.value = WorkoutState.Idle
    }
}
