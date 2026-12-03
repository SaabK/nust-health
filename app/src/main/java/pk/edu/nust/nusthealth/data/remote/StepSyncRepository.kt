package pk.edu.nust.nusthealth.data.remote

import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import pk.edu.nust.nusthealth.data.health.HealthConnectRepository
import java.time.LocalDate

/**
 * Uploads the last few days of steps in ONE batch and waits for the server
 * to confirm. Used by the background worker, which must not finish until the
 * data has really left the phone: the foreground app can queue writes and
 * carry on, but a background job's process may be stopped as soon as the
 * job returns, leaving queued writes stuck until the next app open.
 *
 * Throws if the server doesn't confirm within 30 seconds (the worker then retries).
 */
class StepSyncRepository {

    private val firestore = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val userRepository = UserRepository()

    suspend fun syncRecentDaysAndWait(healthConnect: HealthConnectRepository, days: Int = 7) {
        val user = auth.currentUser ?: return
        // Without the profile we'd stamp "Unknown" over the student's real name.
        val profile = userRepository.getUserProfile() ?: return
        val today = LocalDate.now()

        val batch = firestore.batch()
        for (i in 0 until days) {
            val date = today.minusDays(i.toLong())
            val steps = healthConnect.readStepsForDate(date)

            batch.set(
                firestore.collection("daily_steps").document("${user.uid}_$date"),
                hashMapOf(
                    "uid" to user.uid,
                    "displayName" to profile.displayName,
                    "department" to profile.department,
                    "date" to date.toString(),
                    "steps" to steps,
                    "updatedAt" to Timestamp.now()
                )
            )
        }

        withTimeout(30_000L) { batch.commit().await() }
    }
}