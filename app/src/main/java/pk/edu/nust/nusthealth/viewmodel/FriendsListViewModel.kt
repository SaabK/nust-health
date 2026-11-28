package pk.edu.nust.nusthealth.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import pk.edu.nust.nusthealth.data.remote.FriendsRepository
import pk.edu.nust.nusthealth.model.FriendProfile
import pk.edu.nust.nusthealth.util.safely

class FriendsListViewModel : ViewModel() {

    private val friendsRepository = FriendsRepository()

    var friends by mutableStateOf<List<FriendProfile>>(emptyList())
        private set

    var isLoading by mutableStateOf(true)
        private set

    init {
        load()
    }

    fun load() {
        isLoading = true
        viewModelScope.launch {
            // On failure (e.g. offline, friends never loaded here) keep the
            // previous list instead of crashing or wiping it.
            friends = safely { friendsRepository.getMyFriendsWithStats() } ?: friends
            isLoading = false
        }
    }
}