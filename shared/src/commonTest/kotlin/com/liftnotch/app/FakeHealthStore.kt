package com.liftnotch.app

class FakeHealthStore(
    private val availability: HealthAvailability = HealthAvailability.Available,
    private val bodyWeight: BodyWeightResult = BodyWeightResult.NoData,
) : HealthStore {
    override suspend fun availability() = availability
    override suspend fun latestBodyWeight() = bodyWeight
}
