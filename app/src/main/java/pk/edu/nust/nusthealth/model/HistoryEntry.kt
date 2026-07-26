package pk.edu.nust.nusthealth.model

/**
 * One day's entry in the student's own history -- distinct from
 * LeaderboardEntry, which represents one student's row among many.
 * This is "my steps on this specific day."
 */
data class HistoryEntry(
    val date: String = "",   // yyyy-MM-dd
    val steps: Long = 0
)