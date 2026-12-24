package com.liftnotch.app

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.db.SqlDriver
import com.liftnotch.app.db.FinishedSets
import com.liftnotch.app.db.LiftnotchDatabase
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlin.time.Instant

data class SavedWorkout(
    val id: Long,
    val startedAt: Instant,
    /** Null while the workout is in progress. */
    val finishedAt: Instant? = null,
    val bodyWeightKg: Double?,
    val sets: List<LoggedSet>,
    /** Whether the workout is in the phone's health app. */
    val isExported: Boolean = false,
)

/**
 * Identifies this workout in the phone's health app. Built from the start time and not from the
 * database id, because ids start at 1 again after reinstalling, while the health app keeps old workouts.
 */
val SavedWorkout.exportId: String
    get() = "workout-${startedAt.toEpochMilliseconds()}"

val SavedWorkout.durationSeconds: Long?
    get() = finishedAt?.let { (it - startedAt).inWholeSeconds }

/** The only way to reach the database. */
class WorkoutRepository internal constructor(
    driver: SqlDriver,
    /** Reading the history can take a while, so it doesn't happen on the main thread. */
    private val readDispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    private val database = LiftnotchDatabase(driver)

    /** Returns the new workout's id. Fails if another workout is still unfinished. */
    fun startWorkout(startedAt: Instant, bodyWeightKg: Double?): Long =
        database.transactionWithResult {
            database.workoutQueries.insert(startedAt.toEpochMilliseconds(), bodyWeightKg)
            database.workoutQueries.lastInsertedId().executeAsOne()
        }

    fun addSet(workoutId: Long, loggedSet: LoggedSet) {
        val (exercise, set) = loggedSet
        val load = set.load

        database.transaction {
            database.exerciseQueries.insertIfNew(exercise.name, exercise.isBodyweight)
            database.workoutSetQueries.insert(
                workout_id = workoutId,
                exercise_id = database.exerciseQueries.idByName(exercise.name).executeAsOne(),
                weight_kg = when (load) {
                    is Load.Weighted -> load.weightKg
                    is Load.Bodyweight -> load.addedKg
                },
                body_weight_kg = when (load) {
                    is Load.Weighted -> null
                    is Load.Bodyweight -> load.bodyWeightKg
                },
                reps = set.reps.toLong(),
            )
        }
    }

    /** [position] counts from 0, in the order the sets were logged. */
    fun removeSet(workoutId: Long, position: Int) {
        database.workoutSetQueries.deleteAt(workoutId = workoutId, position = position.toLong())
    }

    fun finishWorkout(workoutId: Long, finishedAt: Instant) {
        database.workoutQueries.finish(finishedAt = finishedAt.toEpochMilliseconds(), id = workoutId)
    }

    fun markExported(workoutId: Long) {
        database.workoutQueries.markExported(workoutId)
    }

    /** Also deletes its sets. */
    fun deleteWorkout(workoutId: Long) {
        database.workoutQueries.delete(workoutId)
    }

    /** The workout to offer for resuming after the app was closed or killed. */
    fun unfinishedWorkout(): SavedWorkout? {
        val workout = database.workoutQueries.unfinished().executeAsOneOrNull() ?: return null
        return SavedWorkout(
            id = workout.id,
            startedAt = Instant.fromEpochMilliseconds(workout.started_at),
            bodyWeightKg = workout.body_weight_kg,
            sets = setsOf(workout.id),
        )
    }

    /** Finished workouts, newest first. Emits a new list whenever the database changes. */
    fun history(): Flow<List<SavedWorkout>> =
        database.historyQueries.finishedSets()
            .asFlow()
            .mapToList(readDispatcher)
            .map { rows -> rows.groupBy { it.workout_id }.values.map(::toWorkout) }
            .flowOn(readDispatcher)

    /** The built-in exercises and the user's own, by name. Emits a new list when one is added. */
    fun exercises(): Flow<List<Exercise>> =
        database.exerciseQueries.all(::Exercise)
            .asFlow()
            .mapToList(readDispatcher)
            .map(::withBuiltIn)
            .flowOn(readDispatcher)

    fun addExercise(name: String, isBodyweight: Boolean): AddExerciseResult {
        val exercise = Exercise(name.trim(), isBodyweight)
        if (exercise.name.isEmpty()) return AddExerciseResult.MissingName

        // Each platform's database driver has its own exception type.
        return try {
            val existing = withBuiltIn(database.exerciseQueries.all(::Exercise).executeAsList())
                .firstOrNull { it.name.equals(exercise.name, ignoreCase = true) }
            if (existing != null) return AddExerciseResult.AlreadyExists(existing)

            database.exerciseQueries.insertIfNew(exercise.name, exercise.isBodyweight)
            AddExerciseResult.Added(exercise)
        } catch (e: Exception) {
            AddExerciseResult.NotSaved
        }
    }

    /** Built-in exercises are also in the database once they have been used. */
    private fun withBuiltIn(saved: List<Exercise>): List<Exercise> =
        (ExerciseCatalog.exercises + saved).distinctBy { it.name }.sortedBy { it.name.lowercase() }

    private fun toWorkout(rows: List<FinishedSets>): SavedWorkout {
        val workout = rows.first()
        return SavedWorkout(
            id = workout.workout_id,
            startedAt = Instant.fromEpochMilliseconds(workout.started_at),
            finishedAt = Instant.fromEpochMilliseconds(workout.finished_at),
            bodyWeightKg = workout.workout_body_weight_kg,
            isExported = workout.is_exported,
            sets = rows.map { toLoggedSet(it.name, it.is_bodyweight, it.weight_kg, it.body_weight_kg, it.reps) },
        )
    }

    private fun setsOf(workoutId: Long): List<LoggedSet> =
        database.workoutSetQueries.forWorkout(workoutId, ::toLoggedSet).executeAsList()

    private fun toLoggedSet(
        name: String,
        isBodyweight: Boolean,
        weightKg: Double,
        bodyWeightKg: Double?,
        reps: Long,
    ): LoggedSet {
        val load = if (isBodyweight) Load.Bodyweight(bodyWeightKg, addedKg = weightKg) else Load.Weighted(weightKg)
        return LoggedSet(Exercise(name, isBodyweight), WorkoutSet(load, reps.toInt()))
    }
}
