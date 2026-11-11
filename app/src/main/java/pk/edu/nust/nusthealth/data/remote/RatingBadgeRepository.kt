package pk.edu.nust.nusthealth.data.remote

import android.content.Context
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

/** A student's rating as shown in lists. score == null means unrated. */
data class RatingBadge(val score: Double?, val title: String)

/**
 * Ratings for use in lists, from the tiny "ratings" collection.
 *
 * Lookups go: memory, then SharedPreferences, then Firestore. An entry stays
 * valid for 12 hours. Students with no rating are cached too, so they
 * aren't re-checked on every screen. Use RatingBadgeRepository.get(context):
 * there is one shared instance.
 */
class RatingBadgeRepository private constructor(context: Context) {

    private val firestore = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val prefs = context.getSharedPreferences("rating_badges", Context.MODE_PRIVATE)
    private val memory = ConcurrentHashMap<String, Cached>()

    private class Cached(val badge: RatingBadge, val savedAt: Long)

    private fun isFresh(entry: Cached): Boolean =
        System.currentTimeMillis() - entry.savedAt < TTL_MS

    /** A still-valid cached entry from memory or disk, or null. */
    private fun freshEntry(uid: String): Cached? {
        memory[uid]?.let { if (isFresh(it)) return it }

        // Stored as "score|title|savedAt", with "-" as the score for unrated.
        val raw = prefs.getString("r_$uid", null) ?: return null
        val parts = raw.split("|")
        if (parts.size != 3) return null
        val savedAt = parts[2].toLongOrNull() ?: return null

        val entry = Cached(RatingBadge(parts[0].toDoubleOrNull(), parts[1]), savedAt)
        if (!isFresh(entry)) return null

        memory[uid] = entry
        return entry
    }

    private fun storeAll(badges: Map<String, RatingBadge>) {
        if (badges.isEmpty()) return
        val now = System.currentTimeMillis()
        val editor = prefs.edit()
        for ((uid, badge) in badges) {
            memory[uid] = Cached(badge, now)
            editor.putString("r_$uid", "${badge.score ?: "-"}|${badge.title}|$now")
        }
        editor.apply()
    }

    /** Whatever is already cached for these students. No network. */
    suspend fun loadCached(uids: Collection<String>): Map<String, RatingBadge> =
        withContext(Dispatchers.IO) {
            val result = HashMap<String, RatingBadge>()
            for (uid in uids) {
                freshEntry(uid)?.let { result[uid] = it.badge }
            }
            result
        }

    /** Downloads ratings that aren't cached yet. Returns only the ones it fetched. */
    suspend fun fetchMissing(uids: Collection<String>): Map<String, RatingBadge> =
        withContext(Dispatchers.IO) {
            val missing = uids.distinct().filter { freshEntry(it) == null }
            val fetched = HashMap<String, RatingBadge>()
            try {
                // whereIn accepts at most 30 values per query.
                for (chunk in missing.chunked(30)) {
                    val snapshot = firestore.collection("ratings")
                        .whereIn(FieldPath.documentId(), chunk)
                        .get()
                        .await()
                    val found = snapshot.documents.associate { doc ->
                        doc.id to RatingBadge(doc.getDouble("rating"), doc.getString("title") ?: UNRATED)
                    }
                    for (uid in chunk) {
                        fetched[uid] = found[uid] ?: RatingBadge(null, UNRATED)
                    }
                }
            } catch (e: Exception) {
                // Offline or rules not published: keep what we got, retry next time.
            }
            storeAll(fetched)
            fetched
        }

    /** Saves the signed-in student's rating for lists. A null score removes it. */
    suspend fun saveMine(score: Double?, title: String) {
        val uid = auth.currentUser?.uid ?: return
        val doc = firestore.collection("ratings").document(uid)

        if (score == null) {
            doc.delete().await()
        } else {
            doc.set(hashMapOf("rating" to score, "title" to title)).await()
        }
        storeAll(mapOf(uid to RatingBadge(score, title)))
    }

    companion object {
        private const val TTL_MS = 12L * 60 * 60 * 1000
        private const val UNRATED = "Unrated"

        @Volatile
        private var instance: RatingBadgeRepository? = null

        fun get(context: Context): RatingBadgeRepository =
            instance ?: synchronized(this) {
                instance ?: RatingBadgeRepository(context.applicationContext).also { instance = it }
            }
    }
}