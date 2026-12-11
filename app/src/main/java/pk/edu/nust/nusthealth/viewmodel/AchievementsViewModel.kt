package pk.edu.nust.nusthealth.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import pk.edu.nust.nusthealth.data.remote.LeagueRepository
import pk.edu.nust.nusthealth.data.remote.StepsRepository
import pk.edu.nust.nusthealth.data.remote.UserRepository
import pk.edu.nust.nusthealth.model.FunStatistic
import pk.edu.nust.nusthealth.model.WeeklyPlacement
import pk.edu.nust.nusthealth.model.generateFunStatistics
import pk.edu.nust.nusthealth.util.AchievementCalculator
import pk.edu.nust.nusthealth.util.DistanceCalculator
import pk.edu.nust.nusthealth.util.LeagueProgress
import pk.edu.nust.nusthealth.util.LevelCalculator
import pk.edu.nust.nusthealth.util.safely

class AchievementsViewModel(application: Application) : AndroidViewModel(application) {

    private val stepsRepository = StepsRepository()
    private val userRepository = UserRepository()
    private val leagueRepository = LeagueRepository(application)

    var lifetimeSteps by mutableStateOf(0L)
        private set

    var funStatistics by mutableStateOf<List<FunStatistic>>(emptyList())
        private set

    var placements by mutableStateOf<List<WeeklyPlacement>>(emptyList())
        private set

    // Starts as an empty (all-locked) result so the screen never has to handle null.
    var progress by mutableStateOf<LeagueProgress>(AchievementCalculator.evaluate(emptyList()))
        private set

    var isLoading by mutableStateOf(true)
        private set

    /** True when nothing at all could be loaded (e.g. offline with nothing saved). */
    var loadFailed by mutableStateOf(false)
        private set

    init {
        load()
    }

    fun load() {
        isLoading = true
        loadFailed = false
        viewModelScope.launch {
            // Each piece loads on its own, so offline gaps don't crash the screen.
            val lifetime = safely { stepsRepository.getMyLifetimeSteps() }
            lifetimeSteps = lifetime ?: 0L

            val heightCm = safely { userRepository.getUserProfile() }?.heightCm ?: 170
            funStatistics = generateFunStatistics(
                DistanceCalculator.calculateDistanceKm(lifetimeSteps, heightCm)
            )

            val loadedPlacements = safely { leagueRepository.getMyPlacements() }
            placements = loadedPlacements ?: emptyList()
            progress = AchievementCalculator.evaluate(placements)

            // Nothing at all came back: almost certainly offline with nothing saved.
            loadFailed = lifetime == null && loadedPlacements == null
            isLoading = false
        }
    }

    fun currentLevel(): Int = LevelCalculator.currentLevel(lifetimeSteps)
    fun stepsIntoLevel(): Long = LevelCalculator.stepsIntoCurrentLevel(lifetimeSteps)
    fun stepsForNextLevel(): Long = LevelCalculator.stepsForNextLevel(lifetimeSteps)
    fun levelProgressFraction(): Float {
        val forNext = stepsForNextLevel()
        if (forNext <= 0) return 0f
        return (stepsIntoLevel().toFloat() / forNext.toFloat()).coerceIn(0f, 1f)
    }
}