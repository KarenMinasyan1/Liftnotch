package com.liftnotch.app

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class WorkoutSetTest {

    @Test
    fun weightedSetVolumeIsWeightTimesReps() {
        val set = WorkoutSet(load = Load.Weighted(weightKg = 60.0), reps = 8)

        assertEquals(480.0, set.volumeKg)
    }

    @Test
    fun bodyweightSetVolumeUsesBodyWeight() {
        val set = WorkoutSet(load = Load.Bodyweight(bodyWeightKg = 80.0), reps = 10)

        assertEquals(800.0, set.volumeKg)
    }

    @Test
    fun bodyweightSetVolumeIncludesAddedWeight() {
        val set = WorkoutSet(load = Load.Bodyweight(bodyWeightKg = 80.0, addedKg = 20.0), reps = 5)

        assertEquals(500.0, set.volumeKg)
    }

    @Test
    fun volumeIsUnknownWhenBodyWeightIsUnknown() {
        val set = WorkoutSet(load = Load.Bodyweight(bodyWeightKg = null), reps = 10)

        assertNull(set.volumeKg)
    }
}
