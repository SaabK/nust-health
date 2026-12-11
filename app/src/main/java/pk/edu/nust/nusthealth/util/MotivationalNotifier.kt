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
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CancellationException
import pk.edu.nust.nusthealth.MainActivity
import pk.edu.nust.nusthealth.R
import pk.edu.nust.nusthealth.data.health.HealthConnectRepository
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit

/** One reminder. {n} = steps left to the goal, {pct} = percent of the goal done. */
private class Msg(val id: String, val title: String, val body: String)

private val GOAL_REACHED = listOf(
    Msg("done1", "Goal smashed 🎉", "You hit your step goal today. Enjoy that feeling."),
    Msg("done2", "That's a wrap on today's goal", "Every step counted. Rest up, champion."),
    Msg("done3", "Look at you go", "Goal reached today. Tomorrow's you is already proud."),
    Msg("done4", "Mission complete ✅", "Daily goal done. Anything extra today is bonus points.")
)

private val CLOSE_TO_GOAL = listOf(
    Msg("close1", "So close! 🏁", "Just {n} steps to your goal. A quick loop will finish it."),
    Msg("close2", "Almost there", "You're {pct}% of the way. Finish today's goal strong."),
    Msg("close3", "One more lap?", "{n} steps left today. Ten minutes, tops.")
)

private val YESTERDAY_WIN = listOf(
    Msg("yw1", "Yesterday was a win", "You reached your goal yesterday. Can you do it again today?"),
    Msg("yw2", "Consistency looks good on you", "Another goal day today would make it two in a row."),
    Msg("yw3", "Keep the momentum 🔥", "You nailed your goal yesterday. Let's keep it rolling.")
)

private val YESTERDAY_LOW = listOf(
    Msg("yl1", "Fresh day, fresh steps", "A 10-minute walk is a great way to restart."),
    Msg("yl2", "Small steps count", "Even a short stroll today beats none. Start easy."),
    Msg("yl3", "Your legs are ready", "Yesterday's behind you. Take a walk and make today count.")
)

private val MONDAY = listOf(
    Msg("mon1", "New league week 🏆", "The weekly league just reset. Get a head start today."),
    Msg("mon2", "Monday momentum", "Everyone's at zero. Be first on the board.")
)

private val FRIDAY = listOf(
    Msg("fri1", "Friday walk?", "Wrap up the week with a good one."),
    Msg("fri2", "Weekend loading…", "Squeeze in some steps before the weekend begins.")
)

private val SATURDAY = listOf(
    Msg("sat1", "Weekend wander", "No rush today. Take a long, easy walk somewhere new.")
)

private val SUNDAY = listOf(
    Msg("sun1", "League ends tonight ⏰", "Last chance to climb this week. Open the app so your steps sync."),
    Msg("sun2", "Final stretch", "Today's steps are the last ones counted for this week's league.")
)

private val GENERAL = listOf(
    Msg("g1", "Time for a walk 🚶", "Your legs called. They miss you."),
    Msg("g2", "Take the long way", "Walk to class the scenic route today."),
    Msg("g3", "Clear your head", "A short walk can do wonders between study sessions."),
    Msg("g4", "Step it up", "Every step you take shows up on the leaderboard."),
    Msg("g5", "Check the board 👀", "See where you stand in this week's league."),
    Msg("g6", "Walk and talk", "Call a friend and walk while you chat."),
    Msg("g7", "Stretch those legs", "Been sitting a while? Stand up and take a lap."),
    Msg("g8", "10 minutes is enough", "A short walk now beats a perfect walk later."),
    Msg("g9", "Sunset stroll", "Golden hour is the best time to walk. Go catch it."),
    Msg("g10", "Beat yesterday", "Can you out-walk yesterday's you?"),
    Msg("g11", "Friends are walking", "Check what your friends are up to and give them some competition."),
    Msg("g12", "Study break", "Reward that study session with a walk around campus."),
    Msg("g13", "You've got this 💪", "Small walks add up to big weeks."),
    Msg("g14", "Podium watch 🥇", "The top spots are decided by steps. Yours count too."),
    Msg("g15", "Explore a new route", "Pick a path you haven't walked before."),
    Msg("g16", "Music on, steps on 🎧", "Put your favorite playlist on and head out."),
    Msg("g17", "Fresh air break", "Step outside for five minutes. Your brain will thank you."),
    Msg("g18", "Stairs over lifts", "Take the stairs today. Every step is on the board."),
    Msg("g19", "Quick check-in", "How are your steps looking today? Open the app and see."),
    Msg("g20", "Rating boost", "Reaching your goal on more days helps lift your Walker Rating."),
    Msg("g21", "Walk it off", "Stressed? A walk is a great reset."),
    Msg("g22", "Keep it going", "You're building a habit one step at a time."),
    Msg("g23", "Grab a buddy", "Walking is more fun together. Invite a friend."),
    Msg("g24", "Tiny goal", "Walk to the end of the road and back. See how you feel.")
)

/**
 * Picks and sends the "keep walking" reminder. Called by MotivationWorker
 * (roughly every two days) and by the Send a sample button on Profile.
 */
object MotivationNotifier {

    private const val PREFS = "motivation_prefs"
    private const val KEY_ENABLED = "enabled"
    private const val KEY_LAST_SENT = "last_sent_date"
    private const val KEY_RECENT = "recent_ids"
    private const val KEY_STEPS = "saved_steps"
    private const val KEY_GOAL = "saved_goal"
    private const val KEY_DATE = "saved_date"

    private const val CHANNEL_ID = "daily_motivation"
    private const val NOTIFICATION_ID = 2001
    private const val MIN_DAYS_BETWEEN = 2L
    private const val RECENT_TO_REMEMBER = 12

