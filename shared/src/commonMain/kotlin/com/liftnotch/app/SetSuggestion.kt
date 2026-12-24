package com.liftnotch.app

/** For bodyweight exercises, [weightKg] is the weight added on top of body weight. */
data class SetSuggestion(val weightKg: Double, val reps: Int)

/** What to fill in for the next set, so that most sets can be logged with one tap. */
fun SavedWorkout.suggestedSet(exercise: Exercise, history: List<SavedWorkout>): SetSuggestion {
    val lastSet = sets.lastOrNull { it.exercise == exercise }?.set
        ?: lastTime(exercise, history).firstOrNull()
        ?: return SetSuggestion(weightKg = if (exercise.isBodyweight) 0.0 else EMPTY_BAR_KG, reps = 8)

    val weightKg = when (val load = lastSet.load) {
        is Load.Weighted -> load.weightKg
        is Load.Bodyweight -> load.addedKg
    }
    return SetSuggestion(weightKg, lastSet.reps)
}

private const val EMPTY_BAR_KG = 20.0
