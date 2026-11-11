package pk.edu.nust.nusthealth.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import pk.edu.nust.nusthealth.data.remote.MAX_DAILY_GOAL
import pk.edu.nust.nusthealth.data.remote.MIN_DAILY_GOAL
import pk.edu.nust.nusthealth.data.remote.UserRepository

/** The goal moves in steps of this size, for the slider and the +/- buttons. */
const val GOAL_STEP = 1_000

class EditGoalViewModel : ViewModel() {

    private val userRepository = UserRepository()

    var goal by mutableIntStateOf(MIN_DAILY_GOAL)
        private set

    // What's currently saved, so Save only turns on once something changed.
    private var savedGoal = MIN_DAILY_GOAL

    var isLoading by mutableStateOf(true)
        private set

    var isSaving by mutableStateOf(false)
        private set

    var errorMessage by mutableStateOf<String?>(null)
        private set

    val hasChanged: Boolean get() = goal != savedGoal

    init {
        viewModelScope.launch {
            val current = try { userRepository.getUserProfile()?.dailyGoal } catch (e: Exception) { null }
            savedGoal = current ?: MIN_DAILY_GOAL
            goal = savedGoal
            isLoading = false
        }
    }

    fun onSliderChanged(value: Float) {
        // The slider already snaps to 1,000s; this is just a safety net.
        goal = ((value / GOAL_STEP).toInt() * GOAL_STEP).coerceIn(MIN_DAILY_GOAL, MAX_DAILY_GOAL)
        errorMessage = null
    }

    fun onStep(delta: Int) {
        goal = (goal + delta).coerceIn(MIN_DAILY_GOAL, MAX_DAILY_GOAL)
        errorMessage = null
    }

    fun onSaveClicked(onSuccess: () -> Unit) {
        isSaving = true
        errorMessage = null
        viewModelScope.launch {
            try {
                userRepository.updateDailyGoal(goal)
                savedGoal = goal
                onSuccess()
            } catch (e: Exception) {
                errorMessage = "Couldn't save your goal. Check your connection and try again."
            } finally {
                isSaving = false
            }
        }
    }
}