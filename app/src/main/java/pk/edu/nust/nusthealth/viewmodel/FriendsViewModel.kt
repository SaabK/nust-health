package pk.edu.nust.nusthealth.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import pk.edu.nust.nusthealth.data.remote.FriendsRepository

class FriendsViewModel : ViewModel() {

    private val friendsRepository = FriendsRepository()

    var codeInput by mutableStateOf("")
        private set

    var isAdding by mutableStateOf(false)
        private set

    var message by mutableStateOf<String?>(null)
        private set

    var isError by mutableStateOf(false)
        private set

    fun onCodeChanged(newCode: String) {
        codeInput = newCode.uppercase()
        message = null
    }

    fun onAddFriendClicked() {
        if (codeInput.isBlank()) return

        isAdding = true
        message = null
        viewModelScope.launch {
            try {
                friendsRepository.addFriendByCode(codeInput)
                isError = false
                message = "Friend added!"
                codeInput = ""
            } catch (exception: Exception) {
                isError = true
                message = exception.message ?: "Couldn't add friend. Please try again."
            } finally {
                isAdding = false
            }
        }
    }
}