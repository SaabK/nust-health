package pk.edu.nust.nusthealth.model

data class HistoryEntry(
    val date: String = "",
    val steps: Long = 0,
    val distanceKm: Double = 0.0,
    val calories: Double = 0.0
)