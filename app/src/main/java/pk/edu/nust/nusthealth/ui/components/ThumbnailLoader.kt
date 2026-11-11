package pk.edu.nust.nusthealth.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import pk.edu.nust.nusthealth.data.remote.ThumbnailRepository

/**
 * Returns a uid -> thumbnail map for the given students. Cached photos
 * appear immediately; the rest fill in as they download. A uid missing from
 * the map, or mapped to null, simply means "show the initial letter".
 */
@Composable
fun rememberThumbnails(uids: List<String>): Map<String, ByteArray?> {
    val context = LocalContext.current
    val repository = remember { ThumbnailRepository.get(context) }
    var thumbnails by remember { mutableStateOf<Map<String, ByteArray?>>(emptyMap()) }

    LaunchedEffect(uids) {
        if (uids.isEmpty()) return@LaunchedEffect
        thumbnails = thumbnails + repository.loadCached(uids)
        thumbnails = thumbnails + repository.fetchMissing(uids)
    }

    return thumbnails
}