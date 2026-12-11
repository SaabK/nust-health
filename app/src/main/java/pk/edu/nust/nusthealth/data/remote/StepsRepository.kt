package pk.edu.nust.nusthealth.data.remote

import android.util.Log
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
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import kotlinx.coroutines.CancellationException
import java.util.concurrent.ConcurrentHashMap

class StepsRepository {

    private val firestore = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val userRepository = UserRepository()

    /**
     * Saves a daily document WITHOUT waiting for the server. Firestore stores
     * the write on the phone immediately (even offline, even across app
     * restarts) and sends it when a connection is available. Waiting for the
     * confirmation would freeze the caller for as long as the phone is offline.
     */
    private fun queueDailyWrite(docId: String, data: Map<String, Any>) {
        firestore.collection("daily_steps").document(docId).set(data)
            .addOnFailureListener { e -> Log.w("StepsRepository", "Daily write was rejected", e) }
    }

    suspend fun uploadTodaySteps(steps: Long) {
        val user = auth.currentUser ?: throw IllegalStateException("No signed-in user")
        val today = LocalDate.now().toString()

        // If the profile can't be read (offline and never saved on this phone),
        // skip: uploading now would overwrite the student's real name with "Unknown".
        val profile = userRepository.getUserProfile() ?: return

        queueDailyWrite(
            docId = "${user.uid}_$today",
            data = hashMapOf(
                "uid" to user.uid,
                "displayName" to profile.displayName,
                "department" to profile.department,
                "date" to today,
                "steps" to steps,
                "updatedAt" to Timestamp.now()
            )
        )
    }

    /**
     * Re-fetches and re-uploads the last [days] days of step data from
     * Health Connect, so past days stay accurate even if the app wasn't
     * opened on those days. Writes are queued, so this finishes instantly
     * even offline.
     */
    suspend fun backfillRecentDays(
        healthConnectRepository: HealthConnectRepository,
        days: Int = 7
    ) {
        val user = auth.currentUser ?: return
        val today = LocalDate.now()
        val profile = userRepository.getUserProfile() ?: return

        for (i in 1 until days) {
            val date = today.minusDays(i.toLong())
            val steps = healthConnectRepository.readStepsForDate(date)

            queueDailyWrite(
                docId = "${user.uid}_$date",
                data = hashMapOf(
                    "uid" to user.uid,
                    "displayName" to profile.displayName,
                    "department" to profile.department,
                    "date" to date.toString(),
                    "steps" to steps,
                    "updatedAt" to Timestamp.now()
                )
            )
        }
    }

    private suspend fun fetchTodayLeaderboard(): List<LeaderboardEntry> {
        val today = LocalDate.now().toString()
        val snapshot = firestore.collection("daily_steps")
            .whereEqualTo("date", today)
            .orderBy("steps", Query.Direction.DESCENDING)
            .get()
            .await()
        return snapshot.documents.mapNotNull { it.toObject(LeaderboardEntry::class.java) }
    }

    private suspend fun fetchWeeklyLeaderboard(): List<LeaderboardEntry> {
        val today = LocalDate.now()
        val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val dates = generateSequence(monday) { it.plusDays(1) }
            .takeWhile { !it.isAfter(today) }
            .map { it.toString() }
            .toList()
        return fetchAndSummarizeByDates(dates)
    }

