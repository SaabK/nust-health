package pk.edu.nust.nusthealth.util

/**
 * Estimates calories burned from walking, based on step count and
 * the student's weight. This is a widely-used approximation in fitness
 * apps -- not medically precise, but reasonable without needing heart-rate
 * or accelerometer-intensity data we don't have access to.
 *
 * Formula basis: walking burns roughly 0.04-0.05 kcal per step per kg
 * of body weight at a moderate pace. We use 0.045 as a reasonable middle
 * estimate.
 */
object CalorieCalculator {

    private const val KCAL_PER_STEP_PER_KG = 0.00045 // per step, per kg bodyweight

    /**
     * Returns estimated calories burned.
     * @param steps total step count
     * @param weightKg the student's weight in kilograms
     */
    fun calculateCalories(steps: Long, weightKg: Int): Double {
        if (weightKg <= 0) return 0.0
        return steps * KCAL_PER_STEP_PER_KG * weightKg
    }
}