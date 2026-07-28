package pk.edu.nust.nusthealth.data.remote

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import pk.edu.nust.nusthealth.model.FriendProfile
import pk.edu.nust.nusthealth.util.LevelCalculator
import java.time.LocalDate

class FriendsRepository {

    private val firestore = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val stepsRepository = StepsRepository()

    suspend fun addFriendByCode(code: String) {
        val myUid = auth.currentUser?.uid ?: throw IllegalStateException("Not signed in")

        val matches = firestore.collection("users")
            .whereEqualTo("friendCode", code.uppercase().trim())
            .get()
            .await()

        if (matches.isEmpty) {
            throw IllegalArgumentException("No student found with that code")
        }

        val friendDoc = matches.documents.first()
        val friendUid = friendDoc.id

        if (friendUid == myUid) {
            throw IllegalArgumentException("You can't add yourself")
        }

        firestore.collection("users").document(myUid)
            .update("friends", FieldValue.arrayUnion(friendUid))
            .await()

        firestore.collection("users").document(friendUid)
            .update("friends", FieldValue.arrayUnion(myUid))
            .await()
    }

    /**
     * Fetches full profile + live stats for every friend on the current
     * user's friends list. Reuses the existing leaderboard queries (today,
     * weekly) rather than writing new per-friend queries -- we already
     * fetch everyone's data for those, so we just filter to friend uids.
     */
    suspend fun getMyFriendsWithStats(): List<FriendProfile> {
        val myUid = auth.currentUser?.uid ?: return emptyList()
        val myDoc = firestore.collection("users").document(myUid).get().await()

        @Suppress("UNCHECKED_CAST")
        val friendUids = (myDoc.get("friends") as? List<String>) ?: emptyList()

        if (friendUids.isEmpty()) return emptyList()

        val todayLeaderboard = stepsRepository.getTodayLeaderboard().associateBy { it.uid }
        val weeklyLeaderboard = stepsRepository.getWeeklyLeaderboard().associateBy { it.uid }

        return friendUids.mapNotNull { friendUid ->
            val friendDoc = firestore.collection("users").document(friendUid).get().await()
            val name = friendDoc.getString("displayName") ?: return@mapNotNull null
            val department = friendDoc.getString("department") ?: ""

            // Lifetime steps for level -- one query per friend. Fine at
            // small friend-list scale; would need a maintained running
            // total if friend lists grow very large.
            val lifetimeSnapshot = firestore.collection("daily_steps")
                .whereEqualTo("uid", friendUid)
                .get()
                .await()
            val lifetimeSteps = lifetimeSnapshot.documents.sumOf { it.getLong("steps") ?: 0L }

            FriendProfile(
                uid = friendUid,
                displayName = name,
                department = department,
                todaySteps = todayLeaderboard[friendUid]?.steps ?: 0L,
                weeklySteps = weeklyLeaderboard[friendUid]?.steps ?: 0L,
                level = LevelCalculator.currentLevel(lifetimeSteps)
            )
        }
    }
}