package com.liftnotch.app

import kotlin.test.Test
import kotlin.test.assertEquals

class SetGroupTest {

    private fun set(weightKg: Double, reps: Int) = WorkoutSet(Load.Weighted(weightKg), reps)

    @Test
    fun setsInARowWithTheSameLoadBecomeOneGroup() {
        val sets = listOf(set(60.0, 8), set(60.0, 7), set(65.0, 5))

        assertEquals(
            listOf(SetGroup(Load.Weighted(60.0), reps = listOf(8, 7)), SetGroup(Load.Weighted(65.0), reps = listOf(5))),
            sets.groupedByLoad(),
        )
    }

    @Test
    fun goingBackToALoadStartsANewGroup() {
        val sets = listOf(set(60.0, 8), set(65.0, 5), set(60.0, 6))

        assertEquals(listOf(listOf(8), listOf(5), listOf(6)), sets.groupedByLoad().map { it.reps })
    }

    @Test
    fun noSetsMeansNoGroups() {
        assertEquals(emptyList(), emptyList<WorkoutSet>().groupedByLoad())
    }
}
