package pk.edu.nust.nusthealth.util

import pk.edu.nust.nusthealth.model.WeeklyPlacement
import java.time.LocalDate

/** score is null when the student is too new to be rated. */
data class RatingResult(val score: Double?, val title: String)

/**
 * Pure logic, no Firebase. The three constants below are the tuning knobs:
 * change them and every student's rating updates at their next daily recalculation.
 */
object RatingCalculator {

    const val WINDOW_DAYS = 30
    const val LEAGUE_WEEKS = 8
    const val MIN_ACCOUNT_AGE_DAYS = 7

    private const val ACTIVE_DAY_STEPS = 8_000
    private const val VOLUME_TARGET_STEPS = 10_000.0

    private const val UNRATED = "Unrated"

    /**
     * @param accountAgeDays days since the student's account was created
     * @param completedDaySteps steps for each COMPLETED day in the window (today excluded)
     * @param placements the student's top-10 league finishes
     * @param leagueWeeks the Mondays of the recent final weeks that count for this student
     */
    fun calculate(
        accountAgeDays: Int,
        completedDaySteps: List<Long>,
        placements: List<WeeklyPlacement>,
        leagueWeeks: List<LocalDate>
    ): RatingResult {
        if (accountAgeDays < MIN_ACCOUNT_AGE_DAYS || completedDaySteps.isEmpty()) {
            return RatingResult(null, UNRATED)
        }

        val consistency = completedDaySteps.count { it >= ACTIVE_DAY_STEPS }.toDouble() / completedDaySteps.size
        val volume = (completedDaySteps.average() / VOLUME_TARGET_STEPS).coerceIn(0.0, 1.0)

        val combined = if (leagueWeeks.isEmpty()) {
            // No finished league week applies yet, so don't penalize anyone for it.
            consistency * 0.55 + volume * 0.45
        } else {
            val rankByWeek = placements.associate { it.weekStart to it.rank }
            val league = leagueWeeks.map { weekPoints(rankByWeek[it]) }.average()
            consistency * 0.40 + volume * 0.30 + league * 0.30
        }

        // Round to one decimal place, e.g. 0.674 becomes 6.7.
        val score = (Math.round(combined * 100.0) / 10.0).coerceIn(0.0, 10.0)
        return RatingResult(score, titleFor(score))
    }

    private fun weekPoints(rank: Int?): Double = when {
        rank == null -> 0.0
        rank == 1 -> 1.0
        rank <= 3 -> 0.75
        rank <= 10 -> 0.4
        else -> 0.0
    }

    fun titleFor(score: Double): String = when {
        score < 2.0 -> "Rookie"
        score < 4.0 -> "Stroller"
        score < 6.0 -> "Walker"
        score < 8.0 -> "Strider"
        score < 9.0 -> "Marathoner"
        else -> "Legend"
    }
}