package pk.edu.nust.nusthealth.data.remote

import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

data class UserProfile(
    val displayName: String,
    val department: String,
    val heightCm: Int,
    val weightKg: Int,
    val dailyGoal: Int
)

class UserRepository {

    private val firestore = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    suspend fun getUserProfile(): UserProfile? {
        val uid = auth.currentUser?.uid ?: return null
        val doc = firestore.collection("users").document(uid).get().await()
        val name = doc.getString("displayName") ?: return null
        val department = doc.getString("department") ?: ""
        val height = doc.getLong("heightCm")?.toInt() ?: 170
        val weight = doc.getLong("weightKg")?.toInt() ?: 65 // sensible default if missing
        val goal = doc.getLong("dailyGoal")?.toInt() ?: 10000
        return UserProfile(name, department, height, weight, goal)
    }

    suspend fun setUserProfile(displayName: String, department: String, heightCm: Int, weightKg: Int) {
        val user = auth.currentUser ?: throw IllegalStateException("No signed-in user")

        val data = hashMapOf(
            "displayName" to displayName,
            "department" to department,
            "heightCm" to heightCm,
            "weightKg" to weightKg,
            "dailyGoal" to 10000,
            "email" to (user.email ?: ""),
            "createdAt" to Timestamp.now()
        )

        firestore.collection("users")
            .document(user.uid)
            .set(data)
            .await()
    }

    suspend fun updateDailyGoal(newGoal: Int) {
        val user = auth.currentUser ?: throw IllegalStateException("No signed-in user")
        firestore.collection("users")
            .document(user.uid)
            .update("dailyGoal", newGoal)
            .await()
    }
}