package pk.edu.nust.nusthealth.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import pk.edu.nust.nusthealth.model.HistoryEntry
import pk.edu.nust.nusthealth.util.DateFormatter
import pk.edu.nust.nusthealth.util.NumberFormatter

private const val COLUMNS = 15 // 60 days / 15 columns = exactly 4 rows, no partial row
private val CELL_SPACING = 3.dp

/**
 * 60-day activity grid. Built from plain Rows instead of a LazyVerticalGrid:
 * a lazy grid inside a scrolling screen is expensive to rebuild every time it
 * scrolls into view, and 60 cells are cheap to draw directly.
 */
@Composable
fun CompactHeatmap(
    entries: List<HistoryEntry>,
    dailyGoal: Int,
    modifier: Modifier = Modifier
) {
    var selectedEntry by remember { mutableStateOf<HistoryEntry?>(null) }
    val emptyColor = MaterialTheme.colorScheme.surfaceVariant
    val fullColor = MaterialTheme.colorScheme.primary

    fun colorFor(steps: Long): Color {
        if (steps == 0L) return emptyColor
        val intensity = if (dailyGoal > 0) (steps.toFloat() / dailyGoal).coerceIn(0f, 1f) else 0f
        return fullColor.copy(alpha = 0.22f + intensity * 0.78f)
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            "Last 60 Days",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(10.dp))

        Column(verticalArrangement = Arrangement.spacedBy(CELL_SPACING)) {
            entries.chunked(COLUMNS).forEach { rowEntries ->
                Row(horizontalArrangement = Arrangement.spacedBy(CELL_SPACING)) {
                    rowEntries.forEach { entry ->
                        // weight + aspectRatio: square cells that always fit the card width.
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(3.dp))
                                .background(colorFor(entry.steps))
                                .clickable(onClickLabel = "Show details") { selectedEntry = entry }
                                .semantics {
                                    contentDescription = "${DateFormatter.formatWithOrdinal(entry.date)}: " +
                                            "${NumberFormatter.formatWithCommas(entry.steps)} steps"
                                }
                        )
                    }
                    // Keeps a short last row the same cell size as the others.
                    repeat(COLUMNS - rowEntries.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Less", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.width(4.dp))
            listOf(0f, 0.25f, 0.5f, 0.75f, 1f).forEach { level ->
                Box(
                    modifier = Modifier
                        .padding(horizontal = 1.5.dp)
                        .size(10.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(
                            if (level == 0f) emptyColor
                            else fullColor.copy(alpha = 0.22f + level * 0.78f)
                        )
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Text("More", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }

    selectedEntry?.let { entry ->
        Dialog(onDismissRequest = { selectedEntry = null }) {
            Surface(shape = MaterialTheme.shapes.large) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        DateFormatter.formatWithOrdinal(entry.date),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("${NumberFormatter.formatWithCommas(entry.steps)} steps")
                    Text(String.format("%.2f km", entry.distanceKm))
                    Text(String.format("%.0f kcal", entry.calories))
                }
            }
        }
    }
}