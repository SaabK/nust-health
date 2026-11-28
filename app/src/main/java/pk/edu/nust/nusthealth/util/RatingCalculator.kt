package pk.edu.nust.nusthealth.util

import pk.edu.nust.nusthealth.model.WeeklyPlacement
import java.time.LocalDate

/** score is null when the student is too new to be rated. */
data class RatingResult(val score: Double?, val title: String)

/**
 * Pure logic, no Firebase. The constants below are the tuning knobs: change
 * them and every student's rating updates at their next daily recalculation.
 *
 *   Consistency 25%  share of days with 8,000+ steps
 *   Volume      25%  average daily steps against 10,000
 *   Goal Power  20%  days the goal was reached, worth more for bigger goals
 *   League      30%  weekly league results over the last 8 weeks
 */
object RatingCalculator {

    const val WINDOW_DAYS = 30
    const val LEAGUE_WEEKS = 8
    const val MIN_ACCOUNT_AGE_DAYS = 7

    /** A goal of this size or more earns full credit on a day it's reached. */
    const val GOAL_CREDIT_CAP = 20_000

    private const val ACTIVE_DAY_STEPS = 8_000
    private const val VOLUME_TARGET_STEPS = 10_000.0

    private const val WEIGHT_CONSISTENCY = 25.0
    private const val WEIGHT_VOLUME = 25.0
    private const val WEIGHT_GOAL = 20.0
    private const val WEIGHT_LEAGUE = 30.0

    private const val UNRATED = "Unrated"

    /**
     * @param accountAgeDays days since the student's account was created
     * @param completedDays (date "yyyy-MM-dd", steps) for each COMPLETED day in the window
     * @param goalFor the student's daily goal on a given date
     * @param placements the student's top-10 league finishes
     * @param leagueWeeks the Mondays of the recent final weeks that count for this student
     */
    fun calculate(
        accountAgeDays: Int,
        completedDays: List<Pair<String, Long>>,
        goalFor: (String) -> Int,
        placements: List<WeeklyPlacement>,
        leagueWeeks: List<LocalDate>
    ): RatingResult {
        if (accountAgeDays < MIN_ACCOUNT_AGE_DAYS || completedDays.isEmpty()) {
            return RatingResult(null, UNRATED)
        }

        val steps = completedDays.map { it.second }
        val consistency = steps.count { it >= ACTIVE_DAY_STEPS }.toDouble() / steps.size
        val volume = (steps.average() / VOLUME_TARGET_STEPS).coerceIn(0.0, 1.0)
        val goalPower = completedDays
            .map { (date, daySteps) -> goalDayCredit(daySteps, goalFor(date)) }
            .average()

        var weighted = consistency * WEIGHT_CONSISTENCY + volume * WEIGHT_VOLUME + goalPower * WEIGHT_GOAL
        var totalWeight = WEIGHT_CONSISTENCY + WEIGHT_VOLUME + WEIGHT_GOAL

        // Before any finished league week applies, don't penalize anyone for it:
        // the other three parts simply fill the whole score.
        if (leagueWeeks.isNotEmpty()) {
            val rankByWeek = placements.associate { it.weekStart to it.rank }
            val league = leagueWeeks.map { weekPoints(rankByWeek[it]) }.average()
            weighted += league * WEIGHT_LEAGUE
            totalWeight += WEIGHT_LEAGUE
        }

        val combined = weighted / totalWeight

        // Round to one decimal place, e.g. 0.674 becomes 6.7.
        val score = (Math.round(combined * 100.0) / 10.0).coerceIn(0.0, 10.0)
        return RatingResult(score, titleFor(score))
    }

    /** Credit for one day: 0 if the goal wasn't reached, else goal / 20,000 (max 1). */
    fun goalDayCredit(steps: Long, goal: Int): Double =
        if (goal > 0 && steps >= goal) (goal.toDouble() / GOAL_CREDIT_CAP).coerceAtMost(1.0) else 0.0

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