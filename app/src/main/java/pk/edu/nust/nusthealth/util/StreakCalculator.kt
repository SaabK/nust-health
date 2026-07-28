package pk.edu.nust.nusthealth.util

/**
 * Computes current and longest streaks from a list of (date, steps) pairs,
 * assumed to be a CONTIGUOUS range of consecutive calendar dates
 * (missing days included as 0, not omitted).
 *
 * A day "counts" toward the streak only if steps >= dailyGoal --
 * a streak represents real consistency toward the student's actual goal,
 * not just any nonzero activity.
 */
object StreakCalculator {

    fun calculateStreaks(entries: List<Pair<String, Long>>, dailyGoal: Int): StreakResult {
        if (entries.isEmpty() || dailyGoal <= 0) return StreakResult(0, 0)

        var longestStreak = 0
        var runningStreak = 0

        for ((_, steps) in entries) {
            if (steps >= dailyGoal) {
                runningStreak++
                longestStreak = maxOf(longestStreak, runningStreak)
            } else {
                runningStreak = 0
            }
        }

        var currentStreak = 0
        for (i in entries.indices.reversed()) {
            if (entries[i].second >= dailyGoal) {
                currentStreak++
            } else {
                break
            }
        }

        return StreakResult(currentStreak, longestStreak)
    }
}

data class StreakResult(val currentStreak: Int, val longestStreak: Int)