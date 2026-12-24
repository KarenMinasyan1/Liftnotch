package com.liftnotch.app

/**
 * The sets of [exercise] from the last workout before this one that included it.
 * Empty if there is none. [history] has the newest workout first.
 */
fun SavedWorkout.lastTime(exercise: Exercise, history: List<SavedWorkout>): List<WorkoutSet> =
    history
        .filter { it.id != id && it.startedAt < startedAt }
        .map { workout -> workout.sets.filter { it.exercise == exercise } }
        .firstOrNull { it.isNotEmpty() }
        .orEmpty()
        .map { it.set }
