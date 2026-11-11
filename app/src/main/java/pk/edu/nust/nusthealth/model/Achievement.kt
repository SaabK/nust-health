package pk.edu.nust.nusthealth.model

import java.time.LocalDate

/** One finished league week in which this student placed in the top 10. */
data class WeeklyPlacement(
    val weekStart: LocalDate,
    val weekNumber: Int,
    val year: Int,
    val rank: Int,
    val steps: Long,
    val participants: Int
)

/** An achievement with progress toward it. Unlocked once current reaches target. */
data class Achievement(
    val id: String,
    val title: String,
    val description: String,
    val target: Int,
    val current: Int
) {
    val isUnlocked: Boolean get() = current >= target
    val progressFraction: Float
        get() = if (target <= 0) 0f else (current.toFloat() / target.toFloat()).coerceIn(0f, 1f)
}