package pk.edu.nust.nusthealth.data.health

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.aggregate.AggregationResult
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.time.TimeRangeFilter
import java.time.LocalDate
import java.time.ZoneId

class HealthConnectRepository(private val context: Context) {

    companion object {
        val PERMISSIONS = setOf(
            HealthPermission.getReadPermission(StepsRecord::class)
        )
    }

    fun getAvailabilityStatus(): Int = HealthConnectClient.getSdkStatus(context)

    fun isAvailable(): Boolean = getAvailabilityStatus() == HealthConnectClient.SDK_AVAILABLE

    fun getClient(): HealthConnectClient = HealthConnectClient.getOrCreate(context)

    suspend fun hasPermissions(): Boolean {
        val granted = getClient().permissionController.getGrantedPermissions()
        return granted.containsAll(PERMISSIONS)
    }

    /**
     * Reads today's total step count, aggregated across ALL sources
     * (phone sensor, connected watches, Samsung Health, etc.) --
     * we don't care which device recorded them, just the total.
     *
     * Returns 0 if no steps recorded yet today (not an error case --
     * perfectly normal early in the day).
     */
    suspend fun readTodaySteps(): Long {
        // "Today" = midnight (device's local timezone) until right now.
        val zoneId = ZoneId.systemDefault()
        val startOfDay = LocalDate.now(zoneId).atStartOfDay(zoneId).toInstant()
        val now = java.time.Instant.now()

        val request = AggregateRequest(
            metrics = setOf(StepsRecord.COUNT_TOTAL),
            timeRangeFilter = TimeRangeFilter.between(startOfDay, now)
        )

        val result: AggregationResult = getClient().aggregate(request)

        // If no step records exist for today, this metric simply won't be
        // present in the result -- default to 0 rather than crashing.
        return result[StepsRecord.COUNT_TOTAL] ?: 0L
    }
}