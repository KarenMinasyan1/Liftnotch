package com.liftnotch.app

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Copies finished workouts to the phone's health app. Our own database stays the source of truth. */
class WorkoutExporter(private val repository: WorkoutRepository, private val healthStore: HealthStore) {
    /** Two exports at the same time would both see the same pending workouts. */
    private val mutex = Mutex()

    /**
     * Exports every finished workout that isn't in the health app yet, oldest first.
     * Call it after finishing a workout and when the app starts, so failed exports are tried again.
     */
    suspend fun exportPending() {
        mutex.withLock {
            if (healthStore.availability() != HealthAvailability.Available) return

            val pending = repository.history().first().filter { !it.isExported }
            for (workout in pending.asReversed()) {
                when (healthStore.export(workout)) {
                    ExportResult.Exported -> markExported(workout)
                    ExportResult.NotPermitted -> return
                    ExportResult.Failed -> continue
                }
            }
        }
    }

    private fun markExported(workout: SavedWorkout) {
        try {
            repository.markExported(workout.id)
        } catch (e: Exception) {
            // It will be exported again next time, and the health app recognizes it by its export id
        }
    }
}
