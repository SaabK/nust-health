package pk.edu.nust.nusthealth.util

import pk.edu.nust.nusthealth.model.Achievement
import pk.edu.nust.nusthealth.model.WeeklyPlacement
import java.time.LocalDate

/** Everything the Achievements screen needs, computed from league placements. */
data class LeagueProgress(
    val top10Finishes: Int,
    val podiums: Int,
    val wins: Int,
    val bestPodiumStreak: Int,
    val currentPodiumStreak: Int,
    val achievements: List<Achievement>
)

/**
 * Pure logic, no Firebase. Streaks count consecutive league weeks (Mondays
 * exactly 7 days apart), so a week outside the top 3 breaks a podium streak.
 */
object AchievementCalculator {

    fun evaluate(placements: List<WeeklyPlacement>, today: LocalDate = LocalDate.now()): LeagueProgress {
        // Every placement is already a top-10 finish by construction.
        val top10Weeks = placements.map { it.weekStart }
        val podiumWeeks = placements.filter { it.rank <= 3 }.map { it.weekStart }
        val wins = placements.count { it.rank == 1 }

        val bestPodiumStreak = longestRun(podiumWeeks)
        val bestTop10Streak = longestRun(top10Weeks)
        val currentPodiumStreak = currentRun(podiumWeeks, LeagueWeek.finalWeeks(today).lastOrNull())

        val achievements = listOf(
            Achievement("top10", "Top 10 Finish", "Finish in the top 10 of a weekly league", 1, top10Weeks.size),
            Achievement("podium", "Podium Finish", "Finish in the top 3 of a weekly league", 1, podiumWeeks.size),
            Achievement("champion", "Weekly Champion", "Finish 1st in a weekly league", 1, wins),
            Achievement("contender", "Contender", "Finish in the top 10 in 5 different weeks", 5, top10Weeks.size),
            Achievement("back_to_back", "Back-to-Back", "Finish in the top 3 two weeks in a row", 2, bestPodiumStreak),
            Achievement("podium_streak", "Podium Streak", "Finish in the top 3 four weeks in a row", 4, bestPodiumStreak),
            Achievement("iron_streak", "Iron Streak", "Finish in the top 10 four weeks in a row", 4, bestTop10Streak),
            Achievement("dynasty", "Dynasty", "Win three weekly leagues", 3, wins)
        )

        return LeagueProgress(
            top10Finishes = top10Weeks.size,
            podiums = podiumWeeks.size,
            wins = wins,
            bestPodiumStreak = bestPodiumStreak,
            currentPodiumStreak = currentPodiumStreak,
            achievements = achievements
        )
    }

    /** Longest run of consecutive weeks within the given week-start dates. */
    private fun longestRun(weeks: List<LocalDate>): Int {
        if (weeks.isEmpty()) return 0
        val sorted = weeks.distinct().sorted()
        var best = 1
        var run = 1
        for (i in 1 until sorted.size) {
            run = if (sorted[i] == sorted[i - 1].plusWeeks(1)) run + 1 else 1
            best = maxOf(best, run)
        }
        return best
    }

    /** Run of consecutive weeks ending at the latest final week (0 if it isn't in the set). */
    private fun currentRun(weeks: List<LocalDate>, latestFinalWeek: LocalDate?): Int {
        if (latestFinalWeek == null) return 0
        val weekSet = weeks.toSet()
        var count = 0
        var cursor: LocalDate = latestFinalWeek
        while (cursor in weekSet) {
            count++
            cursor = cursor.minusWeeks(1)
        }
        return count
    }
}