package com.liftnotch.app

data class ExerciseSummary(val exercise: Exercise, val sets: List<WorkoutSet>, val records: PersonalRecords?)

data class WorkoutSummary(val totalVolumeKg: Double, val exercises: List<ExerciseSummary>)

/** The workout so far, grouped by exercise. Exercises are in the order they were first done. */
fun SavedWorkout.summary(): WorkoutSummary =
    WorkoutSummary(
        totalVolumeKg = sets.map { it.set }.totalVolumeKg(),
        exercises = sets
            .groupBy({ it.exercise }, { it.set })
            .map { (exercise, sets) -> ExerciseSummary(exercise, sets, sets.personalRecords()) },
    )
