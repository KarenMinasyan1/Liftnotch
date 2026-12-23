package com.liftnotch.app

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class WorkoutStatsTest {

    private fun weighted(kg: Double, reps: Int) = WorkoutSet(Load.Weighted(kg), reps)
    private fun pullUps(bodyWeightKg: Double?, reps: Int) = WorkoutSet(Load.Bodyweight(bodyWeightKg), reps)

    // Total volume

    @Test
    fun totalVolumeAddsUpAllSets() {
        val sets = listOf(weighted(60.0, 8), weighted(70.0, 3))

        assertEquals(690.0, sets.totalVolumeKg())
    }

    @Test
    fun totalVolumeSkipsSetsWithUnknownBodyWeight() {
        val sets = listOf(weighted(60.0, 8), pullUps(bodyWeightKg = null, reps = 10))

        assertEquals(480.0, sets.totalVolumeKg())
    }

    // Estimated one-rep max

    @Test
    fun oneRepMaxIsEstimatedFromReps() {
        val oneRepMax = assertNotNull(weighted(60.0, 8).estimatedOneRepMaxKg)

        assertEquals(76.0, oneRepMax, absoluteTolerance = 0.001)
    }

    @Test
    fun oneRepMaxOfASingleRepIsTheLoadItself() {
        assertEquals(100.0, weighted(100.0, 1).estimatedOneRepMaxKg)
    }

    @Test
    fun oneRepMaxIsUnknownWhenBodyWeightIsUnknown() {
        assertNull(pullUps(bodyWeightKg = null, reps = 10).estimatedOneRepMaxKg)
    }

    // Personal records

    @Test
    fun recordsCanComeFromDifferentSets() {
        val sets = listOf(weighted(60.0, 12), weighted(70.0, 1))

        val records = assertNotNull(sets.personalRecords())

        assertEquals(70.0, records.heaviestLoadKg)
        assertEquals(84.0, records.bestOneRepMaxKg, absoluteTolerance = 0.001)
    }

    @Test
    fun recordsIgnoreSetsWithUnknownBodyWeight() {
        val sets = listOf(pullUps(bodyWeightKg = null, reps = 10), pullUps(bodyWeightKg = 80.0, reps = 1))

        assertEquals(PersonalRecords(heaviestLoadKg = 80.0, bestOneRepMaxKg = 80.0), sets.personalRecords())
    }

    @Test
    fun noRecordsWithoutAnyKnownLoad() {
        assertNull(emptyList<WorkoutSet>().personalRecords())
        assertNull(listOf(pullUps(bodyWeightKg = null, reps = 10)).personalRecords())
    }
}
