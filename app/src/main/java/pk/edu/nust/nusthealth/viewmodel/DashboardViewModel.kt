package pk.edu.nust.nusthealth.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import pk.edu.nust.nusthealth.data.health.HealthConnectRepository
import pk.edu.nust.nusthealth.data.remote.LeagueRepository
import pk.edu.nust.nusthealth.data.remote.ProfileRepository
import pk.edu.nust.nusthealth.data.remote.RatingRepository
import pk.edu.nust.nusthealth.data.remote.StepsRepository
import pk.edu.nust.nusthealth.data.remote.UserRepository
import pk.edu.nust.nusthealth.model.HistoryEntry
import pk.edu.nust.nusthealth.util.CalorieCalculator
import pk.edu.nust.nusthealth.util.DistanceCalculator
import pk.edu.nust.nusthealth.util.GoalHistory
import pk.edu.nust.nusthealth.util.MotivationNotifier
import pk.edu.nust.nusthealth.util.NotificationHelper
import pk.edu.nust.nusthealth.util.StreakCalculator
import pk.edu.nust.nusthealth.util.safely

class DashboardViewModel(application: Application) : AndroidViewModel(application) {

    private val healthConnectRepository = HealthConnectRepository(application)
    private val stepsRepository = StepsRepository()
    private val userRepository = UserRepository()
    private val leagueRepository = LeagueRepository(application)
    private val profileRepository = ProfileRepository(application)
    private val ratingRepository = RatingRepository(application)

    var todaySteps by mutableStateOf<Long?>(null)
        private set

    var todayDistanceKm by mutableStateOf(0.0)
        private set

    var todayCalories by mutableStateOf(0.0)
        private set

    var dailyGoal by mutableStateOf(10000)
        private set

    /** First part of the student's display name, for the greeting. Empty until loaded. */
    var firstName by mutableStateOf("")
        private set

    /** Days in a row the goal was reached. null = still loading (or couldn't load). */
    var currentStreak by mutableStateOf<Int?>(null)
        private set

    /** The last 7 days, oldest first, today last. Empty until loaded. */
    var weekEntries by mutableStateOf<List<HistoryEntry>>(emptyList())
        private set

    var justReachedGoal by mutableStateOf(false)
        private set

    private var hasCelebratedThisSession = false

    var errorMessage by mutableStateOf<String?>(null)
        private set

    init {
        // Independent of the step load, so a Health Connect problem never
        // blocks the public profile from being created.
        viewModelScope.launch { profileRepository.ensurePublicProfile() }
        viewModelScope.launch { loadTodaySteps() }
    }

    suspend fun loadTodaySteps() {
        errorMessage = null
        try {
            // Steps come from the phone itself, so this works offline.
            val steps = healthConnectRepository.readTodaySteps()
            todaySteps = steps

            // The profile only supplies height, weight, name and goal. If it can't
            // be read (offline and never saved here), keep the last-known values
            // instead of failing the whole screen.
            val profile = safely { userRepository.getUserProfile() }
            val heightCm = profile?.heightCm ?: 170
            val weightKg = profile?.weightKg ?: 65
            dailyGoal = profile?.dailyGoal ?: dailyGoal
            firstName = profile?.displayName?.trim()?.substringBefore(" ") ?: firstName

            todayDistanceKm = DistanceCalculator.calculateDistanceKm(steps, heightCm)
            todayCalories = CalorieCalculator.calculateCalories(steps, weightKg)
            MotivationNotifier.rememberProgress(getApplication(), steps, dailyGoal)

            if (steps >= dailyGoal && !hasCelebratedThisSession) {
                justReachedGoal = true
                hasCelebratedThisSession = true
            }

            NotificationHelper.maybeShowEveningGoalNudge(
                context = getApplication(),
                currentSteps = steps,
                dailyGoal = dailyGoal,
                stepsRemaining = stepsRemaining()
            )

            // Uploads are queued on the phone and sent when a connection exists.
            safely { stepsRepository.uploadTodaySteps(steps) }
            safely { stepsRepository.backfillRecentDays(healthConnectRepository) }

            // After the upload and backfill, so the server's recent days are current.
            loadRecentDays(steps, profile?.goalHistory ?: emptyMap())

            // After the backfill, so corrected past days count. League results
            // are locked in first so a just-finished week is part of the rating.
            viewModelScope.launch {
                leagueRepository.finalizeCompletedWeeks()
                ratingRepository.updateRatingIfNeeded()
            }
        } catch (exception: Exception) {
            errorMessage = "Couldn't load your steps. Pull down to try again."
        }
    }

    /**
     * Loads the last 30 days once and derives both the 7-day chart and the
     * streak from it. A failure here only hides those extras; the ring still works.
     */
    private suspend fun loadRecentDays(stepsToday: Long, goalHistory: Map<String, Int>) {
        val history = safely { stepsRepository.getMyHistory(30) } ?: return
        if (history.isEmpty()) return

        // The phone's count for today is fresher than the server's copy.
        val days = history.mapIndexed { index, entry ->
            if (index == history.lastIndex) {
                entry.copy(
                    steps = maxOf(entry.steps, stepsToday),
                    distanceKm = todayDistanceKm,
                    calories = todayCalories
                )
            } else entry
        }

        weekEntries = days.takeLast(7)

        // Today only breaks the streak once the day is over, so if today's goal
        // isn't reached yet, count the streak up to yesterday.
        val goalFor: (String) -> Int = { date -> GoalHistory.goalFor(date, goalHistory, dailyGoal) }
        val today = days.last()
        val streakDays = if (today.steps >= goalFor(today.date)) days else days.dropLast(1)
        currentStreak = StreakCalculator.calculateStreaks(streakDays.map { it.date to it.steps }, goalFor).currentStreak
    }

    fun onCelebrationShown() {
        justReachedGoal = false
    }

    fun progressFraction(): Float {
        val steps = todaySteps ?: return 0f
        if (dailyGoal <= 0) return 0f
        return (steps.toFloat() / dailyGoal.toFloat()).coerceIn(0f, 1f)
    }

    fun percentageComplete(): Int = (progressFraction() * 100).toInt()

    fun stepsRemaining(): Long {
        val steps = todaySteps ?: return dailyGoal.toLong()
        return (dailyGoal - steps).coerceAtLeast(0)
    }
}