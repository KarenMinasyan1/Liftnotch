package com.liftnotch.app

import android.app.Application

/** Creates the objects that live as long as the app, so rotating or closing the screen doesn't affect them. */
class LiftnotchApplication : Application() {
    val repository by lazy { createWorkoutRepository(this) }
    val activeWorkout by lazy { ActiveWorkout(repository) }
    val restTimer by lazy { RestTimer() }
}
