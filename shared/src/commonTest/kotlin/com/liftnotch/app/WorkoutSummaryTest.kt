package com.liftnotch.app

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

class WorkoutSummaryTest {

    private val benchPress = Exercise("Bench press", isBodyweight = false)
    private val pullUp = Exercise("Pull-up", isBodyweight = true)

    private fun workout(vararg sets: LoggedSet) =
        SavedWorkout(id = 1, startedAt = Instant.fromEpochSeconds(0), bodyWeightKg = null, sets = sets.toList())

    @Test
    fun groupsSetsByExerciseInTheOrderTheyWereFirstDone() {
        val pullUps = WorkoutSet(Load.Bodyweight(bodyWeightKg = 80.0), reps = 1)
        val bench = WorkoutSet(Load.Weighted(60.0), reps = 1)
        val weightedPullUps = WorkoutSet(Load.Bodyweight(bodyWeightKg = 80.0, addedKg = 10.0), reps = 1)

        val summary = workout(
            LoggedSet(pullUp, pullUps),
            LoggedSet(benchPress, bench),
            LoggedSet(pullUp, weightedPullUps),
        ).summary()

        assertEquals(
            WorkoutSummary(
                totalVolumeKg = 230.0,
                exercises = listOf(
                    ExerciseSummary(
                        pullUp,
                        sets = listOf(pullUps, weightedPullUps),
                        records = PersonalRecords(heaviestLoadKg = 90.0, bestOneRepMaxKg = 90.0),
                    ),
                    ExerciseSummary(
                        benchPress,
                        sets = listOf(bench),
                        records = PersonalRecords(heaviestLoadKg = 60.0, bestOneRepMaxKg = 60.0),
                    ),
                ),
            ),
            summary,
        )
    }

    @Test
    fun hasNoRecordsWhenBodyWeightIsUnknown() {
        val pullUps = WorkoutSet(Load.Bodyweight(bodyWeightKg = null), reps = 10)

        val summary = workout(LoggedSet(pullUp, pullUps)).summary()

        assertEquals(WorkoutSummary(0.0, listOf(ExerciseSummary(pullUp, listOf(pullUps), records = null))), summary)
    }

    @Test
    fun catalogHasBothKindsOfExerciseWithUniqueNames() {
        val exercises = ExerciseCatalog.exercises

        assertTrue(exercises.any { it.isBodyweight })
        assertTrue(exercises.any { !it.isBodyweight })
        assertEquals(exercises.size, exercises.distinctBy { it.name }.size)
    }
}
