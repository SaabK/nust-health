package pk.edu.nust.nusthealth.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import pk.edu.nust.nusthealth.data.health.HealthConnectRepository

enum class HealthConnectStatus {
    CHECKING,
    NOT_INSTALLED,
    NEEDS_PERMISSION,  // installed, but we don't have read-steps access yet
    READY              // installed AND permission granted -- fully usable
}

class HealthConnectViewModel(application: Application) : AndroidViewModel(application) {

    val healthConnectRepository = HealthConnectRepository(application)

    var status by mutableStateOf(HealthConnectStatus.CHECKING)
        private set

    init {
        checkAvailability()
    }

    fun checkAvailability() {
        if (!healthConnectRepository.isAvailable()) {
            status = HealthConnectStatus.NOT_INSTALLED
            return
        }

        // Availability check is synchronous, but permission check requires
        // a suspend call -- so we launch a coroutine tied to this ViewModel's
        // lifecycle (viewModelScope), which auto-cancels if the ViewModel
        // is cleared, preventing leaks.
        viewModelScope.launch {
            status = if (healthConnectRepository.hasPermissions()) {
                HealthConnectStatus.READY
            } else {
                HealthConnectStatus.NEEDS_PERMISSION
            }
        }
    }

    /** Called after the permission request UI returns, regardless of result. */
    fun onPermissionResultReceived() {
        checkAvailability()
    }
}