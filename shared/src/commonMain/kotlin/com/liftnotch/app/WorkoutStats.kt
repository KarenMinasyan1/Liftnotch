package com.liftnotch.app

data class PersonalRecords(val heaviestLoadKg: Double, val bestOneRepMaxKg: Double)

/** From the Epley formula: each rep adds 1/30 of the load to the estimate. */
private const val EPLEY_REPS = 30.0

/** What could probably be lifted for a single rep. Null when body weight is unknown. */
val WorkoutSet.estimatedOneRepMaxKg: Double?
    get() {
        val loadKg = load.kilograms ?: return null
        return if (reps == 1) loadKg else loadKg * (1 + reps / EPLEY_REPS)
    }

/** Sets with an unknown load are left out. */
fun List<WorkoutSet>.totalVolumeKg(): Double =
    sumOf { it.volumeKg ?: 0.0 }

/** Null when no set has a known load. */
fun List<WorkoutSet>.personalRecords(): PersonalRecords? {
    val heaviestLoadKg = mapNotNull { it.load.kilograms }.maxOrNull() ?: return null
    val bestOneRepMaxKg = mapNotNull { it.estimatedOneRepMaxKg }.maxOrNull() ?: return null
    return PersonalRecords(heaviestLoadKg, bestOneRepMaxKg)
}
