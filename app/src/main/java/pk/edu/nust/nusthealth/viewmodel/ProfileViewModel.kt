package pk.edu.nust.nusthealth.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import pk.edu.nust.nusthealth.data.remote.ProfileRepository
import pk.edu.nust.nusthealth.data.remote.StepsRepository
import pk.edu.nust.nusthealth.data.remote.UserRepository
import pk.edu.nust.nusthealth.model.HistoryEntry
import pk.edu.nust.nusthealth.util.GoalHistory
import pk.edu.nust.nusthealth.util.LeagueWeek
import pk.edu.nust.nusthealth.util.StreakCalculator
import pk.edu.nust.nusthealth.util.safely
import java.time.LocalDate

/**
 * Holds the Profile tab's data. Because it lives in a ViewModel, the data
 * survives switching tabs: coming back shows the last values instantly and
 * refreshes quietly in the background.
 */
class ProfileViewModel(application: Application) : AndroidViewModel(application) {

    private val userRepository = UserRepository()
    private val stepsRepository = StepsRepository()
    private val profileRepository = ProfileRepository(application)

    // ---- Profile (loads first, shows the screen) ----
    var displayName by mutableStateOf("")
        private set
    var department by mutableStateOf("")
        private set
    var bio by mutableStateOf("")
        private set
    var photoBytes by mutableStateOf<ByteArray?>(null)
        private set
    var rating by mutableStateOf<Double?>(null)
        private set
    var ratingTitle by mutableStateOf("Unrated")
        private set
    var dailyGoal by mutableStateOf(10000)
        private set
    var friendCount by mutableStateOf(0)
        private set

    // ---- Stats (fill in as each one arrives; null = not loaded yet) ----
    var lifetimeSteps by mutableStateOf<Long?>(null)
        private set
    var weeklySteps by mutableStateOf<Long?>(null)
        private set
    var monthlySteps by mutableStateOf<Long?>(null)
        private set
    var todayRank by mutableStateOf<Int?>(null)
        private set
    var currentStreak by mutableStateOf<Int?>(null)
        private set
    var heatmapEntries by mutableStateOf<List<HistoryEntry>>(emptyList())
        private set

    /** True only until the first successful load. Later refreshes happen silently. */
    var isLoading by mutableStateOf(true)
        private set
    var loadFailed by mutableStateOf(false)
        private set

    private var hasLoaded = false
    private var loadJob: Job? = null

    /** Call whenever the screen appears. Does nothing if a load is already running. */
    fun refresh() {
        if (loadJob?.isActive == true) return
        loadJob = viewModelScope.launch { load() }
    }

    fun retry() {
        isLoading = true
        loadFailed = false
        refresh()
    }

    private suspend fun load(): Unit = coroutineScope {
        // Everything starts at once instead of one after another.
        val privateDeferred = async { safely { userRepository.getUserProfile() } }
        val publicDeferred = async { safely { profileRepository.getMyPublicProfile() } }
        val historyDeferred = async { safely { stepsRepository.getMyHistoryExtended(60) } }

        // These two don't depend on anything else, so they fill in on their own.
        // Lifetime reads every day you've ever synced; rank downloads today's board.
        launch { safely { stepsRepository.getMyLifetimeSteps() }?.let { lifetimeSteps = it } }
        launch { todayRank = safely { stepsRepository.getMyTodayRank() } }

        val privateProfile = privateDeferred.await()
        val publicProfile = publicDeferred.await()

        if (privateProfile == null && publicProfile == null) {
            // On a refresh we keep showing the old data; only the first load can fail.
            if (!hasLoaded) {
                loadFailed = true
                isLoading = false
            }
            return@coroutineScope
        }

        displayName = publicProfile?.displayName ?: privateProfile?.displayName ?: ""
        department = publicProfile?.department ?: privateProfile?.department ?: ""
        bio = publicProfile?.bio ?: ""
        photoBytes = publicProfile?.photo
        rating = publicProfile?.rating
        ratingTitle = publicProfile?.ratingTitle ?: "Unrated"
        dailyGoal = privateProfile?.dailyGoal ?: dailyGoal
        friendCount = privateProfile?.friendCount ?: friendCount
        val goalHistory = privateProfile?.goalHistory ?: emptyMap()

        hasLoaded = true
        loadFailed = false
        isLoading = false // the screen appears now; stats below fill in as they arrive

        val days = historyDeferred.await() ?: return@coroutineScope
        heatmapEntries = days

        val today = LocalDate.now()
        val monday = LeagueWeek.mondayOf(today).toString()
        val firstOfMonth = today.withDayOfMonth(1).toString()
        weeklySteps = days.filter { it.date >= monday }.sumOf { it.steps }
        monthlySteps = days.filter { it.date >= firstOfMonth }.sumOf { it.steps }

        // The streak reuses the same 60 days instead of a separate 30-day query.
        // Today only counts once its goal is reached, so the streak doesn't reset every morning.
        val goalFor: (String) -> Int = { date -> GoalHistory.goalFor(date, goalHistory, dailyGoal) }
        val last30 = days.takeLast(30).map { it.date to it.steps }
        val streakDays = last30.lastOrNull()?.let { todayEntry ->
            if (todayEntry.second >= goalFor(todayEntry.first)) last30 else last30.dropLast(1)
        } ?: emptyList()
        currentStreak = StreakCalculator.calculateStreaks(streakDays, goalFor).currentStreak
    }
}