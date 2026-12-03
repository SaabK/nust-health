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
        /** Required to use the app at all. */
        val PERMISSIONS = setOf(
            HealthPermission.getReadPermission(StepsRecord::class)
        )

        /** Optional: lets the background worker read steps while the app is closed. */
        const val BACKGROUND_PERMISSION = "android.permission.health.READ_HEALTH_DATA_IN_BACKGROUND"
    }

    fun getAvailabilityStatus(): Int = HealthConnectClient.getSdkStatus(context)

    fun isAvailable(): Boolean = getAvailabilityStatus() == HealthConnectClient.SDK_AVAILABLE

    fun getClient(): HealthConnectClient = HealthConnectClient.getOrCreate(context)

    suspend fun hasPermissions(): Boolean {
        val granted = getClient().permissionController.getGrantedPermissions()
        return granted.containsAll(PERMISSIONS)
    }

    suspend fun hasBackgroundPermission(): Boolean {
        return getClient().permissionController.getGrantedPermissions().contains(BACKGROUND_PERMISSION)
    }

    suspend fun readTodaySteps(): Long {
        return readStepsForDate(LocalDate.now())
    }

    suspend fun readStepsForDate(date: LocalDate): Long {
        val zoneId = ZoneId.systemDefault()
        val startOfDay = date.atStartOfDay(zoneId).toInstant()
        val endOfDay = date.plusDays(1).atStartOfDay(zoneId).toInstant()

        val request = AggregateRequest(
            metrics = setOf(StepsRecord.COUNT_TOTAL),
            timeRangeFilter = TimeRangeFilter.between(startOfDay, endOfDay)
        )

        val result: AggregationResult = getClient().aggregate(request)
        return result[StepsRecord.COUNT_TOTAL] ?: 0L
    }
}