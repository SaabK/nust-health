package pk.edu.nust.nusthealth.model

/**
 * Landmarks with straight-line distance from NUST H-12, Islamabad, in km.
 * These are approximate real-world distances -- not actual walking-route
 * distance (which would need a maps/directions API), but close enough
 * for a fun comparison feature.
 */
private data class Landmark(val name: String, val distanceKm: Double)

private val landmarks = listOf(
    Landmark("Faisal Mosque", 18.0),
    Landmark("Daman-e-Koh", 22.0),
    Landmark("Rawalpindi Saddar", 15.0),
    Landmark("Taxila", 30.0),
    Landmark("Murree", 71.0),
//    Landmark("Mian Channu", 500.0)
)

private const val NUST_CAMPUS_LOOP_KM = 6 // approximate walking loop around campus

data class FunStatistic(val text: String)

/**
 * Generates fun comparisons based on lifetime distance walked.
 * Picks the closest landmark AT OR UNDER the lifetime distance (so we
 * don't say "you've walked to Murree" after 100m), plus a campus-loop count.
 */
fun generateFunStatistics(lifetimeDistanceKm: Double): List<FunStatistic> {
    val stats = mutableListOf<FunStatistic>()

    val reachedLandmarks = landmarks.filter { it.distanceKm <= lifetimeDistanceKm }
    val closestReached = reachedLandmarks.maxByOrNull { it.distanceKm }

    if (closestReached != null) {
        stats.add(FunStatistic("You've walked from NUST to ${closestReached.name}! (${String.format("%.0f", closestReached.distanceKm)} km)"))
    } else if (lifetimeDistanceKm > 0) {
        val nearest = landmarks.minByOrNull { it.distanceKm }
        if (nearest != null) {
            val remaining = nearest.distanceKm - lifetimeDistanceKm
            stats.add(FunStatistic("Just ${String.format("%.1f", remaining)} km more to reach ${nearest.name}!"))
        }
    }

    val loops = (lifetimeDistanceKm / NUST_CAMPUS_LOOP_KM).toInt()
    if (loops > 0) {
        stats.add(FunStatistic("You've walked around NUST campus $loops time${if (loops != 1) "s" else ""}!"))
    }

    return stats
}