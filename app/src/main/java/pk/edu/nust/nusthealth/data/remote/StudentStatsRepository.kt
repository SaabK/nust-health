package pk.edu.nust.nusthealth.data.remote

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import pk.edu.nust.nusthealth.model.WeeklyPlacement
import pk.edu.nust.nusthealth.util.LeagueWeek
import java.time.LocalDate

data class StudentStepTotals(val weekSteps: Long, val monthSteps: Long)

/**
 * Stats for ANY student (the signed-in one or someone else), using only
 * data that is public. This is the single place that reads a student's
 * weekly league placements.
 */
class StudentStatsRepository {

    private val firestore = FirebaseFirestore.getInstance()

    /** Week-to-date and month-to-date steps, in at most about 31 reads. */
    suspend fun getStepTotals(uid: String): StudentStepTotals {
        val today = LocalDate.now()
        val monday = LeagueWeek.mondayOf(today)
        val firstOfMonth = today.withDayOfMonth(1)
        val start = if (monday.isBefore(firstOfMonth)) monday else firstOfMonth

        val dates = generateSequence(start) { it.plusDays(1) }
            .takeWhile { !it.isAfter(today) }
            .map { it.toString() }
            .toList()

        val stepsByDate = HashMap<String, Long>()
        for (batch in dates.chunked(30)) {
            val snapshot = firestore.collection("daily_steps")
                .whereEqualTo("uid", uid)
                .whereIn("date", batch)
                .get()
                .await()
            snapshot.documents.forEach { doc ->
                val date = doc.getString("date") ?: return@forEach
                stepsByDate[date] = doc.getLong("steps") ?: 0L
            }
        }

        // "yyyy-MM-dd" strings sort the same way the dates do.
        val weekSteps = stepsByDate.filterKeys { it >= monday.toString() }.values.sum()
        val monthSteps = stepsByDate.filterKeys { it >= firstOfMonth.toString() }.values.sum()
        return StudentStepTotals(weekSteps, monthSteps)
    }

    /** Every finished week in which this student placed in the top 10, newest first. */
    suspend fun getPlacements(uid: String): List<WeeklyPlacement> {
        val snapshot = firestore.collection("weekly_results")
            .whereArrayContains("topUids", uid)
            .get()
            .await()

        return snapshot.documents.mapNotNull { doc ->
            val weekStart = doc.getString("weekStart")?.let { LocalDate.parse(it) } ?: return@mapNotNull null

            @Suppress("UNCHECKED_CAST")
            val rows = doc.get("standings") as? List<Map<String, Any>> ?: return@mapNotNull null
            val mine = rows.firstOrNull { it["uid"] == uid } ?: return@mapNotNull null

            WeeklyPlacement(
                weekStart = weekStart,
                weekNumber = (doc.getLong("weekNumber") ?: 0L).toInt(),
                year = (doc.getLong("year") ?: 0L).toInt(),
                rank = (mine["rank"] as? Number)?.toInt() ?: return@mapNotNull null,
                steps = (mine["steps"] as? Number)?.toLong() ?: 0L,
                participants = (doc.getLong("participantCount") ?: 0L).toInt()
            )
        }.sortedByDescending { it.weekStart }
    }
}