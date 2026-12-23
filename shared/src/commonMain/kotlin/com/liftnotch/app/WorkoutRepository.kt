package com.liftnotch.app

import app.cash.sqldelight.db.SqlDriver
import com.liftnotch.app.db.LiftnotchDatabase
import kotlin.time.Instant

data class SavedWorkout(
    val id: Long,
    val startedAt: Instant,
    val bodyWeightKg: Double?,
    val sets: List<LoggedSet>,
)

/** The only way to reach the database. */
class WorkoutRepository internal constructor(driver: SqlDriver) {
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

    fun finishWorkout(workoutId: Long, finishedAt: Instant) {
        database.workoutQueries.finish(finishedAt = finishedAt.toEpochMilliseconds(), id = workoutId)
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

    private fun setsOf(workoutId: Long): List<LoggedSet> =
        database.workoutSetQueries.forWorkout(workoutId) { name, isBodyweight, weightKg, bodyWeightKg, reps ->
            val load = if (isBodyweight) Load.Bodyweight(bodyWeightKg, addedKg = weightKg) else Load.Weighted(weightKg)
            LoggedSet(Exercise(name, isBodyweight), WorkoutSet(load, reps.toInt()))
        }.executeAsList()
}
