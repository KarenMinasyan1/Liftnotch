package com.liftnotch.app

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class SetSuggestionTest {

    private val benchPress = Exercise("Bench press", isBodyweight = false)
    private val pullUp = Exercise("Pull-up", isBodyweight = true)

    private fun workout(vararg sets: LoggedSet) =
        SavedWorkout(id = 1, startedAt = Instant.fromEpochSeconds(0), bodyWeightKg = null, sets = sets.toList())

    @Test
    fun repeatsTheLastSetOfTheSameExercise() {
        val workout = workout(
            LoggedSet(benchPress, WorkoutSet(Load.Weighted(60.0), reps = 8)),
            LoggedSet(benchPress, WorkoutSet(Load.Weighted(70.0), reps = 5)),
            LoggedSet(pullUp, WorkoutSet(Load.Bodyweight(bodyWeightKg = 80.0, addedKg = 10.0), reps = 6)),
        )

        assertEquals(SetSuggestion(weightKg = 70.0, reps = 5), workout.suggestedSet(benchPress))
        assertEquals(SetSuggestion(weightKg = 10.0, reps = 6), workout.suggestedSet(pullUp))
    }

    @Test
    fun startsWithAnEmptyBarOrJustBodyWeight() {
        assertEquals(SetSuggestion(weightKg = 20.0, reps = 8), workout().suggestedSet(benchPress))
        assertEquals(SetSuggestion(weightKg = 0.0, reps = 8), workout().suggestedSet(pullUp))
    }
}
