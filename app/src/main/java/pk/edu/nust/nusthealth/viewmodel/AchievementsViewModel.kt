package pk.edu.nust.nusthealth.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import pk.edu.nust.nusthealth.data.remote.StepsRepository
import pk.edu.nust.nusthealth.model.Badge
import pk.edu.nust.nusthealth.model.milestoneBadges
import pk.edu.nust.nusthealth.model.streakBadges
import pk.edu.nust.nusthealth.util.LevelCalculator
import pk.edu.nust.nusthealth.util.StreakCalculator

class AchievementsViewModel : ViewModel() {

    private val stepsRepository = StepsRepository()

    var lifetimeSteps by mutableStateOf(0L)
        private set

    var badges by mutableStateOf<List<Badge>>(emptyList())
        private set

    var streakBadges by mutableStateOf<List<Badge>>(emptyList())
        private set

    var isLoading by mutableStateOf(true)
        private set

    init {
        load()
    }

    fun load() {
        isLoading = true
        viewModelScope.launch {
            lifetimeSteps = stepsRepository.getMyLifetimeSteps()
            badges = milestoneBadges(lifetimeSteps)

            val profile = pk.edu.nust.nusthealth.data.remote.UserRepository().getUserProfile()
            val dailyGoal = profile?.dailyGoal ?: 10000

            val streakData = stepsRepository.getMyStepsForStreak()
            val streakResult = StreakCalculator.calculateStreaks(streakData, dailyGoal)
            streakBadges = streakBadges(streakResult.longestStreak)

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