    private suspend fun fetchMonthlyLeaderboard(): List<LeaderboardEntry> {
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

    private suspend fun fetchAllTimeLeaderboard(): List<LeaderboardEntry> {
        val snapshot = firestore.collection("daily_steps").get().await()
        val entries = snapshot.documents.mapNotNull { it.toObject(LeaderboardEntry::class.java) }
        return summarize(entries)
    }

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

    /** The current user's rank on today's leaderboard (1-based), or null if not ranked yet. */
    suspend fun getMyTodayRank(): Int? {
        val user = auth.currentUser ?: return null
        val leaderboard = getTodayLeaderboard()
        val index = leaderboard.indexOfFirst { it.uid == user.uid }
        return if (index == -1) null else index + 1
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
     * Same as getMyHistory(), but batches whereIn calls in groups of 30 to
     * support ranges longer than Firestore's single-query cap.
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

    /** (date, steps) pairs for streak calculation, oldest to newest, missing days as 0. */
    suspend fun getMyStepsForStreak(days: Int = 30): List<Pair<String, Long>> {
        val history = getMyHistory(days)
        return history.map { it.date to it.steps }
    }

    /** The current user's total lifetime steps. */
    suspend fun getMyLifetimeSteps(): Long {
        val user = auth.currentUser ?: return 0L
        val snapshot = firestore.collection("daily_steps")
            .whereEqualTo("uid", user.uid)
            .get()
            .await()
        return snapshot.documents.sumOf { it.getLong("steps") ?: 0L }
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

    // ---- Shared leaderboard copies (Step 69) ----

    suspend fun getTodayLeaderboard(): List<LeaderboardEntry> =
        sharedBoard("today_${LocalDate.now()}", TODAY_TTL_MS) { fetchTodayLeaderboard() }

    suspend fun getWeeklyLeaderboard(): List<LeaderboardEntry> {
        val monday = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        return sharedBoard("week_$monday", WEEK_TTL_MS) { fetchWeeklyLeaderboard() }
    }

    suspend fun getMonthlyLeaderboard(): List<LeaderboardEntry> =
        sharedBoard("month_${LocalDate.now().withDayOfMonth(1)}", MONTH_TTL_MS) { fetchMonthlyLeaderboard() }

    suspend fun getAllTimeLeaderboard(): List<LeaderboardEntry> =
        sharedBoard("alltime", ALL_TIME_TTL_MS) { fetchAllTimeLeaderboard() }

    /**
     * Returns a leaderboard from the cheapest place that has a fresh copy:
     * 1. this phone's memory (free), 2. the shared copy in Firestore (one read,
     * the same for everyone), 3. calculated from scratch, then shared so the
     * next student doesn't have to repeat the work.
     * If the calculation fails (e.g. offline), an old shared copy is used instead of an error.
     */
    private suspend fun sharedBoard(
        key: String,
        ttlMs: Long,
        calculate: suspend () -> List<LeaderboardEntry>
    ): List<LeaderboardEntry> {
        val now = System.currentTimeMillis()

        memory[key]?.let { if (now - it.savedAt < minOf(ttlMs, MEMORY_TTL_MS)) return it.entries }

        val ref = firestore.collection("leaderboard_cache").document(key)
        val shared: DocumentSnapshot? = try {
            ref.get().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }

        val sharedEntries = if (shared != null && shared.exists()) readEntries(shared) else null
        val sharedAt = shared?.getTimestamp("computedAt")?.toDate()?.time ?: 0L
        if (sharedEntries != null && now - sharedAt < ttlMs) {
            memory[key] = MemoryBoard(sharedEntries, now)
            return sharedEntries
        }

        val fresh = try {
            calculate()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return sharedEntries ?: throw e
        }

        memory[key] = MemoryBoard(fresh, now)
        // Not awaited: sharing is a favor to other students and must never slow this screen down.
        ref.set(
            hashMapOf(
                "computedAt" to FieldValue.serverTimestamp(),
                "entries" to fresh.take(MAX_SHARED_ENTRIES).map {
                    hashMapOf(
                        "uid" to it.uid,
                        "displayName" to it.displayName,
                        "department" to it.department,
                        "steps" to it.steps
                    )
                }
            )
        ).addOnFailureListener { e -> Log.w("StepsRepository", "Shared leaderboard copy wasn't saved", e) }

        return fresh
    }

    private fun readEntries(doc: DocumentSnapshot): List<LeaderboardEntry> {
        @Suppress("UNCHECKED_CAST")
        val rows = doc.get("entries") as? List<Map<String, Any>> ?: return emptyList()
        return rows.map { row ->
            LeaderboardEntry(
                uid = row["uid"] as? String ?: "",
                displayName = row["displayName"] as? String ?: "",
                department = row["department"] as? String ?: "",
                steps = (row["steps"] as? Number)?.toLong() ?: 0L
            )
        }
    }

    private class MemoryBoard(val entries: List<LeaderboardEntry>, val savedAt: Long)

    companion object {
        private val memory = ConcurrentHashMap<String, MemoryBoard>()
        private const val MEMORY_TTL_MS = 2L * 60 * 1000
        private const val MAX_SHARED_ENTRIES = 300
        private const val TODAY_TTL_MS = 10L * 60 * 1000
        private const val WEEK_TTL_MS = 15L * 60 * 1000
        private const val MONTH_TTL_MS = 60L * 60 * 1000
        private const val ALL_TIME_TTL_MS = 12L * 60 * 60 * 1000
    }
}