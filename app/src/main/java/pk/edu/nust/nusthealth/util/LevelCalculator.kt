package pk.edu.nust.nusthealth.util

/**
 * Level system based on lifetime steps. Uses a scaling formula so each
 * level requires progressively more steps than the last -- matches your
 * spec's example (L1=5k, L2=15k, L3=30k) which grows roughly quadratically
 * rather than linearly, so we model it that way rather than hardcoding
 * a short list that would run out.
 *
 * Formula: level N requires (N * (N + 1) / 2) * 5000 lifetime steps.
 * Check: N=1 -> 1*2/2*5000 = 5000. N=2 -> 2*3/2*5000 = 15000.
 * N=3 -> 3*4/2*5000 = 30000. Matches your examples exactly.
 */
object LevelCalculator {

    private const val BASE_STEPS = 5000L

    fun stepsRequiredForLevel(level: Int): Long {
        return (level.toLong() * (level + 1) / 2) * BASE_STEPS
    }

    /** Returns the student's current level based on lifetime steps. */
    fun currentLevel(lifetimeSteps: Long): Int {
        var level = 0
        while (stepsRequiredForLevel(level + 1) <= lifetimeSteps) {
            level++
        }
        return level
    }

    /** Steps into the CURRENT level (for a progress bar toward the next one). */
    fun stepsIntoCurrentLevel(lifetimeSteps: Long): Long {
        val level = currentLevel(lifetimeSteps)
        val currentLevelFloor = if (level == 0) 0L else stepsRequiredForLevel(level)
        return lifetimeSteps - currentLevelFloor
    }

    /** Steps needed to reach the NEXT level (for progress bar total/denominator). */
    fun stepsForNextLevel(lifetimeSteps: Long): Long {
        val level = currentLevel(lifetimeSteps)
        val currentLevelFloor = if (level == 0) 0L else stepsRequiredForLevel(level)
        val nextLevelFloor = stepsRequiredForLevel(level + 1)
        return nextLevelFloor - currentLevelFloor
    }
}