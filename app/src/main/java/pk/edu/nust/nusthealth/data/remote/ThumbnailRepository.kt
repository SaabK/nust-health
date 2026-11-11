package pk.edu.nust.nusthealth.data.remote

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.Blob
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * Small (112px) profile photos for use in lists.
 *
 * Lookups go: memory, then a file in the app's cache folder, then Firestore.
 * An entry stays valid for 7 days. A student with no photo is cached too
 * (as an empty file), so they aren't re-checked on every screen.
 * Use ThumbnailRepository.get(context): there is one shared instance.
 */
class ThumbnailRepository private constructor(context: Context) {

    private val firestore = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val cacheDir = File(context.cacheDir, "thumbs").apply { mkdirs() }
    private val memory = ConcurrentHashMap<String, CachedThumb>()

    /** bytes == null means "this student has no photo". */
    private class CachedThumb(val bytes: ByteArray?, val savedAt: Long)

    private fun isFresh(entry: CachedThumb): Boolean =
        System.currentTimeMillis() - entry.savedAt < TTL_MS

    /** A still-valid cached entry from memory or disk, or null. */
    private fun freshEntry(uid: String): CachedThumb? {
        memory[uid]?.let { if (isFresh(it)) return it }

        val file = File(cacheDir, uid)
        if (!file.exists()) return null

        val entry = CachedThumb(file.readBytes().takeIf { it.isNotEmpty() }, file.lastModified())
        if (!isFresh(entry)) return null

        memory[uid] = entry
        return entry
    }

    private fun store(uid: String, bytes: ByteArray?) {
        memory[uid] = CachedThumb(bytes, System.currentTimeMillis())
        try {
            File(cacheDir, uid).writeBytes(bytes ?: ByteArray(0))
        } catch (e: Exception) {
            // The disk cache is only an optimization.
        }
    }

    /** Whatever is already cached for these students. No network. */
    suspend fun loadCached(uids: Collection<String>): Map<String, ByteArray?> =
        withContext(Dispatchers.IO) {
            val result = HashMap<String, ByteArray?>()
            for (uid in uids) {
                freshEntry(uid)?.let { result[uid] = it.bytes }
            }
            result
        }

    /** Downloads thumbnails that aren't cached yet. Returns only the ones it fetched. */
    suspend fun fetchMissing(uids: Collection<String>): Map<String, ByteArray?> =
        withContext(Dispatchers.IO) {
            val missing = uids.distinct().filter { freshEntry(it) == null }
            val fetched = HashMap<String, ByteArray?>()
            try {
                // whereIn accepts at most 30 values per query.
                for (chunk in missing.chunked(30)) {
                    val snapshot = firestore.collection("thumbs")
                        .whereIn(FieldPath.documentId(), chunk)
                        .get()
                        .await()
                    val found = snapshot.documents.associate { it.id to it.getBlob("photo")?.toBytes() }
                    for (uid in chunk) {
                        val bytes = found[uid]
                        store(uid, bytes)
                        fetched[uid] = bytes
                    }
                }
            } catch (e: Exception) {
                // Offline or rules not published: show what we have, retry next time.
            }
            fetched
        }

    /** Creates or refreshes the signed-in student's thumbnail from their full photo. */
    suspend fun saveMyThumbnail(photo: ByteArray) {
        val uid = auth.currentUser?.uid ?: return
        val thumb = withContext(Dispatchers.Default) { makeThumbnail(photo) } ?: return

        firestore.collection("thumbs").document(uid)
            .set(hashMapOf("photo" to Blob.fromBytes(thumb)))
            .await()
        store(uid, thumb)
    }

    suspend fun deleteMyThumbnail() {
        val uid = auth.currentUser?.uid ?: return
        firestore.collection("thumbs").document(uid).delete().await()
        store(uid, null)
    }

    private fun makeThumbnail(photo: ByteArray): ByteArray? {
        val decoded = BitmapFactory.decodeByteArray(photo, 0, photo.size) ?: return null
        val scaled = Bitmap.createScaledBitmap(decoded, THUMB_SIZE, THUMB_SIZE, true)
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 75, out)
        return out.toByteArray()
    }

    companion object {
        private const val TTL_MS = 7L * 24 * 60 * 60 * 1000
        private const val THUMB_SIZE = 112

        @Volatile
        private var instance: ThumbnailRepository? = null

        fun get(context: Context): ThumbnailRepository =
            instance ?: synchronized(this) {
                instance ?: ThumbnailRepository(context.applicationContext).also { instance = it }
            }
    }
}