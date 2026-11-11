package pk.edu.nust.nusthealth.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import pk.edu.nust.nusthealth.data.remote.ChallengesRepository
import pk.edu.nust.nusthealth.model.Challenge

class ChallengesViewModel : ViewModel() {

    private val challengesRepository = ChallengesRepository()

    var challenges by mutableStateOf<List<Challenge>>(emptyList())
        private set

    var isLoading by mutableStateOf(true)
        private set

    var errorMessage by mutableStateOf<String?>(null)
        private set

    init {
        load()
    }

    fun load() {
        isLoading = true
        errorMessage = null
        viewModelScope.launch {
            try {
                challenges = challengesRepository.getMyChallenges()
            } catch (exception: Exception) {
                errorMessage = "Couldn't load challenges. Pull down to try again."
            } finally {
                isLoading = false
            }
        }
    }
}