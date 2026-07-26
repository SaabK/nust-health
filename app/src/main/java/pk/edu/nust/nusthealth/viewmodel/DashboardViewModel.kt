package pk.edu.nust.nusthealth.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import pk.edu.nust.nusthealth.data.health.HealthConnectRepository
import pk.edu.nust.nusthealth.data.remote.StepsRepository
import pk.edu.nust.nusthealth.data.remote.UserRepository
import pk.edu.nust.nusthealth.util.DistanceCalculator

class DashboardViewModel(application: Application) : AndroidViewModel(application) {

    private val healthConnectRepository = HealthConnectRepository(application)
    private val stepsRepository = StepsRepository()
    private val userRepository = UserRepository()

    var todaySteps by mutableStateOf<Long?>(null)
        private set

    var todayDistanceKm by mutableStateOf(0.0)
        private set

    var dailyGoal by mutableStateOf(10000)
        private set

    // True only once the goal is first reached THIS SESSION -- drives the
    // one-time celebration animation rather than replaying it on every
    // recomposition/refresh once the goal is already met.
    var justReachedGoal by mutableStateOf(false)
        private set

    private var hasCelebratedThisSession = false

    var errorMessage by mutableStateOf<String?>(null)
        private set

    init {
        viewModelScope.launch { loadTodaySteps() }
    }

    suspend fun loadTodaySteps() {
        errorMessage = null
        try {
            val steps = healthConnectRepository.readTodaySteps()
            todaySteps = steps

            val profile = userRepository.getUserProfile()
            val heightCm = profile?.heightCm ?: 170
            dailyGoal = profile?.dailyGoal ?: 10000

            todayDistanceKm = DistanceCalculator.calculateDistanceKm(steps, heightCm)

            if (steps >= dailyGoal && !hasCelebratedThisSession) {
                justReachedGoal = true
                hasCelebratedThisSession = true
            }

            stepsRepository.uploadTodaySteps(steps)
        } catch (exception: Exception) {
            errorMessage = "Couldn't load your steps. Pull down to try again."
        }
    }

    /** Called by the UI once the celebration animation has finished playing. */
    fun onCelebrationShown() {
        justReachedGoal = false
    }

    /** Progress as a 0f-1f fraction, clamped so the ring never overflows past full. */
    fun progressFraction(): Float {
        val steps = todaySteps ?: return 0f
        if (dailyGoal <= 0) return 0f
        return (steps.toFloat() / dailyGoal.toFloat()).coerceIn(0f, 1f)
    }

    fun percentageComplete(): Int {
        return (progressFraction() * 100).toInt()
    }

    fun stepsRemaining(): Long {
        val steps = todaySteps ?: return dailyGoal.toLong()
        return (dailyGoal - steps).coerceAtLeast(0)
    }
}