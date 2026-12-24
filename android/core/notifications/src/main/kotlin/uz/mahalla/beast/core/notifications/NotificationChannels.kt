package uz.mahalla.beast.core.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build

object NotificationChannels {
    const val CHANNEL_DISTRICT = "district_events"
    const val CHANNEL_TASKS = "tasks"

    fun createAll(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val district = NotificationChannel(
            CHANNEL_DISTRICT,
            context.getString(R.string.notifications_channel_district),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = context.getString(R.string.notifications_channel_district_desc)
        }
        val tasks = NotificationChannel(
            CHANNEL_TASKS,
            context.getString(R.string.notifications_channel_tasks),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = context.getString(R.string.notifications_channel_tasks_desc)
        }
        manager.createNotificationChannels(listOf(district, tasks))
    }
}
