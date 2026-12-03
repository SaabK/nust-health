package pk.edu.nust.nusthealth.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import pk.edu.nust.nusthealth.data.remote.TagRepository
import pk.edu.nust.nusthealth.data.remote.UserTag

/**
 * uid -> tag for the given students. Cached tags appear immediately; the rest
 * fill in as they download. A uid missing from the map, or mapped to null,
 * means "no tag".
 */
@Composable
fun rememberTags(uids: List<String>): Map<String, UserTag?> {
    val context = LocalContext.current
    val repository = remember { TagRepository.get(context) }
    var tags by remember { mutableStateOf<Map<String, UserTag?>>(emptyMap()) }

    LaunchedEffect(uids) {
        if (uids.isEmpty()) return@LaunchedEffect
        tags = tags + repository.loadCached(uids)
        tags = tags + repository.fetchMissing(uids)
    }

    return tags
}

/** Colored pill with the tag text. The text turns dark or light to stay readable on any color. */
@Composable
fun TagChip(tag: UserTag, modifier: Modifier = Modifier) {
    val background = parseTagColor(tag.colorHex)
    val content = if (background.luminance() > 0.5f) Color.Black else Color.White

    Surface(color = background, shape = RoundedCornerShape(50), modifier = modifier) {
        Text(
            text = tag.text.take(16),
            color = content,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}

/** A name with the student's tag right after it. The name shortens with "…" first if space runs out. */
@Composable
fun NameWithTag(
    text: String,
    tag: UserTag?,
    style: TextStyle,
    modifier: Modifier = Modifier
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = text,
            style = style,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
        if (tag != null) {
            Spacer(modifier = Modifier.width(6.dp))
            TagChip(tag)
        }
    }
}

/** Accepts "#RRGGBB" (the "#" is added if you forget it) and names like "red". Anything else becomes grey. */
private fun parseTagColor(hex: String): Color {
    val cleaned = hex.trim().let { if (it.firstOrNull()?.isLetter() == true && it.length in 3..6 && it.all { c -> c.isLetterOrDigit() } && it.all { c -> c in "0123456789abcdefABCDEF" }) "#$it" else it }
    return try {
        Color(android.graphics.Color.parseColor(cleaned))
    } catch (e: IllegalArgumentException) {
        Color(0xFF6B7280)
    }
}