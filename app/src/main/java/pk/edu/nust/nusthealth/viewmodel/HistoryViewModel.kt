package pk.edu.nust.nusthealth.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import pk.edu.nust.nusthealth.data.remote.StepsRepository
import pk.edu.nust.nusthealth.model.HistoryEntry

enum class HistoryRange(val label: String, val days: Int) {
    WEEK("Last 7 Days", 7),
    MONTH("Last 30 Days", 30)
}

class HistoryViewModel : ViewModel() {

    private val stepsRepository = StepsRepository()

    var entries by mutableStateOf<List<HistoryEntry>>(emptyList())
        private set

    var isLoading by mutableStateOf(true)
        private set

    var errorMessage by mutableStateOf<String?>(null)
        private set

    var selectedRange by mutableStateOf(HistoryRange.WEEK)
        private set

    init {
        loadHistory()
    }

    fun onRangeSelected(range: HistoryRange) {
        if (range == selectedRange) return
        selectedRange = range
        loadHistory()
    }

    fun loadHistory() {
        isLoading = true
        errorMessage = null
        viewModelScope.launch {
            try {
                entries = stepsRepository.getMyHistory(selectedRange.days)
            } catch (exception: Exception) {
                errorMessage = "Couldn't load your history. Check your connection and try again."
            } finally {
                isLoading = false
            }
        }
    }

    fun totalSteps(): Long = entries.sumOf { it.steps }
    fun totalDistanceKm(): Double = entries.sumOf { it.distanceKm }
    fun totalCalories(): Double = entries.sumOf { it.calories }
}