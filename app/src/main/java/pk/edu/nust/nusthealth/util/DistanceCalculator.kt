package pk.edu.nust.nusthealth.util

/**
 * Converts step count to estimated distance walked, based on the
 * student's height. Stride length is commonly estimated as a fraction
 * of height (~0.415 for average adult stride, a widely used approximation
 * in fitness apps) -- not exact, but reasonable without needing GPS/pedometer
 * calibration data we don't have.
 */
object DistanceCalculator {

    private const val STRIDE_LENGTH_FACTOR = 0.415

    /**
     * Returns estimated distance in kilometres.
     * @param steps total step count
     * @param heightCm the student's height in centimetres
     */
    fun calculateDistanceKm(steps: Long, heightCm: Int): Double {
        if (heightCm <= 0) return 0.0

        val strideLengthMeters = (heightCm / 100.0) * STRIDE_LENGTH_FACTOR
        val totalMeters = steps * strideLengthMeters
        return totalMeters / 1000.0
    }
}