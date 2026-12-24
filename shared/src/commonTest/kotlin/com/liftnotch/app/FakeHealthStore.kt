package com.liftnotch.app

class FakeHealthStore(
    private val availability: HealthAvailability = HealthAvailability.Available,
    private val bodyWeight: BodyWeightResult = BodyWeightResult.NoData,
) : HealthStore {
    var exportResult = ExportResult.Exported

    /** Every attempt, including the ones that failed. */
    val exportAttempts = mutableListOf<SavedWorkout>()

    override suspend fun availability() = availability
    override suspend fun latestBodyWeight() = bodyWeight
    override suspend fun export(workout: SavedWorkout): ExportResult {
        exportAttempts += workout
        return exportResult
    }
}