    // Never send before 9:00 or after 21:30, even if the system delays the job.
    private val SEND_WINDOW = LocalTime.of(9, 0)..LocalTime.of(21, 30)

    // White walking figure in res/drawable/ic_stat_walk.xml. Android tints it.
    private val SMALL_ICON = R.drawable.ic_stat_walk

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun isEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_ENABLED, true)

    fun setEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_ENABLED, enabled).apply()
    }

    /** Called by the Dashboard on every load: the app's last known numbers, for when it's closed. */
    fun rememberProgress(context: Context, steps: Long, goal: Int) {
        prefs(context).edit()
            .putLong(KEY_STEPS, steps)
            .putInt(KEY_GOAL, goal)
            .putString(KEY_DATE, LocalDate.now().toString())
            .apply()
    }

    /**
     * Sends a reminder if the rules allow it. With [force] = true (the sample
     * button) the 2-day, time-of-day and on/off rules are skipped, and the
     * schedule isn't moved.
     */
    suspend fun maybeSend(context: Context, force: Boolean = false) {
        val app = context.applicationContext
        if (FirebaseAuth.getInstance().currentUser == null) return
        if (!canPost(app)) return

        val prefs = prefs(app)
        val today = LocalDate.now()

        if (!force) {
            if (!prefs.getBoolean(KEY_ENABLED, true)) return
            if (LocalTime.now() !in SEND_WINDOW) return

            val last = prefs.getString(KEY_LAST_SENT, null)?.let { LocalDate.parse(it) }
            if (last != null && ChronoUnit.DAYS.between(last, today) < MIN_DAYS_BETWEEN) return

            // The Step 47 evening nudge already went out today: don't double up.
            val nudgeDate = app.getSharedPreferences("notification_prefs", Context.MODE_PRIVATE)
                .getString("evening_nudge_date", null)
            if (nudgeDate == today.toString()) return
        }

        val goal = prefs.getInt(KEY_GOAL, 10_000).coerceAtLeast(1)
        val (todaySteps, yesterdaySteps) = knownSteps(app, force)
        val recent = prefs.getString(KEY_RECENT, "").orEmpty().split(",").filter { it.isNotBlank() }

        val message = pickMessage(todaySteps, yesterdaySteps, goal, today.dayOfWeek, recent)

        val remaining = if (todaySteps != null) (goal - todaySteps).coerceAtLeast(0L) else goal.toLong()
        val percent = if (todaySteps != null) ((todaySteps * 100) / goal).coerceIn(0L, 99L) else 0L
        fun fill(text: String) = text
            .replace("{n}", NumberFormatter.formatWithCommas(remaining))
            .replace("{pct}", percent.toString())

        post(app, fill(message.title), fill(message.body))

        val editor = prefs.edit()
            .putString(KEY_RECENT, (listOf(message.id) + recent).take(RECENT_TO_REMEMBER).joinToString(","))
        if (!force) editor.putString(KEY_LAST_SENT, today.toString())
        editor.apply()
    }

    /** (today's steps, yesterday's steps); null means "unknown". */
    private suspend fun knownSteps(context: Context, force: Boolean): Pair<Long?, Long?> {
        val today = LocalDate.now()

        // Best source: Health Connect itself. Reading while the app is closed needs
        // the Automatic Sync permission; the sample button runs with the app open.
        try {
            val health = HealthConnectRepository(context)
            if (health.isAvailable() && health.hasPermissions() && (force || health.hasBackgroundPermission())) {
                return health.readStepsForDate(today) to health.readStepsForDate(today.minusDays(1))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Fall through to the numbers the app saved.
        }

        val prefs = prefs(context)
        val savedSteps = if (prefs.contains(KEY_STEPS)) prefs.getLong(KEY_STEPS, 0L) else null
        return when (prefs.getString(KEY_DATE, null)) {
            today.toString() -> savedSteps to null
            today.minusDays(1).toString() -> null to savedSteps
            else -> null to null
        }
    }

    private fun pickMessage(
        todaySteps: Long?,
        yesterdaySteps: Long?,
        goal: Int,
        day: DayOfWeek,
        recent: List<String>
    ): Msg {
        val personal: List<Msg> = when {
            todaySteps != null && todaySteps >= goal -> GOAL_REACHED
            todaySteps != null && todaySteps * 10 >= goal.toLong() * 6 -> CLOSE_TO_GOAL
            yesterdaySteps != null && yesterdaySteps >= goal -> YESTERDAY_WIN
            yesterdaySteps != null && yesterdaySteps * 10 < goal.toLong() * 3 -> YESTERDAY_LOW
            else -> emptyList()
        }

        val everyday = when (day) {
            DayOfWeek.MONDAY -> MONDAY
            DayOfWeek.FRIDAY -> FRIDAY
            DayOfWeek.SATURDAY -> SATURDAY
            DayOfWeek.SUNDAY -> SUNDAY
            else -> emptyList()
        } + GENERAL

        // Personal messages about two times in three, so it doesn't feel like surveillance.
        val pool = if (personal.isNotEmpty() && (0 until 100).random() < 65) personal else everyday

        // Skip recently used lines, unless that would leave nothing to choose from.
        return pool.filter { it.id !in recent }.ifEmpty { pool }.random()
    }

    private fun canPost(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context, android.Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Walking reminders",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply { description = "A friendly nudge to keep walking, about every two days" }
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun post(context: Context, title: String, body: String) {
        createChannel(context)

        val openApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(SMALL_ICON)
            .setColor(ContextCompat.getColor(context, R.color.nust_navy))
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        // Same id every time, so a new reminder replaces an old unread one instead of stacking.
        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }
}