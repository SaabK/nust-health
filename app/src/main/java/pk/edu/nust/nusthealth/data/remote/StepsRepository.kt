package pk.edu.nust.nusthealth.data.remote

import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await
import pk.edu.nust.nusthealth.model.LeaderboardEntry
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import pk.edu.nust.nusthealth.model.HistoryEntry

class StepsRepository {

    private val firestore = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val userRepository = UserRepository()

    suspend fun uploadTodaySteps(steps: Long) {
        val user = auth.currentUser ?: throw IllegalStateException("No signed-in user")
        val today = LocalDate.now().toString()
        val docId = "${user.uid}_$today"

        val profile = userRepository.getUserProfile()

        val data = hashMapOf(
            "uid" to user.uid,
            "displayName" to (profile?.displayName ?: "Unknown"),
            "department" to (profile?.department ?: ""),
            "date" to today,
            "steps" to steps,
            "updatedAt" to Timestamp.now()
        )

        firestore.collection("daily_steps")
            .document(docId)
            .set(data)
            .await()
    }

    suspend fun getTodayLeaderboard(): List<LeaderboardEntry> {
        val today = LocalDate.now().toString()
        val snapshot = firestore.collection("daily_steps")
            .whereEqualTo("date", today)
            .orderBy("steps", Query.Direction.DESCENDING)
            .get()
            .await()
        return snapshot.documents.mapNotNull { it.toObject(LeaderboardEntry::class.java) }
    }

    suspend fun getWeeklyLeaderboard(): List<LeaderboardEntry> {
        val today = LocalDate.now()
        val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val dates = generateSequence(monday) { it.plusDays(1) }
            .takeWhile { !it.isAfter(today) }
            .map { it.toString() }
            .toList()

        return fetchAndSummarizeByDates(dates)
    }

    /**
     * This month's leaderboard: 1st of the current month through today,
     * summed per student. Same pattern as weekly, just a wider date range.
     */
    suspend fun getMonthlyLeaderboard(): List<LeaderboardEntry> {
        val today = LocalDate.now()
        val firstOfMonth = today.withDayOfMonth(1)
        val dates = generateSequence(firstOfMonth) { it.plusDays(1) }
            .takeWhile { !it.isAfter(today) }
            .map { it.toString() }
            .toList()

        // whereIn supports a max of 30 values -- a month can have up to 31 days,
        // so if today is the 31st, split into two batches and merge results.
        return if (dates.size <= 30) {
            fetchAndSummarizeByDates(dates)
        } else {
            val batch1 = fetchRawEntriesByDates(dates.subList(0, 30))
            val batch2 = fetchRawEntriesByDates(dates.subList(30, dates.size))
            summarize(batch1 + batch2)
        }
    }

    /**
     * Fetches the CURRENT user's own daily step history for the last [days]
     * days (including today), sorted oldest-to-newest -- convenient for
     * displaying as a list or, later, a chart's x-axis order.
     */
    suspend fun getMyHistory(days: Int): List<HistoryEntry> {
        val user = auth.currentUser ?: return emptyList()
        val today = LocalDate.now()
        val startDate = today.minusDays((days - 1).toLong())

        val dates = generateSequence(startDate) { it.plusDays(1) }
            .takeWhile { !it.isAfter(today) }
            .map { it.toString() }
            .toList()

        // whereIn caps at 30 -- fine for daily(7)/weekly/monthly(≤31, handled
        // the same way we already split Monthly leaderboard if ever needed.
        val snapshot = firestore.collection("daily_steps")
            .whereEqualTo("uid", user.uid)
            .whereIn("date", dates)
            .get()
            .await()

        val byDate = snapshot.documents
            .mapNotNull { doc ->
                val date = doc.getString("date") ?: return@mapNotNull null
                val steps = doc.getLong("steps") ?: 0
                HistoryEntry(date, steps)
            }
            .associateBy { it.date }

        // Fill in missing days as 0 steps, so the list/chart always shows
        // a complete, evenly-spaced range rather than gaps for days with
        // no recorded data.
        return dates.map { date ->
            byDate[date] ?: HistoryEntry(date, 0)
        }
    }

    /**
     * All-time leaderboard: every daily_steps document ever created,
     * summed per student, no date filter at all.
     *
     * NOTE: this reads the entire collection every time it's called.
     * Fine at current scale (one university, one semester so far) -- would
     * need a maintained running-total field instead if this app grows to
     * years of history / many thousands of students.
     */
    suspend fun getAllTimeLeaderboard(): List<LeaderboardEntry> {
        val snapshot = firestore.collection("daily_steps")
            .get()
            .await()

        val entries = snapshot.documents.mapNotNull { it.toObject(LeaderboardEntry::class.java) }
        return summarize(entries)
    }

    private suspend fun fetchRawEntriesByDates(dates: List<String>): List<LeaderboardEntry> {
        val snapshot = firestore.collection("daily_steps")
            .whereIn("date", dates)
            .get()
            .await()
        return snapshot.documents.mapNotNull { it.toObject(LeaderboardEntry::class.java) }
    }

    private suspend fun fetchAndSummarizeByDates(dates: List<String>): List<LeaderboardEntry> {
        return summarize(fetchRawEntriesByDates(dates))
    }

    private fun summarize(entries: List<LeaderboardEntry>): List<LeaderboardEntry> {
        return entries
            .groupBy { it.uid }
            .map { (uid, group) ->
                LeaderboardEntry(
                    uid = uid,
                    displayName = group.first().displayName,
                    department = group.first().department,
                    steps = group.sumOf { it.steps }
                )
            }
            .sortedByDescending { it.steps }
    }
}