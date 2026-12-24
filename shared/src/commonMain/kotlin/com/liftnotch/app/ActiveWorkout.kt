package com.liftnotch.app

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.time.Clock
import kotlin.time.Instant

data class Exercise(val name: String, val isBodyweight: Boolean)

data class LoggedSet(val exercise: Exercise, val set: WorkoutSet)

sealed interface WorkoutState {
    data object Idle : WorkoutState
    data class InProgress(val workout: SavedWorkout) : WorkoutState
    data class Finished(val workout: SavedWorkout) : WorkoutState
}

sealed interface LogSetResult {
    data object Logged : LogSetResult
    data object NoActiveWorkout : LogSetResult
    data object InvalidReps : LogSetResult
    data object InvalidWeight : LogSetResult

    /** Writing to the database failed, for example because the storage is full. */
    data object NotSaved : LogSetResult
}

/**
 * The workout being logged. Call it from the main thread.
 *
 * Every change is saved before [state] shows it, so the screen never shows something that would
 * be lost. An unfinished workout continues where it left off when the app starts again.
 */
class ActiveWorkout internal constructor(
    private val repository: WorkoutRepository,
    private val clock: Clock,
) {
    constructor(repository: WorkoutRepository) : this(repository, Clock.System)

    private val _state = MutableStateFlow(
        repository.unfinishedWorkout()?.let { WorkoutState.InProgress(it) } ?: WorkoutState.Idle
    )
    val state: StateFlow<WorkoutState> = _state.asStateFlow()

    private val current: SavedWorkout?
        get() = (_state.value as? WorkoutState.InProgress)?.workout

    /**
     * Does nothing if a workout is already in progress, so its sets are never lost.
     * Returns false if the workout could not be saved.
     */
    fun start(bodyWeightKg: Double?): Boolean {
        if (current != null) return true
        val startedAt = now()

        return save {
            val id = repository.startWorkout(startedAt, bodyWeightKg)
            WorkoutState.InProgress(SavedWorkout(id, startedAt, bodyWeightKg = bodyWeightKg, sets = emptyList()))
        }
    }

    /** For bodyweight exercises, [weightKg] is the weight added on top of body weight. */
    fun logSet(exercise: Exercise, weightKg: Double, reps: Int): LogSetResult {
        val workout = current ?: return LogSetResult.NoActiveWorkout
        if (reps < 1) return LogSetResult.InvalidReps
        if (!weightKg.isFinite() || weightKg < 0) return LogSetResult.InvalidWeight

        val load = if (exercise.isBodyweight) {
            Load.Bodyweight(workout.bodyWeightKg, addedKg = weightKg)
        } else {
            Load.Weighted(weightKg)
        }
        val loggedSet = LoggedSet(exercise, WorkoutSet(load, reps))

        val saved = save {
            repository.addSet(workout.id, loggedSet)
            WorkoutState.InProgress(workout.copy(sets = workout.sets + loggedSet))
        }
        return if (saved) LogSetResult.Logged else LogSetResult.NotSaved
    }

    /**
     * Removes a set that was logged by mistake. [index] counts only the sets of [exercise], from 0.
     * Returns false if the change could not be saved.
     */
    fun removeSet(exercise: Exercise, index: Int): Boolean {
        val workout = current ?: return true
        val position = workout.sets.indices.filter { workout.sets[it].exercise == exercise }.getOrNull(index) ?: return true

        return save {
            repository.removeSet(workout.id, position)
            WorkoutState.InProgress(workout.copy(sets = workout.sets.filterIndexed { i, _ -> i != position }))
        }
    }

    /**
     * A workout without sets isn't worth keeping, so it is discarded.
     * Returns false if the change could not be saved.
     */
    fun finish(): Boolean {
        val workout = current ?: return true
        if (workout.sets.isEmpty()) return discard()

        return save {
            val finishedAt = now()
            repository.finishWorkout(workout.id, finishedAt)
            WorkoutState.Finished(workout.copy(finishedAt = finishedAt))
        }
    }

    /** Returns false if the change could not be saved. */
    fun discard(): Boolean {
        val workout = current ?: return true

        return save {
            repository.deleteWorkout(workout.id)
            WorkoutState.Idle
        }
    }

    /** Leaves the summary of a finished workout. */
    fun closeFinished() {
        if (_state.value is WorkoutState.Finished) _state.value = WorkoutState.Idle
    }

    /** In milliseconds, like the database, so the state in memory is exactly what was saved. */
    private fun now(): Instant = Instant.fromEpochMilliseconds(clock.now().toEpochMilliseconds())

    /** Writes to the database and then shows the new state. If writing fails, nothing changes. */
    private fun save(write: () -> WorkoutState): Boolean {
        // Each platform's database driver has its own exception type.
        val newState = try {
            write()
        } catch (e: Exception) {
            return false
        }
        _state.value = newState
        return true
    }
}
