package com.liftnotch.app

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class HealthStoreTest {

    @Test
    fun returnsTheBodyWeightWhenFound() = runTest {
        val store = FakeHealthStore(bodyWeight = BodyWeightResult.Found(kilograms = 80.0))

        assertEquals(80.0, store.latestBodyWeightOrNull())
    }

    @Test
    fun bodyWeightIsUnknownWithoutData() = runTest {
        assertNull(FakeHealthStore(bodyWeight = BodyWeightResult.NoData).latestBodyWeightOrNull())
    }

    @Test
    fun bodyWeightIsUnknownWhenReadingFails() = runTest {
        assertNull(FakeHealthStore(bodyWeight = BodyWeightResult.Failed).latestBodyWeightOrNull())
    }

    @Test
    fun doesNotReadFromAStoreThatIsNotAvailable() = runTest {
        for (availability in listOf(HealthAvailability.NeedsUpdate, HealthAvailability.Unavailable)) {
            val store = FakeHealthStore(availability, BodyWeightResult.Found(kilograms = 80.0))

            assertNull(store.latestBodyWeightOrNull())
        }
    }
}
