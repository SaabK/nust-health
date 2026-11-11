package pk.edu.nust.nusthealth.model

enum class ChallengeScope { INDIVIDUAL, DEPARTMENT }

data class Challenge(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val targetSteps: Long = 0,
    val reward: String = "",
    val startDate: String = "",
    val endDate: String = "",
    val scope: ChallengeScope = ChallengeScope.INDIVIDUAL,
    val currentProgress: Long = 0
) {
    val isComplete: Boolean get() = currentProgress >= targetSteps
    val progressFraction: Float get() =
        if (targetSteps <= 0) 0f else (currentProgress.toFloat() / targetSteps.toFloat()).coerceIn(0f, 1f)
}