package com.liftnotch.app

import androidx.health.connect.client.records.ExerciseSessionRecord
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlin.time.toJavaInstant

class ExerciseSessionTest {

    private val start = Instant.parse("2026-12-21T18:00:00Z")
    private val workout =
        SavedWorkout(id = 7, startedAt = start, finishedAt = start + 50.minutes, bodyWeightKg = null, sets = emptyList())

    @Test
    fun becomesAStrengthTrainingSession() {
        val session = assertNotNull(workout.toExerciseSession(ZoneId.of("UTC")))

        assertEquals(ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING, session.exerciseType)
        assertEquals(start.toJavaInstant(), session.startTime)
        assertEquals((start + 50.minutes).toJavaInstant(), session.endTime)
    }

    @Test
    fun hasTheExportIdSoThatARetryReplacesIt() {
        assertEquals(workout.exportId, workout.toExerciseSession(ZoneId.of("UTC"))?.metadata?.clientRecordId)
    }

    @Test
    fun usesTheTimeZoneOffsetOfThatMoment() {
        // Daylight saving time ended in Berlin on this night, at 01:00 UTC
        val beforeTheChange = Instant.parse("2026-10-25T00:30:00Z")
        val session = workout.copy(startedAt = beforeTheChange, finishedAt = beforeTheChange + 60.minutes)
            .toExerciseSession(ZoneId.of("Europe/Berlin"))

        assertEquals(ZoneOffset.ofHours(2), session?.startZoneOffset)
        assertEquals(ZoneOffset.ofHours(1), session?.endZoneOffset)
    }

    @Test
    fun anUnfinishedWorkoutIsNotExported() {
        assertNull(workout.copy(finishedAt = null).toExerciseSession(ZoneId.of("UTC")))
    }
}
