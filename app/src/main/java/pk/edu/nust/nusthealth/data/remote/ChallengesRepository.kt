package pk.edu.nust.nusthealth.data.remote

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import pk.edu.nust.nusthealth.model.Challenge
import pk.edu.nust.nusthealth.model.ChallengeScope
import java.time.LocalDate

class ChallengesRepository {

    private val firestore = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val userRepository = UserRepository()

    /**
     * Fetches every challenge document from Firestore and computes this
     * student's live progress toward each one, based on its custom
     * date range and scope.
     */
    suspend fun getMyChallenges(): List<Challenge> {
        val myUid = auth.currentUser?.uid ?: return emptyList()
        val profile = userRepository.getUserProfile()
        val myDepartment = profile?.department ?: ""

        val snapshot = firestore.collection("challenges").get().await()

        return snapshot.documents.mapNotNull { doc ->
            val title = doc.getString("title") ?: return@mapNotNull null
            val description = doc.getString("description") ?: ""
            val targetSteps = doc.getLong("targetSteps") ?: 0L
            val reward = doc.getString("reward") ?: ""
            val startDate = doc.getString("startDate") ?: return@mapNotNull null
            val endDate = doc.getString("endDate") ?: return@mapNotNull null
            val scopeString = doc.getString("scope") ?: "individual"
            val scope = if (scopeString == "department") ChallengeScope.DEPARTMENT else ChallengeScope.INDIVIDUAL

            val progress = when (scope) {
                ChallengeScope.INDIVIDUAL -> getStepsInRange(uidFilter = myUid, startDate, endDate)
                ChallengeScope.DEPARTMENT -> getDepartmentStepsInRange(myDepartment, startDate, endDate)
            }

            Challenge(
                id = doc.id,
                title = title,
                description = description,
                targetSteps = targetSteps,
                reward = reward,
                startDate = startDate,
                endDate = endDate,
                scope = scope,
                currentProgress = progress
            )
        }
    }

    sealed class ChallengeStatus {
        object None : ChallengeStatus()
        data class Active(val challenge: Challenge) : ChallengeStatus()
        data class JustCompleted(val challenge: Challenge) : ChallengeStatus()
        data class JustMissed(val challenge: Challenge) : ChallengeStatus()
    }

    /**
     * Resolves to ONE current-status challenge for the Dashboard banner,
     * since only one challenge is expected to be running at a time:
     * - Active: today falls within [startDate, endDate]
     * - JustCompleted/JustMissed: today is exactly the day AFTER endDate,
     *   showing a result banner for that one day (our stand-in for "24 hours"
     *   since dates elsewhere in the app are day-granularity, not timestamps)
     * - None: nothing active or recently ended
     *
     * An Active challenge always takes priority over a just-ended one, so a
     * new challenge starting immediately replaces yesterday's result banner.
     */
    suspend fun getCurrentChallengeStatus(): ChallengeStatus {
        val all = getMyChallenges()
        val today = java.time.LocalDate.now()

        val active = all.firstOrNull { challenge ->
            try {
                val start = java.time.LocalDate.parse(challenge.startDate)
                val end = java.time.LocalDate.parse(challenge.endDate)
                !today.isBefore(start) && !today.isAfter(end)
            } catch (e: Exception) { false }
        }
        if (active != null) return ChallengeStatus.Active(active)

        val justEnded = all.firstOrNull { challenge ->
            try {
                val end = java.time.LocalDate.parse(challenge.endDate)
                today == end.plusDays(1)
            } catch (e: Exception) { false }
        }
        if (justEnded != null) {
            return if (justEnded.isComplete) ChallengeStatus.JustCompleted(justEnded)
            else ChallengeStatus.JustMissed(justEnded)
        }

        return ChallengeStatus.None
    }

    /** Sums one user's steps between two dates (inclusive), batching if the
     *  range exceeds Firestore's 30-value whereIn limit. */
    private suspend fun getStepsInRange(uidFilter: String, startDate: String, endDate: String): Long {
        val dates = dateRange(startDate, endDate)
        var total = 0L
        for (batch in dates.chunked(30)) {
            val snapshot = firestore.collection("daily_steps")
                .whereEqualTo("uid", uidFilter)
                .whereIn("date", batch)
                .get()
                .await()
            total += snapshot.documents.sumOf { it.getLong("steps") ?: 0L }
        }
        return total
    }

    /** Sums an ENTIRE department's combined steps between two dates. */
    private suspend fun getDepartmentStepsInRange(department: String, startDate: String, endDate: String): Long {
        val dates = dateRange(startDate, endDate)
        var total = 0L
        for (batch in dates.chunked(30)) {
            val snapshot = firestore.collection("daily_steps")
                .whereEqualTo("department", department)
                .whereIn("date", batch)
                .get()
                .await()
            total += snapshot.documents.sumOf { it.getLong("steps") ?: 0L }
        }
        return total
    }

    private fun dateRange(startDate: String, endDate: String): List<String> {
        val start = LocalDate.parse(startDate)
        val end = LocalDate.parse(endDate)
        if (end.isBefore(start)) return emptyList()
        return generateSequence(start) { it.plusDays(1) }
            .takeWhile { !it.isAfter(end) }
            .map { it.toString() }
            .toList()
    }
}