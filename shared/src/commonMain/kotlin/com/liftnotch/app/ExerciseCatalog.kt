package com.liftnotch.app

sealed interface AddExerciseResult {
    data class Added(val exercise: Exercise) : AddExerciseResult
    data object MissingName : AddExerciseResult

    /** Has the exercise that already uses this name. Upper and lower case count as the same. */
    data class AlreadyExists(val exercise: Exercise) : AddExerciseResult
    data object NotSaved : AddExerciseResult
}

/** The exercises that come with the app. */
object ExerciseCatalog {
    val exercises: List<Exercise> = listOf(
        Exercise("Back squat", isBodyweight = false),
        Exercise("Barbell row", isBodyweight = false),
        Exercise("Bench press", isBodyweight = false),
        Exercise("Biceps curl", isBodyweight = false),
        Exercise("Deadlift", isBodyweight = false),
        Exercise("Dip", isBodyweight = true),
        Exercise("Lat pulldown", isBodyweight = false),
        Exercise("Leg press", isBodyweight = false),
        Exercise("Overhead press", isBodyweight = false),
        Exercise("Pull-up", isBodyweight = true),
        Exercise("Push-up", isBodyweight = true),
        Exercise("Romanian deadlift", isBodyweight = false),
    )
}
