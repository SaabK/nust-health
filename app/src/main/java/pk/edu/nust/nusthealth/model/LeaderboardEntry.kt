package pk.edu.nust.nusthealth.model

data class LeaderboardEntry(
    val uid: String = "",
    val displayName: String = "",
    val department: String = "",
    val steps: Long = 0
)