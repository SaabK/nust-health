package pk.edu.nust.nusthealth.model

data class Badge(
    val id: String,
    val title: String,
    val description: String,
    val thresholdSteps: Long,
    val isUnlocked: Boolean = false
)

fun milestoneBadges(lifetimeSteps: Long): List<Badge> {
    val definitions = listOf(
        Triple("first_walk", "First Walk", "Take your first steps"),
        Triple("steps_5k", "5,000 Steps", "Reach 5,000 lifetime steps"),
        Triple("steps_10k", "10,000 Steps", "Reach 10,000 lifetime steps"),
        Triple("steps_25k", "25,000 Steps", "Reach 25,000 lifetime steps"),
        Triple("steps_100k", "100,000 Lifetime Steps", "Reach 100,000 lifetime steps")
    )
    val thresholds = listOf(1L, 5000L, 10000L, 25000L, 100000L)

    return definitions.mapIndexed { index, (id, title, description) ->
        val threshold = thresholds[index]
        Badge(
            id = id,
            title = title,
            description = description,
            thresholdSteps = threshold,
            isUnlocked = lifetimeSteps >= threshold
        )
    }
}

/**
 * Streak badges -- now buildable, since StreakCalculator exists.
 * Uses LONGEST streak (not current) so a badge stays permanently
 * earned once achieved, rather than "un-unlocking" if today's streak breaks.
 */
fun streakBadges(longestStreak: Int): List<Badge> {
    val definitions = listOf(
        Triple("streak_week", "One Week Streak", "Walk 7 days in a row"),
        Triple("streak_month", "One Month Streak", "Walk 30 days in a row")
    )
    val thresholds = listOf(7L, 30L)

    return definitions.mapIndexed { index, (id, title, description) ->
        val threshold = thresholds[index]
        Badge(
            id = id,
            title = title,
            description = description,
            thresholdSteps = threshold, // reused field name, represents "days" here
            isUnlocked = longestStreak >= threshold
        )
    }
}