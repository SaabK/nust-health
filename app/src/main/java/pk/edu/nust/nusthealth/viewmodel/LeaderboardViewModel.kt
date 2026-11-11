package pk.edu.nust.nusthealth.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch
import pk.edu.nust.nusthealth.data.remote.LastWeekResult
import pk.edu.nust.nusthealth.data.remote.LeagueRepository
import pk.edu.nust.nusthealth.data.remote.StepsRepository
import pk.edu.nust.nusthealth.model.LeaderboardEntry
import pk.edu.nust.nusthealth.util.LeagueWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class LeaderboardPeriod(val label: String) {
    LEAGUE("League"),
    TODAY("Today"),
    MONTH("This Month"),
    ALL_TIME("All-Time")
}

const val ALL_DEPARTMENTS = "All Departments"

class LeaderboardViewModel(application: Application) : AndroidViewModel(application) {

    private val stepsRepository = StepsRepository()
    private val leagueRepository = LeagueRepository(application)

    val myUid: String? = FirebaseAuth.getInstance().currentUser?.uid

    var entries by mutableStateOf<List<LeaderboardEntry>>(emptyList())
        private set

    var isLoading by mutableStateOf(true)
        private set

    var errorMessage by mutableStateOf<String?>(null)
        private set

    // The league is the default view.
    var selectedPeriod by mutableStateOf(LeaderboardPeriod.LEAGUE)
        private set

    var selectedDepartment by mutableStateOf(ALL_DEPARTMENTS)
        private set

    var lastWeek by mutableStateOf<LastWeekResult?>(null)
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

    fun leagueWeekNumber(): Int = LeagueWeek.weekNumber(LeagueWeek.mondayOf(LocalDate.now()))

    /** Days until Sunday. 0 means it's the final day of the league week. */
    fun leagueDaysLeft(): Long {
        val sunday = LeagueWeek.sundayOf(LeagueWeek.mondayOf(LocalDate.now()))
        return ChronoUnit.DAYS.between(LocalDate.now(), sunday)
    }

    fun loadLeaderboard() {
        isLoading = true
        errorMessage = null
        viewModelScope.launch {
            try {
                val allDepartments = selectedDepartment == ALL_DEPARTMENTS
                entries = when (selectedPeriod) {
                    // League is one global competition, so the department filter is ignored.
                    LeaderboardPeriod.LEAGUE -> {
                        // The podium is a bonus; if it fails, the standings still show.
                        lastWeek = try { leagueRepository.getLastWeekResult() } catch (e: Exception) { null }
                        stepsRepository.getWeeklyLeaderboard()
                    }
                    LeaderboardPeriod.TODAY ->
                        if (allDepartments) stepsRepository.getTodayLeaderboard()
                        else stepsRepository.getTodayLeaderboardByDepartment(selectedDepartment)
                    LeaderboardPeriod.MONTH ->
                        if (allDepartments) stepsRepository.getMonthlyLeaderboard()
                        else stepsRepository.getMonthlyLeaderboardByDepartment(selectedDepartment)
                    LeaderboardPeriod.ALL_TIME ->
                        if (allDepartments) stepsRepository.getAllTimeLeaderboard()
                        else stepsRepository.getAllTimeLeaderboardByDepartment(selectedDepartment)
                }
            } catch (exception: Exception) {
                errorMessage = "Couldn't load the leaderboard. Please try again."
            } finally {
                isLoading = false
            }
        }
    }
}