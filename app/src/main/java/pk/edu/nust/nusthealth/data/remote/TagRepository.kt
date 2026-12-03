package pk.edu.nust.nusthealth.data.remote

import android.content.Context
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

/** A small label an admin gives a student, e.g. "Creator". Stored at tags/{uid}. */
data class UserTag(val text: String, val colorHex: String)

/**
 * Tags for use in lists, from the "tags" collection.
 *
 * Lookups go: memory, then SharedPreferences, then Firestore. An entry stays
 * valid for 30 minutes. Students with no tag are cached too, so they aren't
 * re-checked on every screen. Use TagRepository.get(context): one shared instance.
 */
class TagRepository private constructor(context: Context) {

    private val firestore = FirebaseFirestore.getInstance()
    private val prefs = context.getSharedPreferences("user_tags", Context.MODE_PRIVATE)
    private val memory = ConcurrentHashMap<String, Cached>()

    /** tag == null means "this student has no tag". */
    private class Cached(val tag: UserTag?, val savedAt: Long)

    private fun isFresh(savedAt: Long): Boolean =
        System.currentTimeMillis() - savedAt < TTL_MS

    /** A still-valid cached entry from memory or disk, or null. */
    private fun freshEntry(uid: String): Cached? {
        memory[uid]?.let { if (isFresh(it.savedAt)) return it }

        val savedAt = prefs.getLong("s_$uid", 0L)
        if (savedAt == 0L || !isFresh(savedAt)) return null

        val text = prefs.getString("t_$uid", null)
        val color = prefs.getString("c_$uid", null)
        val entry = Cached(
            tag = if (text != null && color != null) UserTag(text, color) else null,
            savedAt = savedAt
        )
        memory[uid] = entry
        return entry
    }

    private fun storeAll(found: Map<String, UserTag?>) {
        if (found.isEmpty()) return
        val now = System.currentTimeMillis()
        val editor = prefs.edit()
        for ((uid, tag) in found) {
            memory[uid] = Cached(tag, now)
            editor.putLong("s_$uid", now)
            if (tag != null) {
                editor.putString("t_$uid", tag.text).putString("c_$uid", tag.colorHex)
            } else {
                editor.remove("t_$uid").remove("c_$uid")
            }
        }
        editor.apply()
    }

    /** Whatever is already cached for these students. No network. */
    suspend fun loadCached(uids: Collection<String>): Map<String, UserTag?> =
        withContext(Dispatchers.IO) {
            val result = HashMap<String, UserTag?>()
            for (uid in uids) {
                freshEntry(uid)?.let { result[uid] = it.tag }
            }
            result
        }

    /** Downloads tags that aren't cached yet. Returns only the ones it fetched. */
    suspend fun fetchMissing(uids: Collection<String>): Map<String, UserTag?> =
        withContext(Dispatchers.IO) {
            val missing = uids.distinct().filter { freshEntry(it) == null }
            val fetched = HashMap<String, UserTag?>()
            try {
                // whereIn accepts at most 30 values per query.
                for (chunk in missing.chunked(30)) {
                    val snapshot = firestore.collection("tags")
                        .whereIn(FieldPath.documentId(), chunk)
                        .get()
                        .await()

                    val found = snapshot.documents.mapNotNull { doc ->
                        val text = doc.getString("text")?.trim().orEmpty()
                        if (text.isBlank()) null
                        else doc.id to UserTag(text, doc.getString("color") ?: DEFAULT_COLOR)
                    }.toMap()

                    for (uid in chunk) fetched[uid] = found[uid]
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Offline or rules not published: keep what we got, retry next time.
            }
            storeAll(fetched)
            fetched
        }

    companion object {
        // To see a new tag immediately while testing, temporarily set this to 10_000L.
        private const val TTL_MS = 30L * 60 * 1000
        private const val DEFAULT_COLOR = "#6B7280"

        @Volatile
        private var instance: TagRepository? = null

        fun get(context: Context): TagRepository =
            instance ?: synchronized(this) {
                instance ?: TagRepository(context.applicationContext).also { instance = it }
            }
    }
}