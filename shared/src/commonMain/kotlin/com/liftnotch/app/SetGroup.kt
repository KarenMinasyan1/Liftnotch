package com.liftnotch.app

/** Sets in a row with the same load, for showing them briefly: "60 kg × 8, 8, 7". */
data class SetGroup(val load: Load, val reps: List<Int>)

fun List<WorkoutSet>.groupedByLoad(): List<SetGroup> =
    fold(emptyList()) { groups, set ->
        val last = groups.lastOrNull()
        if (last?.load == set.load) {
            groups.dropLast(1) + last.copy(reps = last.reps + set.reps)
        } else {
            groups + SetGroup(set.load, listOf(set.reps))
        }
    }
