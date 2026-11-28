package pk.edu.nust.nusthealth.util

import pk.edu.nust.nusthealth.data.remote.MAX_DAILY_GOAL
import pk.edu.nust.nusthealth.data.remote.MIN_DAILY_GOAL

/**
 * Remembers what each student's daily goal was on any given day. The history
 * is a map of "date the goal took effect" -> goal, e.g.
 * {"2000-01-01": 10000, "2026-08-10": 15000}. A day uses the most recent
 * entry on or before it.
 */
object GoalHistory {

    /** Key for "the goal before the first recorded change". Sorts before any real date. */
    const val BASELINE_KEY = "2000-01-01"

    /**
     * The goal that applied on [date] ("yyyy-MM-dd"). With no history yet,
     * the student has never changed their goal, so the current goal applies
     * to every day. Values are clamped to the allowed range so a tampered
     * entry can't make streaks or ratings trivial.
     */
    fun goalFor(date: String, history: Map<String, Int>, currentGoal: Int): Int {
        if (history.isEmpty()) return currentGoal

        // "yyyy-MM-dd" strings sort the same way the dates do.
        val key = history.keys.filter { it <= date }.maxOrNull()
            ?: history.keys.minOrNull()
            ?: return currentGoal

        return history.getValue(key).coerceIn(MIN_DAILY_GOAL, MAX_DAILY_GOAL)
    }
}