package com.liftnotch.app

import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.records.metadata.Device
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import kotlinx.coroutines.CancellationException
import java.time.Instant
import java.time.ZoneId
import kotlin.time.toJavaInstant

/** Gives the shared code access to Health Connect. */
class HealthConnectStore(private val context: Context) : HealthStore {
    /** Only use it when Health Connect is available: creating it fails otherwise. */
    private val client by lazy { HealthConnectClient.getOrCreate(context) }

    override suspend fun availability(): HealthAvailability =
        when (HealthConnectClient.getSdkStatus(context)) {
            HealthConnectClient.SDK_AVAILABLE -> HealthAvailability.Available
            HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> HealthAvailability.NeedsUpdate
            else -> HealthAvailability.Unavailable
        }

    /** Unlike HealthKit, Health Connect tells us exactly what is allowed. */
    suspend fun hasAllPermissions(): Boolean = isAllowed(readWeight) && isAllowed(writeExercise)

    override suspend fun latestBodyWeight(): BodyWeightResult = try {
        if (isAllowed(readWeight)) readLatestWeight() else BodyWeightResult.NoData
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        BodyWeightResult.Failed
    }

    private suspend fun readLatestWeight(): BodyWeightResult {
        val request = ReadRecordsRequest(
            recordType = WeightRecord::class,
            timeRangeFilter = TimeRangeFilter.before(Instant.now()),
            ascendingOrder = false,
            pageSize = 1,
        )
        val latest = client.readRecords(request).records.firstOrNull() ?: return BodyWeightResult.NoData
        return BodyWeightResult.Found(latest.weight.inKilograms)
    }

    override suspend fun export(workout: SavedWorkout): ExportResult = try {
        val session = workout.toExerciseSession(ZoneId.systemDefault())
        when {
            !isAllowed(writeExercise) -> ExportResult.NotPermitted
            session == null -> ExportResult.Failed
            else -> {
                client.insertRecords(listOf(session))
                ExportResult.Exported
            }
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        ExportResult.Failed
    }

    private suspend fun isAllowed(permission: String): Boolean =
        availability() == HealthAvailability.Available &&
            permission in client.permissionController.getGrantedPermissions()

    /** Opens Health Connect, where the user can allow access later. */
    fun settingsIntent(): Intent = Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS)

    /** Before Android 14, Health Connect is an app from the Play Store. */
    fun updateIntent(): Intent =
        Intent(Intent.ACTION_VIEW, "https://play.google.com/store/apps/details?id=$PROVIDER_PACKAGE".toUri())

    companion object {
        private const val PROVIDER_PACKAGE = "com.google.android.apps.healthdata"
        private val readWeight = HealthPermission.getReadPermission(WeightRecord::class)
        private val writeExercise = HealthPermission.getWritePermission(ExerciseSessionRecord::class)

        /** Must match the permissions in AndroidManifest.xml. */
        val permissions = setOf(readWeight, writeExercise)
    }
}

/** Null if the workout isn't finished. */
fun SavedWorkout.toExerciseSession(zone: ZoneId): ExerciseSessionRecord? {
    val start = startedAt.toJavaInstant()
    val end = finishedAt?.toJavaInstant() ?: return null
    return ExerciseSessionRecord(
        startTime = start,
        startZoneOffset = zone.rules.getOffset(start),
        endTime = end,
        endZoneOffset = zone.rules.getOffset(end),
        // Inserting the same client record id again replaces the record, so there are no duplicates
        metadata = Metadata.activelyRecorded(Device(Device.TYPE_PHONE), clientRecordId = exportId),
        exerciseType = ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING,
    )
}
