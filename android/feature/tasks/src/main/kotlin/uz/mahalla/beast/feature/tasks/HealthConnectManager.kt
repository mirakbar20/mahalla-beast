package uz.mahalla.beast.feature.tasks

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.time.TimeRangeFilter
import dagger.hilt.android.qualifiers.ApplicationContext
import uz.mahalla.beast.domain.model.Task
import uz.mahalla.beast.domain.model.TaskScope
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import javax.inject.Inject
import javax.inject.Singleton

enum class HealthConnectAvailability { AVAILABLE, UPDATE_REQUIRED, UNAVAILABLE }

@Singleton
class HealthConnectManager @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    fun availability(): HealthConnectAvailability = when (HealthConnectClient.getSdkStatus(context)) {
        HealthConnectClient.SDK_AVAILABLE -> HealthConnectAvailability.AVAILABLE
        HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> HealthConnectAvailability.UPDATE_REQUIRED
        else -> HealthConnectAvailability.UNAVAILABLE
    }

    fun requiredPermissions(): Set<String> = setOf(
        HealthPermission.getReadPermission(StepsRecord::class),
    )

    suspend fun readSteps(task: Task): Result<Long> = runCatching {
        val client = HealthConnectClient.getOrCreate(context)
        val end = Instant.now()
        val zone = ZoneId.systemDefault()
        val start: Instant = when (task.scope) {
            TaskScope.DAILY -> end.atZone(zone).toLocalDate().atStartOfDay(zone).toInstant()
            TaskScope.WEEKLY, TaskScope.GROUP ->
                end.atZone(zone).toLocalDate()
                    .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                    .atStartOfDay(zone)
                    .toInstant()

            TaskScope.SEASONAL, TaskScope.EVENT -> task.startsAt ?: end.minusSeconds(DEFAULT_WINDOW_SECONDS)
        }
        val safeStart = if (start.isBefore(end)) start else end.minusSeconds(60)
        val response = client.aggregate(
            AggregateRequest(
                metrics = setOf(StepsRecord.COUNT_TOTAL),
                timeRangeFilter = TimeRangeFilter.between(safeStart, end),
            ),
        )
        response[StepsRecord.COUNT_TOTAL] ?: 0L
    }

    private companion object {
        const val DEFAULT_WINDOW_SECONDS = 90L * 24 * 3600
    }
}
