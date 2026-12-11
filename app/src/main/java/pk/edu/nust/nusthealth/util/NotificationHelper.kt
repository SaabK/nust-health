package pk.edu.nust.nusthealth.util

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import pk.edu.nust.nusthealth.MainActivity
import pk.edu.nust.nusthealth.R
import java.time.LocalTime

private const val CHANNEL_ID = "step_reminders"
private const val EVENING_GOAL_NOTIFICATION_ID = 1001

object NotificationHelper {

    /** Must be called once, e.g. from Application/MainActivity startup. */
    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Step Reminders",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Gentle nudges about your daily step goal"
            }
            val manager = context.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun hasPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true // not required pre-Android 13
        return ContextCompat.checkSelfPermission(
            context, android.Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    /**
     * Checks conditions and fires the "close to your goal" nudge if
     * appropriate. Called after every step load (Dashboard open/refresh),
     * since we have no reliable background trigger (see step notes).
     *
     * Conditions: evening (6pm+), 70-90% of goal reached, not already
     * complete (that has its own separate celebration), not already
     * shown today (tracked via a simple date-stamped flag).
     */
    fun maybeShowEveningGoalNudge(
        context: Context,
        currentSteps: Long,
        dailyGoal: Int,
        stepsRemaining: Long
    ) {
        if (!hasPermission(context)) return
        if (dailyGoal <= 0) return

        val now = LocalTime.now()
        if (now.isBefore(LocalTime.of(18, 0))) return // only in the evening

        val fraction = currentSteps.toFloat() / dailyGoal.toFloat()
        if (fraction < 0.7f || fraction >= 1.0f) return // outside the 70-90%+ window

        val prefs = context.getSharedPreferences("notification_prefs", Context.MODE_PRIVATE)
        val today = java.time.LocalDate.now().toString()
        val lastShownDate = prefs.getString("evening_nudge_date", null)
        if (lastShownDate == today) return // already shown today, don't spam

        // Tapping the notification opens the app.
        val openApp = PendingIntent.getActivity(
            context,
            1,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_walk)
            .setColor(ContextCompat.getColor(context, R.color.nust_navy))
            .setContentTitle("Almost there!")
            .setContentText("You're only ${NumberFormatter.formatWithCommas(stepsRemaining)} steps away from today's goal.")
            .setContentIntent(openApp)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(EVENING_GOAL_NOTIFICATION_ID, notification)
        prefs.edit().putString("evening_nudge_date", today).apply()
    }
}