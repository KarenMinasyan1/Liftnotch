package com.liftnotch.app

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class SetSuggestionTest {

    private val benchPress = Exercise("Bench press", isBodyweight = false)
    private val pullUp = Exercise("Pull-up", isBodyweight = true)

    private fun workout(vararg sets: LoggedSet) =
        SavedWorkout(id = 1, startedAt = Instant.fromEpochSeconds(0), bodyWeightKg = null, sets = sets.toList())

    private val history = listOf(
        SavedWorkout(
            id = 7, startedAt = Instant.fromEpochSeconds(-100), bodyWeightKg = null,
            sets = listOf(
                LoggedSet(benchPress, WorkoutSet(Load.Weighted(55.0), reps = 9)),
                LoggedSet(benchPress, WorkoutSet(Load.Weighted(55.0), reps = 6)),
            ),
        ),
    )

    @Test
    fun startsLikeLastTime() {
        assertEquals(SetSuggestion(weightKg = 55.0, reps = 9), workout().suggestedSet(benchPress, history))
    }

    @Test
    fun repeatsTheLastSetOfTheSameExercise() {
        val workout = workout(
            LoggedSet(benchPress, WorkoutSet(Load.Weighted(60.0), reps = 8)),
            LoggedSet(benchPress, WorkoutSet(Load.Weighted(70.0), reps = 5)),
            LoggedSet(pullUp, WorkoutSet(Load.Bodyweight(bodyWeightKg = 80.0, addedKg = 10.0), reps = 6)),
        )

        assertEquals(SetSuggestion(weightKg = 70.0, reps = 5), workout.suggestedSet(benchPress, history))
        assertEquals(SetSuggestion(weightKg = 10.0, reps = 6), workout.suggestedSet(pullUp, history))
    }

    @Test
    fun startsWithAnEmptyBarOrJustBodyWeight() {
        assertEquals(SetSuggestion(weightKg = 20.0, reps = 8), workout().suggestedSet(benchPress, history = emptyList()))
        assertEquals(SetSuggestion(weightKg = 0.0, reps = 8), workout().suggestedSet(pullUp, history = emptyList()))
    }
}
