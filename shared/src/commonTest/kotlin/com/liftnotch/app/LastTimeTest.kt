package com.liftnotch.app

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

class LastTimeTest {

    private val benchPress = Exercise("Bench press", isBodyweight = false)
    private val squat = Exercise("Back squat", isBodyweight = false)

    private fun set(kg: Double) = WorkoutSet(Load.Weighted(kg), reps = 8)

    private fun workout(id: Long, day: Long, vararg sets: LoggedSet) =
        SavedWorkout(id, startedAt = Instant.fromEpochSeconds(day * 86_400), bodyWeightKg = null, sets = sets.toList())

    private val first = workout(1, day = 1, LoggedSet(benchPress, set(50.0)))
    private val second = workout(2, day = 2, LoggedSet(benchPress, set(55.0)), LoggedSet(squat, set(80.0)), LoggedSet(benchPress, set(57.5)))
    private val third = workout(3, day = 3, LoggedSet(squat, set(85.0)))
    private val history = listOf(third, second, first)

    @Test
    fun findsTheMostRecentWorkoutWithThatExercise() {
        val today = workout(4, day = 4)

        assertEquals(listOf(set(55.0), set(57.5)), today.lastTime(benchPress, history))
        assertEquals(listOf(set(85.0)), today.lastTime(squat, history))
    }

    @Test
    fun neverComparesAWorkoutWithItself() {
        val sameWorkoutSlightlyLater = first.copy(startedAt = first.startedAt + 1.milliseconds)

        assertEquals(emptyList(), sameWorkoutSlightlyLater.lastTime(benchPress, history = listOf(first)))
    }

    @Test
    fun onlyLooksAtEarlierWorkouts() {
        assertEquals(listOf(set(50.0)), second.lastTime(benchPress, history))
        assertEquals(emptyList(), first.lastTime(benchPress, history))
    }
}
