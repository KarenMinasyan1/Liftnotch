package com.liftnotch.app

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class ActiveWorkoutTest {

    private val benchPress = Exercise(name = "Bench press", isBodyweight = false)
    private val pullUp = Exercise(name = "Pull-up", isBodyweight = true)

    private val workout = ActiveWorkout()

    private fun loggedSets(): List<LoggedSet> =
        assertIs<WorkoutState.InProgress>(workout.state.value).sets

    // Starting

    @Test
    fun isIdleAtFirst() {
        assertEquals(WorkoutState.Idle, workout.state.value)
    }

    @Test
    fun startBeginsAnEmptyWorkout() {
        workout.start(bodyWeightKg = null)

        assertEquals(emptyList(), loggedSets())
    }

    @Test
    fun startingAgainKeepsTheCurrentWorkout() {
        workout.start(bodyWeightKg = null)
        workout.logSet(benchPress, weightKg = 60.0, reps = 8)

        workout.start(bodyWeightKg = null)

        assertEquals(1, loggedSets().size)
    }

    // Logging sets

    @Test
    fun logsAWeightedSet() {
        workout.start(bodyWeightKg = 80.0)

        val result = workout.logSet(benchPress, weightKg = 60.0, reps = 8)

        assertEquals(LogSetResult.Logged, result)
        assertEquals(listOf(LoggedSet(benchPress, WorkoutSet(Load.Weighted(60.0), reps = 8))), loggedSets())
    }

    @Test
    fun bodyweightSetUsesBodyWeightPlusAddedWeight() {
        workout.start(bodyWeightKg = 80.0)

        workout.logSet(pullUp, weightKg = 10.0, reps = 5)

        assertEquals(Load.Bodyweight(bodyWeightKg = 80.0, addedKg = 10.0), loggedSets().single().set.load)
    }

    @Test
    fun keepsSetsInTheOrderTheyWereLogged() {
        workout.start(bodyWeightKg = null)

        workout.logSet(benchPress, weightKg = 60.0, reps = 8)
        workout.logSet(benchPress, weightKg = 70.0, reps = 3)

        assertEquals(listOf(8, 3), loggedSets().map { it.set.reps })
    }

    // Invalid input is reported, not thrown

    @Test
    fun reportsInvalidReps() {
        workout.start(bodyWeightKg = null)

        assertEquals(LogSetResult.InvalidReps, workout.logSet(benchPress, weightKg = 60.0, reps = 0))
        assertEquals(emptyList(), loggedSets())
    }

    @Test
    fun reportsInvalidWeight() {
        workout.start(bodyWeightKg = null)

        for (weightKg in listOf(-1.0, Double.NaN, Double.POSITIVE_INFINITY)) {
            assertEquals(LogSetResult.InvalidWeight, workout.logSet(benchPress, weightKg, reps = 8))
        }
        assertEquals(emptyList(), loggedSets())
    }

    @Test
    fun cannotLogASetWithoutAWorkout() {
        assertEquals(LogSetResult.NoActiveWorkout, workout.logSet(benchPress, weightKg = 60.0, reps = 8))
        assertEquals(WorkoutState.Idle, workout.state.value)
    }

    // Ending

    @Test
    fun finishKeepsTheLoggedSets() {
        workout.start(bodyWeightKg = null)
        workout.logSet(benchPress, weightKg = 60.0, reps = 8)

        workout.finish()

        assertEquals(1, assertIs<WorkoutState.Finished>(workout.state.value).sets.size)
    }

    @Test
    fun finishingAnEmptyWorkoutReturnsToIdle() {
        workout.start(bodyWeightKg = null)

        workout.finish()

        assertEquals(WorkoutState.Idle, workout.state.value)
    }

    @Test
    fun discardDropsTheWorkout() {
        workout.start(bodyWeightKg = null)
        workout.logSet(benchPress, weightKg = 60.0, reps = 8)

        workout.discard()

        assertEquals(WorkoutState.Idle, workout.state.value)
    }

    @Test
    fun discardDoesNotRemoveAFinishedWorkout() {
        workout.start(bodyWeightKg = null)
        workout.logSet(benchPress, weightKg = 60.0, reps = 8)
        workout.finish()

        workout.discard()

        assertIs<WorkoutState.Finished>(workout.state.value)
    }

    @Test
    fun canStartANewWorkoutAfterFinishing() {
        workout.start(bodyWeightKg = null)
        workout.logSet(benchPress, weightKg = 60.0, reps = 8)
        workout.finish()

        workout.start(bodyWeightKg = null)

        assertEquals(emptyList(), loggedSets())
    }

    // Observing

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun observersGetTheCurrentStateAndThenEachChange() = runTest {
        val seen = mutableListOf<WorkoutState>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            workout.state.collect { seen += it }
        }

        workout.start(bodyWeightKg = null)
        workout.logSet(benchPress, weightKg = 60.0, reps = 8)
        workout.finish()

        val set = LoggedSet(benchPress, WorkoutSet(Load.Weighted(60.0), reps = 8))
        assertEquals(
            listOf(
                WorkoutState.Idle,
                WorkoutState.InProgress(bodyWeightKg = null),
                WorkoutState.InProgress(bodyWeightKg = null, sets = listOf(set)),
                WorkoutState.Finished(listOf(set)),
            ),
            seen,
        )
    }
}
