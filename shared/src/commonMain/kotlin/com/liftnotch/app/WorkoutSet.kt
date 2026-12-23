package com.liftnotch.app

sealed interface Load {
    data class Weighted(val weightKg: Double) : Load

    /** [bodyWeightKg] is null when we don't know the user's body weight. */
    data class Bodyweight(val bodyWeightKg: Double?, val addedKg: Double = 0.0) : Load
}

/** The weight actually lifted, or null when body weight is unknown. */
val Load.kilograms: Double?
    get() = when (this) {
        is Load.Weighted -> weightKg
        is Load.Bodyweight -> bodyWeightKg?.plus(addedKg)
    }

data class WorkoutSet(val load: Load, val reps: Int) {
    val volumeKg: Double?
        get() = load.kilograms?.times(reps)
}
