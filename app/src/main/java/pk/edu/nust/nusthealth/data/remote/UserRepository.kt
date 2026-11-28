package pk.edu.nust.nusthealth.data.remote

import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import pk.edu.nust.nusthealth.util.GoalHistory
import java.time.LocalDate
import kotlin.random.Random

/** Daily goal limits. The same numbers are enforced by the Firestore rules. */
const val MIN_DAILY_GOAL = 10_000
const val MAX_DAILY_GOAL = 50_000

data class UserProfile(
    val displayName: String,
    val department: String,
    val heightCm: Int,
    val weightKg: Int,
    val dailyGoal: Int,
    val friendCode: String,
    val friendCount: Int = 0,
    val goalHistory: Map<String, Int> = emptyMap()
)

/** The student's PRIVATE data: readable only by the student. */
class UserRepository {

    private val firestore = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    suspend fun getUserProfile(): UserProfile? {
        val uid = auth.currentUser?.uid ?: return null
        val doc = firestore.collection("users").document(uid).get().await()
        val name = doc.getString("displayName") ?: return null
        val department = doc.getString("department") ?: ""
        val height = doc.getLong("heightCm")?.toInt() ?: 170
        val weight = doc.getLong("weightKg")?.toInt() ?: 65
        // Clamped on read: an old or tampered value below the minimum is treated as the minimum.
        val goal = (doc.getLong("dailyGoal")?.toInt() ?: MIN_DAILY_GOAL)
            .coerceIn(MIN_DAILY_GOAL, MAX_DAILY_GOAL)
        val friendCode = doc.getString("friendCode") ?: ""
        val friendCount = (doc.get("friends") as? List<*>)?.size ?: 0
        val goalHistory = (doc.get("goalHistory") as? Map<*, *>)
            ?.mapNotNull { (key, value) ->
                val date = key as? String ?: return@mapNotNull null
                val goalValue = (value as? Number)?.toInt() ?: return@mapNotNull null
                date to goalValue
            }
            ?.toMap() ?: emptyMap()
        return UserProfile(name, department, height, weight, goal, friendCode, friendCount, goalHistory)
    }

    suspend fun setUserProfile(displayName: String, department: String, heightCm: Int, weightKg: Int) {
        val user = auth.currentUser ?: throw IllegalStateException("No signed-in user")
        val friendCode = generateFriendCode()

        val privateData = hashMapOf(
            "displayName" to displayName,
            "department" to department,
            "heightCm" to heightCm,
            "weightKg" to weightKg,
            "dailyGoal" to MIN_DAILY_GOAL,
            "friendCode" to friendCode,
            "friends" to listOf<String>(),
            "email" to (user.email ?: ""),
            "createdAt" to Timestamp.now()
        )

        // Only what other students may see goes in the public document.
        val publicData = hashMapOf(
            "displayName" to displayName,
            "department" to department,
            "friendCode" to friendCode
        )

        // One batch, so both documents are created together or not at all.
        val batch = firestore.batch()
        batch.set(firestore.collection("users").document(user.uid), privateData)
        batch.set(firestore.collection("profiles").document(user.uid), publicData)
        batch.commit().await()
    }

    /**
     * Saves a new daily goal AND records when it took effect, so earlier days
     * keep being judged by the goal the student had then. The first time a
     * goal is changed, the old goal is also saved as the baseline.
     */
    suspend fun updateDailyGoal(newGoal: Int) {
        val user = auth.currentUser ?: throw IllegalStateException("No signed-in user")
        val ref = firestore.collection("users").document(user.uid)
        val clamped = newGoal.coerceIn(MIN_DAILY_GOAL, MAX_DAILY_GOAL)

        val doc = ref.get().await()
        val oldGoal = (doc.getLong("dailyGoal")?.toInt() ?: MIN_DAILY_GOAL)
            .coerceIn(MIN_DAILY_GOAL, MAX_DAILY_GOAL)
        val hasHistory = (doc.get("goalHistory") as? Map<*, *>)?.isNotEmpty() == true

        // Field/value pairs after the first one. FieldPath.of() keeps the
        // dashes in date keys from being misread as part of a path.
        val more = mutableListOf<Any>(
            FieldPath.of("goalHistory", LocalDate.now().toString()), clamped
        )
        if (!hasHistory) {
            more.add(FieldPath.of("goalHistory", GoalHistory.BASELINE_KEY))
            more.add(oldGoal)
        }

        ref.update(FieldPath.of("dailyGoal"), clamped, *more.toTypedArray()).await()
    }

    /** 6-character code, e.g. "A3F9K2". Excludes look-alike characters (0/O, 1/I). */
    fun generateFriendCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return (1..6).map { chars[Random.nextInt(chars.length)] }.joinToString("")
    }
}