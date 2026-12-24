package com.liftnotch.app

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class ExercisesTest {

    private val driver = createTestDriver()
    private val repository = WorkoutRepository(driver)
    private val hipThrust = Exercise("Hip thrust", isBodyweight = false)

    @Test
    fun startsWithTheBuiltInExercises() = runTest {
        assertEquals(ExerciseCatalog.exercises, repository.exercises().first())
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun anAddedExerciseAppearsInAlphabeticalOrder() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val repository = WorkoutRepository(driver, dispatcher)
        val seen = mutableListOf<List<Exercise>>()
        backgroundScope.launch(dispatcher) { repository.exercises().collect { seen += it } }

        assertEquals(AddExerciseResult.Added(hipThrust), repository.addExercise("Hip thrust", isBodyweight = false))

        val names = seen.last().map { it.name }
        assertEquals("Hip thrust", names[names.indexOf("Dip") + 1])
        assertEquals(ExerciseCatalog.exercises.size + 1, names.size)
    }

    @Test
    fun doingABuiltInExerciseDoesNotListItTwice() = runTest {
        val id = repository.startWorkout(Instant.fromEpochMilliseconds(0), bodyWeightKg = null)
        repository.addSet(id, LoggedSet(ExerciseCatalog.exercises.first(), WorkoutSet(Load.Weighted(60.0), reps = 8)))

        assertEquals(ExerciseCatalog.exercises, repository.exercises().first())
    }

    @Test
    fun ignoresSpacesAroundTheName() {
        assertEquals(AddExerciseResult.Added(hipThrust), repository.addExercise("  Hip thrust \n", isBodyweight = false))
    }

    @Test
    fun aNameIsRequired() {
        assertEquals(AddExerciseResult.MissingName, repository.addExercise("  ", isBodyweight = false))
    }

    @Test
    fun aNameCanOnlyBeUsedOnce() = runTest {
        repository.addExercise("Hip thrust", isBodyweight = false)

        assertEquals(AddExerciseResult.AlreadyExists(hipThrust), repository.addExercise("hip THRUST", isBodyweight = true))
        val builtIn = Exercise("Bench press", isBodyweight = false)
        assertEquals(AddExerciseResult.AlreadyExists(builtIn), repository.addExercise("bench press", isBodyweight = true))
        assertEquals(ExerciseCatalog.exercises.size + 1, repository.exercises().first().size)
    }

    @Test
    fun reportsAnExerciseThatCouldNotBeSaved() {
        driver.execute(identifier = null, sql = "ALTER TABLE exercise RENAME TO broken_exercise", parameters = 0)

        assertEquals(AddExerciseResult.NotSaved, repository.addExercise("Hip thrust", isBodyweight = false))
    }
}
