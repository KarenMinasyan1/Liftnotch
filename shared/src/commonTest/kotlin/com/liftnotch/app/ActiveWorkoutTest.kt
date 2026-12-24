package com.liftnotch.app

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.Instant

class ActiveWorkoutTest {

    private val benchPress = Exercise(name = "Bench press", isBodyweight = false)
    private val pullUp = Exercise(name = "Pull-up", isBodyweight = true)
    private val monday = Instant.parse("2026-12-21T18:00:00Z")
    private var now = monday

    private val driver = createTestDriver()
    private val repository = WorkoutRepository(driver)
    private val workout = openApp()

    /** Creating a second one on the same database is like restarting the app. */
    private fun openApp() = ActiveWorkout(
        repository = repository,
        clock = object : Clock {
            override fun now() = this@ActiveWorkoutTest.now
        },
    )

    private fun loggedSets(from: ActiveWorkout = workout): List<LoggedSet> =
        assertIs<WorkoutState.InProgress>(from.state.value).workout.sets

    private fun breakTable(name: String) {
        driver.execute(identifier = null, sql = "ALTER TABLE $name RENAME TO broken_$name", parameters = 0)
    }

    // Starting

    @Test
    fun isIdleAtFirst() {
        assertEquals(WorkoutState.Idle, workout.state.value)
    }

