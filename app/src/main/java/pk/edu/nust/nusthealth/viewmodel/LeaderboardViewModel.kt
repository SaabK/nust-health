package pk.edu.nust.nusthealth.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import pk.edu.nust.nusthealth.data.remote.StepsRepository
import pk.edu.nust.nusthealth.model.LeaderboardEntry

enum class LeaderboardPeriod(val label: String) {
    TODAY("Today"),
    WEEK("This Week"),
    MONTH("This Month"),
    ALL_TIME("All-Time")
}

/** "All Departments" represents no filter -- the original global leaderboard. */
const val ALL_DEPARTMENTS = "All Departments"

class LeaderboardViewModel : ViewModel() {

    private val stepsRepository = StepsRepository()

    var entries by mutableStateOf<List<LeaderboardEntry>>(emptyList())
        private set

    var isLoading by mutableStateOf(true)
        private set

    var errorMessage by mutableStateOf<String?>(null)
        private set

    var selectedPeriod by mutableStateOf(LeaderboardPeriod.TODAY)
        private set

    var selectedDepartment by mutableStateOf(ALL_DEPARTMENTS)
        private set

    init {
        loadLeaderboard()
    }

    fun onPeriodSelected(period: LeaderboardPeriod) {
        if (period == selectedPeriod) return
        selectedPeriod = period
        loadLeaderboard()
    }

    fun onDepartmentSelected(department: String) {
        if (department == selectedDepartment) return
        selectedDepartment = department
        loadLeaderboard()
    }

    fun loadLeaderboard() {
        isLoading = true
        errorMessage = null
        viewModelScope.launch {
            try {
                entries = if (selectedDepartment == ALL_DEPARTMENTS) {
                    when (selectedPeriod) {
                        LeaderboardPeriod.TODAY -> stepsRepository.getTodayLeaderboard()
                        LeaderboardPeriod.WEEK -> stepsRepository.getWeeklyLeaderboard()
                        LeaderboardPeriod.MONTH -> stepsRepository.getMonthlyLeaderboard()
                        LeaderboardPeriod.ALL_TIME -> stepsRepository.getAllTimeLeaderboard()
                    }
                } else {
                    when (selectedPeriod) {
                        LeaderboardPeriod.TODAY -> stepsRepository.getTodayLeaderboardByDepartment(selectedDepartment)
                        LeaderboardPeriod.WEEK -> stepsRepository.getWeeklyLeaderboardByDepartment(selectedDepartment)
                        LeaderboardPeriod.MONTH -> stepsRepository.getMonthlyLeaderboardByDepartment(selectedDepartment)
                        LeaderboardPeriod.ALL_TIME -> stepsRepository.getAllTimeLeaderboardByDepartment(selectedDepartment)
                    }
                }
            } catch (exception: Exception) {
                errorMessage = "Couldn't load the leaderboard. Pull down to try again."
            } finally {
                isLoading = false
            }
        }
    }
}