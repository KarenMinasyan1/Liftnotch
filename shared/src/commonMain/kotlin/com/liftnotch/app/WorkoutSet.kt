package com.liftnotch.app

sealed interface Load {
    data class Weighted(val weightKg: Double) : Load {
        init {
            require(weightKg >= 0) { "Weight cannot be negative: $weightKg" }
        }
    }

    /** [bodyWeightKg] is null when we don't know the user's body weight. */
    data class Bodyweight(val bodyWeightKg: Double?, val addedKg: Double = 0.0) : Load {
        init {
            require(bodyWeightKg == null || bodyWeightKg >= 0) { "Body weight cannot be negative: $bodyWeightKg" }
            require(addedKg >= 0) { "Added weight cannot be negative: $addedKg" }
        }
    }
}

/** The weight actually lifted, or null when body weight is unknown. */
val Load.kilograms: Double?
    get() = when (this) {
        is Load.Weighted -> weightKg
        is Load.Bodyweight -> bodyWeightKg?.plus(addedKg)
    }

data class WorkoutSet(val load: Load, val reps: Int) {
    init {
        require(reps >= 1) { "A set needs at least 1 rep: $reps" }
    }

    val volumeKg: Double?
        get() = load.kilograms?.times(reps)
}
