package pk.edu.nust.nusthealth.data.remote

import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

data class UserProfile(
    val displayName: String,
    val department: String,
    val heightCm: Int,
    val weightKg: Int,
    val dailyGoal: Int,
    val friendCode: String,
    val friendCount: Int = 0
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
        val goal = doc.getLong("dailyGoal")?.toInt() ?: 10000
        val friendCode = doc.getString("friendCode") ?: ""
        val friendCount = (doc.get("friends") as? List<*>)?.size ?: 0
        return UserProfile(name, department, height, weight, goal, friendCode, friendCount)
    }

    suspend fun setUserProfile(displayName: String, department: String, heightCm: Int, weightKg: Int) {
        val user = auth.currentUser ?: throw IllegalStateException("No signed-in user")
        val friendCode = generateFriendCode()

        val privateData = hashMapOf(
            "displayName" to displayName,
            "department" to department,
            "heightCm" to heightCm,
            "weightKg" to weightKg,
            "dailyGoal" to 10000,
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

    suspend fun updateDailyGoal(newGoal: Int) {
        val user = auth.currentUser ?: throw IllegalStateException("No signed-in user")
        firestore.collection("users")
            .document(user.uid)
            .update("dailyGoal", newGoal)
            .await()
    }

    /** 6-character code, e.g. "A3F9K2". Excludes look-alike characters (0/O, 1/I). */
    fun generateFriendCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return (1..6).map { chars[Random.nextInt(chars.length)] }.joinToString("")
    }
}