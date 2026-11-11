package pk.edu.nust.nusthealth.data.remote

import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await
import pk.edu.nust.nusthealth.data.health.HealthConnectRepository
import pk.edu.nust.nusthealth.model.HistoryEntry
import pk.edu.nust.nusthealth.model.LeaderboardEntry
import pk.edu.nust.nusthealth.util.CalorieCalculator
import pk.edu.nust.nusthealth.util.DistanceCalculator
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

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

    /**
     * Re-fetches and re-uploads the last [days] days of step data from
     * Health Connect, overwriting whatever's currently in Firestore for
     * those dates. Called on every app launch so past days' numbers stay
     * accurate even if the app wasn't opened on those exact days.
     */
    suspend fun backfillRecentDays(
        healthConnectRepository: HealthConnectRepository,
        days: Int = 7
    ) {
        val user = auth.currentUser ?: return
        val today = LocalDate.now()
        val profile = userRepository.getUserProfile()

        for (i in 1 until days) {
            val date = today.minusDays(i.toLong())
            val steps = healthConnectRepository.readStepsForDate(date)
            val docId = "${user.uid}_$date"

            val data = hashMapOf(
                "uid" to user.uid,
                "displayName" to (profile?.displayName ?: "Unknown"),
                "department" to (profile?.department ?: ""),
                "date" to date.toString(),
                "steps" to steps,
                "updatedAt" to Timestamp.now()
            )

            firestore.collection("daily_steps")
                .document(docId)
                .set(data)
                .await()
        }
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

    suspend fun getMonthlyLeaderboard(): List<LeaderboardEntry> {
        val today = LocalDate.now()
        val firstOfMonth = today.withDayOfMonth(1)
        val dates = generateSequence(firstOfMonth) { it.plusDays(1) }
            .takeWhile { !it.isAfter(today) }
            .map { it.toString() }
            .toList()

        return if (dates.size <= 30) {
            fetchAndSummarizeByDates(dates)
        } else {
            val batch1 = fetchRawEntriesByDates(dates.subList(0, 30))
            val batch2 = fetchRawEntriesByDates(dates.subList(30, dates.size))
            summarize(batch1 + batch2)
        }
    }

    suspend fun getAllTimeLeaderboard(): List<LeaderboardEntry> {
        val snapshot = firestore.collection("daily_steps").get().await()
        val entries = snapshot.documents.mapNotNull { it.toObject(LeaderboardEntry::class.java) }
        return summarize(entries)
    }

    suspend fun getMyHistory(days: Int): List<HistoryEntry> {
        val user = auth.currentUser ?: return emptyList()
        val today = LocalDate.now()
        val startDate = today.minusDays((days - 1).toLong())

        val dates = generateSequence(startDate) { it.plusDays(1) }
            .takeWhile { !it.isAfter(today) }
            .map { it.toString() }
            .toList()

        val profile = userRepository.getUserProfile()
        val heightCm = profile?.heightCm ?: 170
        val weightKg = profile?.weightKg ?: 65

        val snapshot = firestore.collection("daily_steps")
            .whereEqualTo("uid", user.uid)
            .whereIn("date", dates)
            .get()
            .await()

        val stepsByDate = snapshot.documents
            .mapNotNull { doc ->
                val date = doc.getString("date") ?: return@mapNotNull null
                val steps = doc.getLong("steps") ?: 0
                date to steps
            }
            .toMap()

        return dates.map { date ->
            val steps = stepsByDate[date] ?: 0
            HistoryEntry(
                date = date,
                steps = steps,
                distanceKm = DistanceCalculator.calculateDistanceKm(steps, heightCm),
                calories = CalorieCalculator.calculateCalories(steps, weightKg)
            )
        }
    }

    /**
     * Returns the CURRENT user's total lifetime steps -- every daily_steps
     * document ever created for their uid, summed. Powers badges/level.
     *
     * Same scalability caveat as getAllTimeLeaderboard(): reads the full
     * history every call. Fine at current scale; would need a maintained
     * running total field if this grows to years of data per student.
     */
    suspend fun getMyLifetimeSteps(): Long {
        val user = auth.currentUser ?: return 0L
        val snapshot = firestore.collection("daily_steps")
            .whereEqualTo("uid", user.uid)
            .get()
            .await()
        return snapshot.documents.sumOf { it.getLong("steps") ?: 0L }
    }

    /**
     * Returns the current user's rank on today's leaderboard (1-based),
     * or null if they have no entry today yet.
     */
    suspend fun getMyTodayRank(): Int? {
        val user = auth.currentUser ?: return null
        val leaderboard = getTodayLeaderboard()
        val index = leaderboard.indexOfFirst { it.uid == user.uid }
        return if (index == -1) null else index + 1
    }

    /**
     * Same as the period-based leaderboards, but filtered to a single
     * department. Filtering happens client-side on the already-fetched
     * list rather than adding a Firestore whereEqualTo("department", ...)
     * clause -- avoids yet another composite index requirement, and at
     * current scale (one leaderboard's worth of documents) this is cheap.
     */
    suspend fun getTodayLeaderboardByDepartment(department: String): List<LeaderboardEntry> {
        return getTodayLeaderboard().filter { it.department == department }
    }

    suspend fun getWeeklyLeaderboardByDepartment(department: String): List<LeaderboardEntry> {
        return getWeeklyLeaderboard().filter { it.department == department }
    }

    suspend fun getMonthlyLeaderboardByDepartment(department: String): List<LeaderboardEntry> {
        return getMonthlyLeaderboard().filter { it.department == department }
    }

    suspend fun getAllTimeLeaderboardByDepartment(department: String): List<LeaderboardEntry> {
        return getAllTimeLeaderboard().filter { it.department == department }
    }

    /**
     * Returns the current user's step history as (date, steps) pairs for
     * streak calculation, covering the last [days] days including today,
     * oldest to newest, with missing days filled as 0 -- matches the
     * contiguous-range assumption StreakCalculator needs.
     */
    suspend fun getMyStepsForStreak(days: Int = 30): List<Pair<String, Long>> {
        val history = getMyHistory(days)
        return history.map { it.date to it.steps }
    }

    /**
     * Same as getMyHistory(), but batches whereIn calls in groups of 30 to
     * support ranges longer than Firestore's single-query cap -- needed for
     * the heatmap's 90-day view (getMyHistory alone would throw past 30 days).
     */
    suspend fun getMyHistoryExtended(days: Int): List<HistoryEntry> {
        val user = auth.currentUser ?: return emptyList()
        val today = LocalDate.now()
        val startDate = today.minusDays((days - 1).toLong())

        val dates = generateSequence(startDate) { it.plusDays(1) }
            .takeWhile { !it.isAfter(today) }
            .map { it.toString() }
            .toList()

        val profile = userRepository.getUserProfile()
        val heightCm = profile?.heightCm ?: 170
        val weightKg = profile?.weightKg ?: 65

        val stepsByDate = mutableMapOf<String, Long>()
        for (batch in dates.chunked(30)) {
            val snapshot = firestore.collection("daily_steps")
                .whereEqualTo("uid", user.uid)
                .whereIn("date", batch)
                .get()
                .await()
            snapshot.documents.forEach { doc ->
                val date = doc.getString("date") ?: return@forEach
                stepsByDate[date] = doc.getLong("steps") ?: 0
            }
        }

        return dates.map { date ->
            val steps = stepsByDate[date] ?: 0
            HistoryEntry(
                date = date,
                steps = steps,
                distanceKm = DistanceCalculator.calculateDistanceKm(steps, heightCm),
                calories = CalorieCalculator.calculateCalories(steps, weightKg)
            )
        }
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