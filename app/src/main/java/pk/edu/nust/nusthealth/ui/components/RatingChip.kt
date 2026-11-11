package pk.edu.nust.nusthealth.ui.components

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
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pk.edu.nust.nusthealth.data.remote.RatingBadge
import pk.edu.nust.nusthealth.data.remote.RatingBadgeRepository

/**
 * uid -> rating for the given students. Cached ratings appear immediately;
 * the rest fill in as they download. A uid missing from the map, or mapped
 * to a null score, means "show nothing".
 */
@Composable
fun rememberRatings(uids: List<String>): Map<String, RatingBadge> {
    val context = LocalContext.current
    val repository = remember { RatingBadgeRepository.get(context) }
    var ratings by remember { mutableStateOf<Map<String, RatingBadge>>(emptyMap()) }

    LaunchedEffect(uids) {
        if (uids.isEmpty()) return@LaunchedEffect
        ratings = ratings + repository.loadCached(uids)
        ratings = ratings + repository.fetchMissing(uids)
    }

    return ratings
}

/** Small pill like "★ 8.4". Scores of 8.0 or more get the highlight color. */
@Composable
fun RatingChip(score: Double, modifier: Modifier = Modifier) {
    val container = if (score >= 8.0) MaterialTheme.colorScheme.tertiaryContainer
    else MaterialTheme.colorScheme.secondaryContainer
    val content = if (score >= 8.0) MaterialTheme.colorScheme.onTertiaryContainer
    else MaterialTheme.colorScheme.onSecondaryContainer

    Surface(color = container, shape = RoundedCornerShape(50), modifier = modifier) {
        Text(
            text = "★ ${String.format("%.1f", score)}",
            color = content,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}