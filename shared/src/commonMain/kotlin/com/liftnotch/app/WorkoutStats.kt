package com.liftnotch.app

data class PersonalRecords(val heaviestLoadKg: Double, val bestOneRepMaxKg: Double)

/** Epley formula: load x (1 + reps / 30). Null when body weight is unknown. */
val WorkoutSet.estimatedOneRepMaxKg: Double?
    get() {
        val loadKg = load.kilograms ?: return null
        return if (reps == 1) loadKg else loadKg * (1 + reps / 30.0)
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
