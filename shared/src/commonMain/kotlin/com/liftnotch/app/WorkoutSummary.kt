package com.liftnotch.app

data class ExerciseSummary(
    val exercise: Exercise,
    val sets: List<WorkoutSet>,
    val records: PersonalRecords?,
    /** Compared with last time. Null if there was no last time, or if a body weight is unknown. */
    val volumeChangeKg: Double? = null,
)

data class WorkoutSummary(
    /** Null if it isn't known for any set, because 0 would mean nothing was lifted. */
    val totalVolumeKg: Double?,
    val exercises: List<ExerciseSummary>,
)

/** The workout so far, grouped by exercise. Exercises are in the order they were first done. */
fun SavedWorkout.summary(history: List<SavedWorkout>): WorkoutSummary =
    WorkoutSummary(
        totalVolumeKg = sets.map { it.set }.filter { it.volumeKg != null }.ifEmpty { null }?.totalVolumeKg(),
        exercises = sets
            .groupBy({ it.exercise }, { it.set })
            .map { (exercise, sets) ->
                ExerciseSummary(
                    exercise = exercise,
                    sets = sets,
                    records = sets.personalRecords(),
                    volumeChangeKg = volumeChange(from = lastTime(exercise, history), to = sets),
                )
            },
    )

private fun volumeChange(from: List<WorkoutSet>, to: List<WorkoutSet>): Double? {
    if (from.isEmpty() || (from + to).any { it.volumeKg == null }) return null
    return to.totalVolumeKg() - from.totalVolumeKg()
}
