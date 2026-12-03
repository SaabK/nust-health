package pk.edu.nust.nusthealth.data.remote

import android.content.Context
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import pk.edu.nust.nusthealth.model.LeaderboardEntry
import pk.edu.nust.nusthealth.model.WeeklyPlacement
import pk.edu.nust.nusthealth.util.LeagueWeek
import java.time.LocalDate

/** Last week's top 3, plus whether the results are locked in or still provisional. */
data class LastWeekResult(
    val weekNumber: Int,
    val isFinal: Boolean,
    val podium: List<LeaderboardEntry>
)

class LeagueRepository(context: Context) {

    private val firestore = FirebaseFirestore.getInstance()
    private val prefs = context.getSharedPreferences("league_prefs", Context.MODE_PRIVATE)

    private data class Tally(val uid: String, val displayName: String, val steps: Long)

    suspend fun finalizeCompletedWeeks() {
        try {
            val today = LocalDate.now()
            val checkedThrough = prefs.getString(KEY_CHECKED_THROUGH, null)?.let { LocalDate.parse(it) }

            val pending = LeagueWeek.finalWeeks(today)
                .filter { checkedThrough == null || it.isAfter(checkedThrough) }

            for (monday in pending) {
                val ref = firestore.collection("weekly_results").document(monday.toString())
                if (!ref.get().await().exists()) {
                    writeWeek(monday, ref)
                }
                prefs.edit().putString(KEY_CHECKED_THROUGH, monday.toString()).apply()
            }
        } catch (e: Exception) {
            // Offline, or another phone wrote this week first (write-once rules).
            // Either way, we simply try again on the next load.
        }
    }

    suspend fun getLastWeekResult(): LastWeekResult? {
        val today = LocalDate.now()
        val lastMonday = LeagueWeek.mondayOf(today).minusWeeks(1)
        if (lastMonday.isBefore(LeagueWeek.mondayOf(LeagueWeek.LEAGUE_START))) return null

        val doc = firestore.collection("weekly_results").document(lastMonday.toString()).get().await()

        val podium: List<LeaderboardEntry> = if (doc.exists()) {
            @Suppress("UNCHECKED_CAST")
            val rows = doc.get("standings") as? List<Map<String, Any>> ?: emptyList()
            rows.take(3).map { row ->
                LeaderboardEntry(
                    uid = row["uid"] as? String ?: "",
                    displayName = row["displayName"] as? String ?: "Unknown",
                    department = "",
                    steps = (row["steps"] as? Number)?.toLong() ?: 0L
                )
            }
        } else if (LeagueWeek.isFinal(lastMonday, today)) {
            computeStandings(lastMonday).take(3).map {
                LeaderboardEntry(uid = it.uid, displayName = it.displayName, department = "", steps = it.steps)
            }
        } else {
            emptyList() // Monday/Tuesday: skip the expensive live calculation
        }

        return LastWeekResult(
            weekNumber = LeagueWeek.weekNumber(lastMonday),
            isFinal = LeagueWeek.isFinal(lastMonday, today),
            podium = podium
        )
    }

    /** The signed-in student's top-10 finishes. The shared logic lives in StudentStatsRepository. */
    suspend fun getMyPlacements(): List<WeeklyPlacement> {
        val myUid = FirebaseAuth.getInstance().currentUser?.uid ?: return emptyList()
        return StudentStatsRepository().getPlacements(myUid)
    }

    private suspend fun computeStandings(monday: LocalDate): List<Tally> {
        val snapshot = firestore.collection("daily_steps")
            .whereIn("date", LeagueWeek.datesOf(monday))
            .get()
            .await()

        return snapshot.documents
            .mapNotNull { doc ->
                val uid = doc.getString("uid") ?: return@mapNotNull null
                Tally(uid, doc.getString("displayName") ?: "Unknown", doc.getLong("steps") ?: 0L)
            }
            .groupBy { it.uid }
            .map { (uid, rows) -> Tally(uid, rows.first().displayName, rows.sumOf { it.steps }) }
            .filter { it.steps > 0 }
            .sortedWith(compareByDescending<Tally> { it.steps }.thenBy { it.uid })
    }

    private suspend fun writeWeek(monday: LocalDate, ref: DocumentReference) {
        val tallies = computeStandings(monday)
        val top10 = tallies.take(10)

        val data = hashMapOf<String, Any>(
            "weekStart" to monday.toString(),
            "weekEnd" to LeagueWeek.sundayOf(monday).toString(),
            "weekNumber" to LeagueWeek.weekNumber(monday),
            "year" to LeagueWeek.weekYear(monday),
            "participantCount" to tallies.size,
            "standings" to top10.mapIndexed { index, t ->
                hashMapOf<String, Any>(
                    "rank" to index + 1,
                    "uid" to t.uid,
                    "displayName" to t.displayName,
                    "steps" to t.steps
                )
            },
            "topUids" to top10.map { it.uid },
            "finalizedAt" to Timestamp.now()
        )

        ref.set(data).await()
    }

    companion object {
        private const val KEY_CHECKED_THROUGH = "checked_through"
    }
}