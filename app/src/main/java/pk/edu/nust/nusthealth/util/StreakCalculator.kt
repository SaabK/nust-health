package pk.edu.nust.nusthealth.util

/**
 * Computes current and longest streaks from a list of (date, steps) pairs,
 * assumed to be a CONTIGUOUS range of consecutive calendar dates, oldest first
 * (missing days included as 0, not omitted).
 *
 * A day counts toward the streak only if steps reached the goal that applied
 * ON THAT DAY, so raising your goal later never shortens an existing streak.
 */
object StreakCalculator {

    fun calculateStreaks(entries: List<Pair<String, Long>>, goalFor: (String) -> Int): StreakResult {
        if (entries.isEmpty()) return StreakResult(0, 0)

        fun hitGoal(entry: Pair<String, Long>): Boolean {
            val goal = goalFor(entry.first)
            return goal > 0 && entry.second >= goal
        }

        var longestStreak = 0
        var runningStreak = 0
        for (entry in entries) {
            if (hitGoal(entry)) {
                runningStreak++
                longestStreak = maxOf(longestStreak, runningStreak)
            } else {
                runningStreak = 0
            }
        }

        // Current streak: consecutive goal days ending at the last entry (today).
        var currentStreak = 0
        for (i in entries.indices.reversed()) {
            if (hitGoal(entries[i])) currentStreak++ else break
        }

        return StreakResult(currentStreak, longestStreak)
    }

    /** One fixed goal for every day. Kept so older call sites still work. */
    fun calculateStreaks(entries: List<Pair<String, Long>>, dailyGoal: Int): StreakResult =
        calculateStreaks(entries) { dailyGoal }
}

data class StreakResult(val currentStreak: Int, val longestStreak: Int)