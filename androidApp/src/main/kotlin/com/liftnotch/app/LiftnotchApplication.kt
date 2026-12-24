package com.liftnotch.app

import android.app.Application
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch

/** Creates the objects that live as long as the app, so rotating or closing the screen doesn't affect them. */
class LiftnotchApplication : Application() {
    val repository by lazy { createWorkoutRepository(this) }
    val activeWorkout by lazy { ActiveWorkout(repository) }
    val restTimer by lazy { RestTimer() }
    val healthStore by lazy { HealthConnectStore(this) }

    private val exporter by lazy { WorkoutExporter(repository, healthStore) }
    private val scope = MainScope()

    /** Copies finished workouts to Health Connect, including any that failed before. */
    fun exportPending() {
        // In the app's scope, so leaving the screen doesn't cancel it
        scope.launch { exporter.exportPending() }
    }
}
