package pk.edu.nust.nusthealth.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import pk.edu.nust.nusthealth.data.remote.FriendsRepository
import pk.edu.nust.nusthealth.model.FriendProfile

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
            friends = friendsRepository.getMyFriendsWithStats()
            isLoading = false
        }
    }
}