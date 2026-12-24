package com.liftnotch.app

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class WorkoutExporterTest {

    private val monday = Instant.parse("2026-12-21T18:00:00Z")
    private val repository = WorkoutRepository(createTestDriver())
    private val healthStore = FakeHealthStore()
    private val exporter = WorkoutExporter(repository, healthStore)

    private fun finishWorkout(day: Int = 0): Long {
        val id = startWorkout(day)
        repository.finishWorkout(id, finishedAt = monday + day.days + 50.minutes)
        return id
    }

    private fun startWorkout(day: Int = 0): Long {
        val id = repository.startWorkout(startedAt = monday + day.days, bodyWeightKg = null)
        val bench = Exercise("Bench press", isBodyweight = false)
        repository.addSet(id, LoggedSet(bench, WorkoutSet(Load.Weighted(60.0), reps = 8)))
        return id
    }

    private suspend fun exportedIds() = repository.history().first().filter { it.isExported }.map { it.id }

    @Test
    fun exportsEachWorkoutOnlyOnce() = runTest {
        val id = finishWorkout()

        exporter.exportPending()
        exporter.exportPending()

        assertEquals(listOf(id), healthStore.exportAttempts.map { it.id })
        assertEquals(listOf(id), exportedIds())
    }

    @Test
    fun exportsTheOldestWorkoutFirst() = runTest {
        val first = finishWorkout(day = 0)
        val second = finishWorkout(day = 1)

        exporter.exportPending()

        assertEquals(listOf(first, second), healthStore.exportAttempts.map { it.id })
    }

    @Test
    fun triesAFailedExportAgainNextTime() = runTest {
        val id = finishWorkout()
        healthStore.exportResult = ExportResult.Failed
        exporter.exportPending()
        assertEquals(emptyList(), exportedIds())

        healthStore.exportResult = ExportResult.Exported
        exporter.exportPending()

        assertEquals(listOf(id), exportedIds())
    }

    @Test
    fun oneFailedExportDoesNotStopTheOthers() = runTest {
        finishWorkout(day = 0)
        finishWorkout(day = 1)
        healthStore.exportResult = ExportResult.Failed

        exporter.exportPending()

        assertEquals(2, healthStore.exportAttempts.size)
    }

    @Test
    fun stopsWhenExportingIsNotPermitted() = runTest {
        finishWorkout(day = 0)
        finishWorkout(day = 1)
        healthStore.exportResult = ExportResult.NotPermitted

        exporter.exportPending()

        assertEquals(1, healthStore.exportAttempts.size)
        assertEquals(emptyList(), exportedIds())
    }

    @Test
    fun doesNotExportAnUnfinishedWorkout() = runTest {
        startWorkout()

        exporter.exportPending()

        assertEquals(emptyList(), healthStore.exportAttempts)
    }

    @Test
    fun doesNothingWithoutAHealthApp() = runTest {
        finishWorkout()
        val unavailable = FakeHealthStore(HealthAvailability.Unavailable)

        WorkoutExporter(repository, unavailable).exportPending()

        assertEquals(emptyList(), unavailable.exportAttempts)
    }

    @Test
    fun exportIdStaysTheSameAndIsDifferentForEachWorkout() = runTest {
        finishWorkout(day = 0)
        finishWorkout(day = 1)

        val (second, first) = repository.history().first()
        assertNotEquals(first.exportId, second.exportId)

        // After reinstalling, database ids start at 1 again, but the health app still has the old workouts
        val reinstalled = WorkoutRepository(createTestDriver())
        val id = reinstalled.startWorkout(startedAt = monday + 1.days, bodyWeightKg = null)
        assertEquals(first.id, id)
        assertEquals(second.exportId, reinstalled.unfinishedWorkout()?.exportId)
    }
}
