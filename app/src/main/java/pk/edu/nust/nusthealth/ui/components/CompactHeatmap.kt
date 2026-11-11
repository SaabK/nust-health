package pk.edu.nust.nusthealth.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import pk.edu.nust.nusthealth.model.HistoryEntry
import pk.edu.nust.nusthealth.util.DateFormatter
import pk.edu.nust.nusthealth.util.NumberFormatter

private const val COLUMNS = 15 // 60 days / 15 columns = exactly 4 rows, no partial row
private val CELL_SIZE = 18.dp
private val CELL_SPACING = 3.dp

@Composable
fun CompactHeatmap(
    entries: List<HistoryEntry>,
    dailyGoal: Int,
    modifier: Modifier = Modifier
) {
    var selectedEntry by remember { mutableStateOf<HistoryEntry?>(null) }

    // Exact height for 4 rows -- no guessing, no cutoff, regardless of
    // screen width (columns are Fixed, so row count is always 60/15=4).
    val rows = 4
    val gridHeight = (CELL_SIZE * rows) + (CELL_SPACING * (rows - 1))

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            "Last 60 Days",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(10.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(COLUMNS),
            verticalArrangement = Arrangement.spacedBy(CELL_SPACING),
            horizontalArrangement = Arrangement.spacedBy(CELL_SPACING),
            modifier = Modifier
                .fillMaxWidth()
                .height(gridHeight),
            userScrollEnabled = false
        ) {
            items(entries) { entry ->
                val intensity = if (dailyGoal > 0)
                    (entry.steps.toFloat() / dailyGoal.toFloat()).coerceIn(0f, 1f)
                else 0f

                val cellColor = if (entry.steps == 0L) {
                    MaterialTheme.colorScheme.surfaceVariant
                } else {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.22f + intensity * 0.78f)
                }

                Box(
                    modifier = Modifier
                        .size(CELL_SIZE)
                        .clip(RoundedCornerShape(3.dp))
                        .background(cellColor)
                        .clickable { selectedEntry = entry }
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Less", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.width(4.dp))
            listOf(0f, 0.25f, 0.5f, 0.75f, 1f).forEach { alpha ->
                Box(
                    modifier = Modifier
                        .padding(horizontal = 1.5.dp)
                        .size(10.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(
                            if (alpha == 0f) MaterialTheme.colorScheme.surfaceVariant
                            else MaterialTheme.colorScheme.primary.copy(alpha = 0.22f + alpha * 0.78f)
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