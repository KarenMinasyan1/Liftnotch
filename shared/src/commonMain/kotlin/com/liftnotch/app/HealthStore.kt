package com.liftnotch.app

/** The phone's health database: HealthKit on iOS, Health Connect on Android. Each app provides its own. */
interface HealthStore {
    suspend fun availability(): HealthAvailability
    suspend fun latestBodyWeight(): BodyWeightResult

    /** Exporting the same [SavedWorkout.exportId] again must not create a duplicate. */
    suspend fun export(workout: SavedWorkout): ExportResult
}

enum class HealthAvailability { Available, NeedsUpdate, Unavailable }

enum class ExportResult { Exported, NotPermitted, Failed }

sealed interface BodyWeightResult {
    data class Found(val kilograms: Double) : BodyWeightResult

    /** Nothing recorded, or no permission: HealthKit doesn't tell us which. */
    data object NoData : BodyWeightResult
    data object Failed : BodyWeightResult
}

/** Null when body weight is unknown for any reason. The workout works without it. */
suspend fun HealthStore.latestBodyWeightOrNull(): Double? {
    if (availability() != HealthAvailability.Available) return null

    return when (val result = latestBodyWeight()) {
        is BodyWeightResult.Found -> result.kilograms
        BodyWeightResult.NoData, BodyWeightResult.Failed -> null
    }
}
