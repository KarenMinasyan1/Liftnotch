package com.liftnotch.app

import com.liftnotch.app.db.LiftnotchDatabase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class WorkoutRepositoryTest {

    private val driver = createTestDriver()
    private val repository = WorkoutRepository(driver)

    private val monday = Instant.parse("2026-12-21T18:00:00Z")
    private val benchSet =
        LoggedSet(Exercise("Bench press", isBodyweight = false), WorkoutSet(Load.Weighted(60.0), reps = 8))
    private val pullUp = Exercise("Pull-up", isBodyweight = true)

    @Test
    fun hasNoUnfinishedWorkoutAtFirst() {
        assertNull(repository.unfinishedWorkout())
    }

    @Test
    fun restoresAnUnfinishedWorkout() {
        val id = repository.startWorkout(startedAt = monday, bodyWeightKg = 80.0)
        repository.addSet(id, benchSet)

        assertEquals(
            SavedWorkout(id, startedAt = monday, bodyWeightKg = 80.0, sets = listOf(benchSet)),
            repository.unfinishedWorkout(),
        )
    }

    @Test
    fun setsComeBackUnchangedAndInOrder() {
        val sets = listOf(
            LoggedSet(pullUp, WorkoutSet(Load.Bodyweight(bodyWeightKg = 80.0, addedKg = 10.0), reps = 5)),
            benchSet,
            LoggedSet(pullUp, WorkoutSet(Load.Bodyweight(bodyWeightKg = null), reps = 10)),
        )
        val id = repository.startWorkout(startedAt = monday, bodyWeightKg = null)

        sets.forEach { repository.addSet(id, it) }

        assertEquals(sets, assertNotNull(repository.unfinishedWorkout()).sets)
    }

    @Test
    fun aFinishedWorkoutIsNotOfferedAgain() {
        val id = repository.startWorkout(startedAt = monday, bodyWeightKg = null)

        repository.finishWorkout(id, finishedAt = monday)

        assertNull(repository.unfinishedWorkout())
    }

    @Test
    fun deletingAWorkoutAlsoDeletesItsSets() {
        val id = repository.startWorkout(startedAt = monday, bodyWeightKg = null)
        repository.addSet(id, benchSet)

        repository.deleteWorkout(id)

        assertNull(repository.unfinishedWorkout())
        val setsLeft = LiftnotchDatabase(driver).workoutSetQueries.forWorkout(id).executeAsList()
        assertEquals(emptyList(), setsLeft)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun historyUpdatesWhenAWorkoutIsFinished() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val repository = WorkoutRepository(driver, dispatcher)
        val seen = mutableListOf<List<SavedWorkout>>()
        backgroundScope.launch(dispatcher) { repository.history().collect { seen += it } }
        assertEquals(emptyList(), seen.last())

        val id = repository.startWorkout(startedAt = monday, bodyWeightKg = 80.0)
        repository.addSet(id, benchSet)
        assertEquals(emptyList(), seen.last(), "an unfinished workout isn't history")

        repository.finishWorkout(id, finishedAt = monday + 50.minutes)
        assertEquals(listOf(SavedWorkout(id, monday, monday + 50.minutes, 80.0, listOf(benchSet))), seen.last())
    }

    @Test
    fun historyHasTheNewestWorkoutFirst() = runTest {
        for (day in 0..2) {
            val id = repository.startWorkout(startedAt = monday + day.days, bodyWeightKg = null)
            repeat(day + 1) { repository.addSet(id, benchSet) }
            repository.finishWorkout(id, finishedAt = monday + day.days)
        }

        assertEquals(listOf(3, 2, 1), repository.history().first().map { it.sets.size })
    }

    @Test
    fun allowsOnlyOneUnfinishedWorkout() {
        val first = repository.startWorkout(startedAt = monday, bodyWeightKg = null)

        assertFails { repository.startWorkout(startedAt = monday, bodyWeightKg = null) }

        assertEquals(first, repository.unfinishedWorkout()?.id)
    }

    @Test
    fun rejectsASetForAWorkoutThatDoesNotExist() {
        assertFails { repository.addSet(workoutId = 999, benchSet) }
    }
}
