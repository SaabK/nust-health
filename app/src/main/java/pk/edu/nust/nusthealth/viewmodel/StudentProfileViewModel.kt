package pk.edu.nust.nusthealth.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import pk.edu.nust.nusthealth.data.remote.FriendsRepository
import pk.edu.nust.nusthealth.data.remote.ProfileRepository
import pk.edu.nust.nusthealth.data.remote.PublicProfile
import pk.edu.nust.nusthealth.data.remote.StudentStatsRepository
import pk.edu.nust.nusthealth.model.WeeklyPlacement
import pk.edu.nust.nusthealth.util.AchievementCalculator
import pk.edu.nust.nusthealth.util.LeagueProgress

/**
 * Drives the screen showing ANOTHER student's public profile. The uid comes
 * from the navigation route ("student/{uid}") through the SavedStateHandle.
 */
class StudentProfileViewModel(
    application: Application,
    savedStateHandle: SavedStateHandle
) : AndroidViewModel(application) {

    private val uid: String = savedStateHandle.get<String>("uid") ?: ""

    private val profileRepository = ProfileRepository(application)
    private val statsRepository = StudentStatsRepository()
    private val friendsRepository = FriendsRepository()

    var profile by mutableStateOf<PublicProfile?>(null)
        private set

    var weekSteps by mutableStateOf(0L)
        private set

    var monthSteps by mutableStateOf(0L)
        private set

    var placements by mutableStateOf<List<WeeklyPlacement>>(emptyList())
        private set

    var record by mutableStateOf<LeagueProgress>(AchievementCalculator.evaluate(emptyList()))
        private set

    var isLoading by mutableStateOf(true)
        private set

    var notFound by mutableStateOf(false)
        private set

    var errorMessage by mutableStateOf<String?>(null)
        private set

    var isAddingFriend by mutableStateOf(false)
        private set

    var friendMessage by mutableStateOf<String?>(null)
        private set

    var friendMessageIsError by mutableStateOf(false)
        private set

    init {
        load()
    }

    fun load() {
        isLoading = true
        errorMessage = null
        notFound = false
        viewModelScope.launch {
            try {
                val loaded = profileRepository.getPublicProfile(uid)
                if (loaded == null) {
                    notFound = true
                    return@launch
                }
                profile = loaded

                val totals = statsRepository.getStepTotals(uid)
                weekSteps = totals.weekSteps
                monthSteps = totals.monthSteps

                placements = statsRepository.getPlacements(uid)
                record = AchievementCalculator.evaluate(placements)
            } catch (e: Exception) {
                errorMessage = "Couldn't load this profile. Check your connection and try again."
            } finally {
                isLoading = false
            }
        }
    }

    fun onAddFriendClicked() {
        val code = profile?.friendCode ?: return
        if (code.isBlank()) return

        isAddingFriend = true
        friendMessage = null
        viewModelScope.launch {
            try {
                friendsRepository.addFriendByCode(code)
                friendMessageIsError = false
                friendMessage = "Friend added!"
            } catch (e: Exception) {
                friendMessageIsError = true
                friendMessage = e.message ?: "Couldn't add friend. Please try again."
            } finally {
                isAddingFriend = false
            }
        }
    }
}