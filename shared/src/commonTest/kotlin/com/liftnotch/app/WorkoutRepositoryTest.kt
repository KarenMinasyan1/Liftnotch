package com.liftnotch.app

import com.liftnotch.app.db.LiftnotchDatabase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertNotNull
import kotlin.test.assertNull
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
