package pk.edu.nust.nusthealth.data.remote

import android.content.Context
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.Blob
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

/** What any signed-in student may see about another student. */
class PublicProfile(
    val displayName: String,
    val department: String,
    val bio: String,
    val photo: ByteArray?,
    val friendCode: String,
    val rating: Double?,       // null = unrated
    val ratingTitle: String
)

class ProfileRepository(context: Context) {

    private val firestore = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val prefs = context.getSharedPreferences("profile_prefs", Context.MODE_PRIVATE)

    /** Reads any student's public profile. Null if they don't have one yet. */
    suspend fun getPublicProfile(uid: String): PublicProfile? {
        val doc = firestore.collection("profiles").document(uid).get().await()
        if (!doc.exists()) return null
        return PublicProfile(
            displayName = doc.getString("displayName") ?: "",
            department = doc.getString("department") ?: "",
            bio = doc.getString("bio") ?: "",
            photo = doc.getBlob("photo")?.toBytes(),
            friendCode = doc.getString("friendCode") ?: "",
            rating = doc.getDouble("rating"),
            ratingTitle = doc.getString("ratingTitle") ?: "Unrated"
        )
    }

    suspend fun getMyPublicProfile(): PublicProfile? {
        val uid = auth.currentUser?.uid ?: return null
        return getPublicProfile(uid)
    }

    /**
     * Saves the bio, and optionally a new photo or photo removal.
     * Uses update(), which fails if the profile document doesn't exist yet,
     * rather than creating a half-empty document that would stop the
     * migration from ever filling in the student's name.
     */
    suspend fun saveBioAndPhoto(bio: String, newPhoto: ByteArray?, removePhoto: Boolean) {
        val uid = auth.currentUser?.uid ?: throw IllegalStateException("Not signed in")

        val updates = hashMapOf<String, Any>("bio" to bio)
        if (removePhoto) {
            updates["photo"] = FieldValue.delete()
        } else if (newPhoto != null) {
            updates["photo"] = Blob.fromBytes(newPhoto)
        }

        firestore.collection("profiles").document(uid).update(updates).await()
    }

    /** Saves the calculated rating. A null score means "unrated": the field is removed. */
    suspend fun saveRating(score: Double?, title: String) {
        val uid = auth.currentUser?.uid ?: throw IllegalStateException("Not signed in")

        val updates = hashMapOf<String, Any>(
            "rating" to (score ?: FieldValue.delete()),
            "ratingTitle" to title
        )
        firestore.collection("profiles").document(uid).update(updates).await()
    }

    /**
     * Migration for accounts created before the public profile existed.
     * Safe to call on every launch; remembers success locally.
     */
    suspend fun ensurePublicProfile() {
        val uid = auth.currentUser?.uid ?: return
        val flagKey = "public_profile_ok_$uid"
        if (prefs.getBoolean(flagKey, false)) return

        try {
            val publicRef = firestore.collection("profiles").document(uid)
            if (publicRef.get().await().exists()) {
                prefs.edit().putBoolean(flagKey, true).apply()
                return
            }

            val privateRef = firestore.collection("users").document(uid)
            val privateDoc = privateRef.get().await()
            val displayName = privateDoc.getString("displayName") ?: return // not onboarded yet
            val department = privateDoc.getString("department") ?: ""

            var friendCode = privateDoc.getString("friendCode") ?: ""
            if (friendCode.isBlank()) {
                friendCode = UserRepository().generateFriendCode()
                privateRef.update("friendCode", friendCode).await()
            }

            publicRef.set(
                hashMapOf(
                    "displayName" to displayName,
                    "department" to department,
                    "friendCode" to friendCode
                )
            ).await()

            prefs.edit().putBoolean(flagKey, true).apply()
        } catch (e: Exception) {
            // Offline or rules not published yet. We'll retry on the next launch.
        }
    }
}