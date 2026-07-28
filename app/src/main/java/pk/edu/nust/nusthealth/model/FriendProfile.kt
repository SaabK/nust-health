package pk.edu.nust.nusthealth.model

data class FriendProfile(
    val uid: String = "",
    val displayName: String = "",
    val department: String = "",
    val todaySteps: Long = 0,
    val weeklySteps: Long = 0,
    val level: Int = 0
)