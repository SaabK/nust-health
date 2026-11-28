package pk.edu.nust.nusthealth.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch
import pk.edu.nust.nusthealth.data.remote.StepsRepository
import pk.edu.nust.nusthealth.data.remote.StudentStatsRepository
import pk.edu.nust.nusthealth.data.remote.UserRepository
import pk.edu.nust.nusthealth.model.Achievement
import pk.edu.nust.nusthealth.model.HistoryEntry
import pk.edu.nust.nusthealth.model.WeeklyPlacement
import pk.edu.nust.nusthealth.util.AchievementCalculator
import pk.edu.nust.nusthealth.util.GoalHistory
import pk.edu.nust.nusthealth.util.LeagueWeek
import pk.edu.nust.nusthealth.util.LevelCalculator
import pk.edu.nust.nusthealth.util.StreakCalculator
import pk.edu.nust.nusthealth.util.safely
import java.time.LocalDate

class WeeklyReportViewModel : ViewModel() {

    private val stepsRepository = StepsRepository()
    private val userRepository = UserRepository()
    private val statsRepository = StudentStatsRepository()

    var entries by mutableStateOf<List<HistoryEntry>>(emptyList())
        private set

    var totalSteps by mutableStateOf(0L)
        private set

    var averageSteps by mutableStateOf(0L)
        private set

    var totalDistanceKm by mutableStateOf(0.0)
        private set

    var totalCalories by mutableStateOf(0.0)
        private set

    var bestDay by mutableStateOf<HistoryEntry?>(null)
        private set

    var worstDay by mutableStateOf<HistoryEntry?>(null)
        private set

    var currentStreak by mutableStateOf(0)
        private set

    var longestStreak by mutableStateOf(0)
        private set

    var levelGained by mutableStateOf(0)
        private set

    /** The student's result in the most recent locked-in league week, if they finished top 10. */
    var lastLeaguePlacement by mutableStateOf<WeeklyPlacement?>(null)
        private set

    /** Achievements that last league week's result unlocked. */
    var newAchievements by mutableStateOf<List<Achievement>>(emptyList())
        private set

    var isLoading by mutableStateOf(true)
        private set

    init {
        load()
    }

    fun load() {
        isLoading = true
        viewModelScope.launch {
            // If anything fails (e.g. offline with nothing saved), keep whatever
            // already loaded and show the screen instead of crashing.
            safely { loadReport() }
            isLoading = false
        }
    }

    private suspend fun loadReport() {
        entries = stepsRepository.getMyHistory(7)

        totalSteps = entries.sumOf { it.steps }
        averageSteps = if (entries.isNotEmpty()) totalSteps / entries.size else 0
        totalDistanceKm = entries.sumOf { it.distanceKm }
        totalCalories = entries.sumOf { it.calories }

        // Only days with real activity count as best/worst, so a brand-new
        // account isn't shown "lowest day: 0 steps" as if it were meaningful.
        val activeDays = entries.filter { it.steps > 0 }
        bestDay = activeDays.maxByOrNull { it.steps }
        worstDay = activeDays.minByOrNull { it.steps }

        // Each day is judged by the goal the student had on that day.
        val streakData = stepsRepository.getMyStepsForStreak()
        val profile = userRepository.getUserProfile()
        val dailyGoal = profile?.dailyGoal ?: 10000
        val goalHistory = profile?.goalHistory ?: emptyMap()
        val streakResult = StreakCalculator.calculateStreaks(streakData) { date ->
            GoalHistory.goalFor(date, goalHistory, dailyGoal)
        }
        currentStreak = streakResult.currentStreak
        longestStreak = streakResult.longestStreak

        val lifetimeSteps = stepsRepository.getMyLifetimeSteps()
        val levelBefore = LevelCalculator.currentLevel((lifetimeSteps - totalSteps).coerceAtLeast(0))
        levelGained = (LevelCalculator.currentLevel(lifetimeSteps) - levelBefore).coerceAtLeast(0)

        // League part: if it fails, the rest of the report is already filled in.
        val myUid = FirebaseAuth.getInstance().currentUser?.uid
        if (myUid != null) {
            safely {
                val placements = statsRepository.getPlacements(myUid)
                val lastFinalWeek = LeagueWeek.finalWeeks(LocalDate.now()).lastOrNull()

                lastLeaguePlacement = placements.firstOrNull { it.weekStart == lastFinalWeek }

                // What did that week's result unlock? Compare the achievements
                // earned with it against the ones earned without it.
                val unlockedNow = AchievementCalculator.evaluate(placements)
                    .achievements.filter { it.isUnlocked }
                val unlockedBefore = AchievementCalculator
                    .evaluate(placements.filter { it.weekStart != lastFinalWeek })
                    .achievements.filter { it.isUnlocked }
                    .map { it.id }
                    .toSet()
                newAchievements = unlockedNow.filter { it.id !in unlockedBefore }
            }
        }
    }
}