    @Test
    fun startBeginsAnEmptyWorkout() {
        workout.start(bodyWeightKg = 80.0)

        val started = assertIs<WorkoutState.InProgress>(workout.state.value).workout
        assertEquals(monday, started.startedAt)
        assertEquals(80.0, started.bodyWeightKg)
        assertEquals(emptyList(), started.sets)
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

    // Removing sets

    /** Bench press 60 × 8, pull-up × 10, bench press 70 × 3. */
    private fun logThreeSets() {
        workout.start(bodyWeightKg = null)
        workout.logSet(benchPress, weightKg = 60.0, reps = 8)
        workout.logSet(pullUp, weightKg = 0.0, reps = 10)
        workout.logSet(benchPress, weightKg = 70.0, reps = 3)
    }

    @Test
    fun removesOneSetOfAnExercise() {
        logThreeSets()

        assertTrue(workout.removeSet(benchPress, index = 1))

        assertEquals(listOf(8, 10), loggedSets().map { it.set.reps })
        assertEquals(workout.state.value, openApp().state.value)
    }

    @Test
    fun removingTheFirstSetKeepsTheOthersInOrder() {
        logThreeSets()

        assertTrue(workout.removeSet(benchPress, index = 0))

        assertEquals(listOf(10, 3), loggedSets().map { it.set.reps })
        assertEquals(workout.state.value, openApp().state.value)
    }

    @Test
    fun removingASetThatDoesNotExistChangesNothing() {
        logThreeSets()

        assertTrue(workout.removeSet(pullUp, index = 1))
        assertTrue(workout.removeSet(pullUp, index = -1))

        assertEquals(3, loggedSets().size)
    }

    @Test
    fun keepsASetThatCouldNotBeRemoved() {
        logThreeSets()
        breakTable("workout_set")

        assertFalse(workout.removeSet(benchPress, index = 0))

        assertEquals(3, loggedSets().size)
    }

    // Restarting the app

    @Test
    fun continuesAnUnfinishedWorkoutAfterARestart() {
        workout.start(bodyWeightKg = 80.0)
        workout.logSet(benchPress, weightKg = 60.0, reps = 8)

        assertEquals(workout.state.value, openApp().state.value)
        assertEquals(1, loggedSets(from = openApp()).size)
    }

    @Test
    fun canLogMoreSetsAfterARestart() {
        workout.start(bodyWeightKg = null)
        workout.logSet(benchPress, weightKg = 60.0, reps = 8)

        openApp().logSet(benchPress, weightKg = 70.0, reps = 3)

        assertEquals(listOf(8, 3), loggedSets(from = openApp()).map { it.set.reps })
    }

    @Test
    fun isIdleAfterARestartOnceFinishedOrDiscarded() {
        workout.start(bodyWeightKg = null)
        workout.logSet(benchPress, weightKg = 60.0, reps = 8)
        workout.finish()
        assertEquals(WorkoutState.Idle, openApp().state.value)

        workout.start(bodyWeightKg = null)
        workout.discard()
        assertEquals(WorkoutState.Idle, openApp().state.value)
    }

    // Failing to save: the screen must not show something that isn't saved

    @Test
    fun doesNotShowASetThatCouldNotBeSaved() {
        workout.start(bodyWeightKg = null)
        breakTable("workout_set")

        assertEquals(LogSetResult.NotSaved, workout.logSet(benchPress, weightKg = 60.0, reps = 8))
        assertEquals(emptyList(), loggedSets())
    }

    @Test
    fun doesNotStartAWorkoutThatCouldNotBeSaved() {
        breakTable("workout")

        assertFalse(workout.start(bodyWeightKg = null))
        assertEquals(WorkoutState.Idle, workout.state.value)
    }

    @Test
    fun staysInProgressWhenFinishingOrDiscardingCouldNotBeSaved() {
        workout.start(bodyWeightKg = null)
        workout.logSet(benchPress, weightKg = 60.0, reps = 8)
        breakTable("workout")

        assertFalse(workout.finish())
        assertFalse(workout.discard())
        assertEquals(1, loggedSets().size)
    }

    // Ending

    @Test
    fun finishKeepsTheLoggedSets() {
        workout.start(bodyWeightKg = null)
        workout.logSet(benchPress, weightKg = 60.0, reps = 8)

        now = monday + 50.minutes
        workout.finish()

        val finished = assertIs<WorkoutState.Finished>(workout.state.value).workout
        assertEquals(1, finished.sets.size)
        assertEquals(50 * 60, finished.durationSeconds)
    }

    @Test
    fun stateMatchesWhatWasSavedEvenWithAPreciseClock() = runTest {
        now = monday + 123_456_789.nanoseconds
        workout.start(bodyWeightKg = null)
        workout.logSet(benchPress, weightKg = 60.0, reps = 8)
        assertEquals(workout.state.value, openApp().state.value)

        now += 50.minutes
        workout.finish()
        val finished = assertIs<WorkoutState.Finished>(workout.state.value).workout
        assertEquals(listOf(finished), repository.history().first())
    }

    @Test
    fun finishingAnEmptyWorkoutReturnsToIdle() {
        workout.start(bodyWeightKg = null)

        workout.finish()

        assertEquals(WorkoutState.Idle, workout.state.value)
        assertNull(repository.unfinishedWorkout())
    }

    @Test
    fun discardDropsTheWorkout() {
        workout.start(bodyWeightKg = null)
        workout.logSet(benchPress, weightKg = 60.0, reps = 8)

        workout.discard()

        assertEquals(WorkoutState.Idle, workout.state.value)
        assertNull(repository.unfinishedWorkout())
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

    @Test
    fun closingAFinishedWorkoutReturnsToIdle() {
        workout.start(bodyWeightKg = null)
        workout.logSet(benchPress, weightKg = 60.0, reps = 8)
        workout.finish()

        workout.closeFinished()

        assertEquals(WorkoutState.Idle, workout.state.value)
    }

    @Test
    fun closingDoesNotAffectAWorkoutInProgress() {
        workout.start(bodyWeightKg = null)

        workout.closeFinished()

        assertIs<WorkoutState.InProgress>(workout.state.value)
    }

    // Observing

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun observersGetTheCurrentStateAndThenEachChange() = runTest {
        val seen = mutableListOf<String>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            workout.state.collect { state ->
                seen += when (state) {
                    WorkoutState.Idle -> "idle"
                    is WorkoutState.InProgress -> "in progress, ${state.workout.sets.size} sets"
                    is WorkoutState.Finished -> "finished, ${state.workout.sets.size} sets"
                }
            }
        }

        workout.start(bodyWeightKg = null)
        workout.logSet(benchPress, weightKg = 60.0, reps = 8)
        workout.finish()

        assertEquals(listOf("idle", "in progress, 0 sets", "in progress, 1 sets", "finished, 1 sets"), seen)
    }
}
