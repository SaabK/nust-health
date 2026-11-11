package pk.edu.nust.nusthealth.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import pk.edu.nust.nusthealth.data.remote.UserRepository

/**
 * NUST schools/institutes. Single source of truth: used by the onboarding
 * dropdown AND the leaderboard department filter, so editing this list
 * updates both automatically.
 */
val NUST_DEPARTMENTS = listOf(
    "SMME",
    "NICE",
    "ASAB",
    "SEECS",
    "SCME",
    "SCEE",
    "IESE",
    "IGIS",
    "S3H",
    "NBS",
    "SNS",
    "SADA",
    "SINES",
    "USPCAS-E"
)

class DisplayNameViewModel : ViewModel() {

    private val userRepository = UserRepository()

    var name by mutableStateOf("")
        private set

    var department by mutableStateOf(NUST_DEPARTMENTS.first())
        private set

    var heightText by mutableStateOf("")
        private set

    var weightText by mutableStateOf("")
        private set

    var isSaving by mutableStateOf(false)
        private set

    var errorMessage by mutableStateOf<String?>(null)
        private set

    fun onNameChanged(newName: String) {
        name = newName
        errorMessage = null
    }

    fun onDepartmentSelected(newDepartment: String) {
        department = newDepartment
    }

    fun onHeightChanged(newHeight: String) {
        if (newHeight.all { it.isDigit() } && newHeight.length <= 3) {
            heightText = newHeight
            errorMessage = null
        }
    }

    fun onWeightChanged(newWeight: String) {
        if (newWeight.all { it.isDigit() } && newWeight.length <= 3) {
            weightText = newWeight
            errorMessage = null
        }
    }

    fun onSaveClicked(onSuccess: () -> Unit) {
        val trimmed = name.trim()

        if (trimmed.length < 2) {
            errorMessage = "Please enter at least 2 characters"
            return
        }
        if (trimmed.length > 30) {
            errorMessage = "Please keep it under 30 characters"
            return
        }

        val height = heightText.toIntOrNull()
        if (height == null || height < 100 || height > 250) {
            errorMessage = "Please enter a valid height in cm (100-250)"
            return
        }

        val weight = weightText.toIntOrNull()
        if (weight == null || weight < 30 || weight > 200) {
            errorMessage = "Please enter a valid weight in kg (30-200)"
            return
        }

        isSaving = true
        errorMessage = null

        viewModelScope.launch {
            try {
                userRepository.setUserProfile(trimmed, department, height, weight)
                isSaving = false
                onSuccess()
            } catch (exception: Exception) {
                isSaving = false
                errorMessage = "Couldn't save your profile. Please try again."
            }
        }
    }
}