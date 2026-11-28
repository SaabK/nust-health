package pk.edu.nust.nusthealth.data.remote

import android.content.Context
import com.google.firebase.auth.FirebaseAuth
import pk.edu.nust.nusthealth.util.GoalHistory
import pk.edu.nust.nusthealth.util.LeagueWeek
import pk.edu.nust.nusthealth.util.RatingCalculator
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * Gathers the data the rating needs, runs the calculator, and saves the
 * result to the student's public profile and to the small ratings document
 * used in lists. Limited to once per day: the rating only uses completed
 * days, so recalculating more often changes nothing.
 */
class RatingRepository(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("rating_prefs", Context.MODE_PRIVATE)
    private val auth = FirebaseAuth.getInstance()
    private val stepsRepository = StepsRepository()
    private val userRepository = UserRepository()
    private val leagueRepository = LeagueRepository(appContext)
    private val profileRepository = ProfileRepository(appContext)
    private val ratingBadgeRepository = RatingBadgeRepository.get(appContext)

    suspend fun updateRatingIfNeeded() {
        val user = auth.currentUser ?: return
        val today = LocalDate.now()
        // "v3": bumped in Step 63 so every rating is recalculated once with Goal Power.
        val doneKey = "rating_date_v3_${user.uid}"
        if (prefs.getString(doneKey, null) == today.toString()) return

        try {
            val createdMillis = user.metadata?.creationTimestamp ?: return
            val creationDate = Instant.ofEpochMilli(createdMillis)
                .atZone(ZoneId.systemDefault())
                .toLocalDate()
            val accountAgeDays = ChronoUnit.DAYS.between(creationDate, today).toInt()

            // Judge only the days the account has existed, up to 30. The history
            // call includes today, so we ask for one extra day and drop it.
            val windowDays = minOf(RatingCalculator.WINDOW_DAYS, accountAgeDays)
            val completedDays = if (windowDays > 0) {
                stepsRepository.getMyHistoryExtended(windowDays + 1)
                    .dropLast(1)
                    .map { it.date to it.steps }
            } else emptyList()

            // Each past day is judged by the goal the student had on that day.
            val profile = userRepository.getUserProfile()
            val currentGoal = profile?.dailyGoal ?: MIN_DAILY_GOAL
            val goalHistory = profile?.goalHistory ?: emptyMap()

            val placements = leagueRepository.getMyPlacements()
            val leagueWeeks = LeagueWeek.finalWeeks(today)
                .takeLast(RatingCalculator.LEAGUE_WEEKS)
                .filter { !LeagueWeek.sundayOf(it).isBefore(creationDate) }

            val result = RatingCalculator.calculate(
                accountAgeDays = accountAgeDays,
                completedDays = completedDays,
                goalFor = { date -> GoalHistory.goalFor(date, goalHistory, currentGoal) },
                placements = placements,
                leagueWeeks = leagueWeeks
            )

            profileRepository.saveRating(result.score, result.title)
            ratingBadgeRepository.saveMine(result.score, result.title)
            prefs.edit().putString(doneKey, today.toString()).apply()
        } catch (e: Exception) {
            // Offline or a read failed. Nothing is marked done, so the next
            // app open tries again.
        }
    }
}