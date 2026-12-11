package pk.edu.nust.nusthealth.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pk.edu.nust.nusthealth.model.HistoryEntry
import pk.edu.nust.nusthealth.util.NumberFormatter
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Line chart of steps per day: smooth curve, gradient fill, dashed grid lines,
 * dates along the bottom, and tap-to-inspect (tap anywhere on the chart to see
 * that day's exact count). Plain Canvas, no charting library.
 */
@Composable
fun StepsLineChart(
    entries: List<HistoryEntry>,
    modifier: Modifier = Modifier
) {
    val lineColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val dotCenterColor = MaterialTheme.colorScheme.surface
    val highlightColor = MaterialTheme.colorScheme.tertiary
    val maxSteps = (entries.maxOfOrNull { it.steps } ?: 1L).coerceAtLeast(1L)

    // Which day the student tapped. Cleared whenever the data changes.
    var selectedIndex by remember(entries) { mutableStateOf<Int?>(null) }
    val selected = selectedIndex?.let { entries.getOrNull(it) }

    val chartDescription = remember(entries) {
        if (entries.isEmpty()) "No step data"
        else "Steps chart for ${entries.size} days. Best day ${NumberFormatter.formatWithCommas(maxSteps)} steps. " +
                "Total ${NumberFormatter.formatWithCommas(entries.sumOf { it.steps })} steps."
    }

    Column(modifier = modifier.fillMaxWidth()) {
        // Header: the tapped day, or the best day if nothing is tapped.
        if (selected != null) {
            Text(
                text = "${shortDate(selected.date)}: ${NumberFormatter.formatWithCommas(selected.steps)} steps",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = highlightColor
            )
        } else {
            Text(
                text = "Best day: ${NumberFormatter.formatWithCommas(maxSteps)} steps · tap the chart for details",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
                .semantics { contentDescription = chartDescription }
                .pointerInput(entries) {
                    detectTapGestures { tap ->
                        if (entries.size < 2) return@detectTapGestures
                        val step = size.width.toFloat() / (entries.size - 1)
                        val index = (tap.x / step).roundToInt().coerceIn(0, entries.lastIndex)
                        // Tapping the same day again hides the details.
                        selectedIndex = if (selectedIndex == index) null else index
                    }
                }
        ) {
            if (entries.size < 2) return@Canvas

            // Dashed horizontal grid lines (4 evenly spaced rows).
            val gridLines = 4
            for (i in 0..gridLines) {
                val y = size.height * (i / gridLines.toFloat())
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                )
            }

            val widthStep = size.width / (entries.size - 1)
            val points = entries.mapIndexed { index, entry ->
                val x = index * widthStep
                val y = size.height - (entry.steps.toFloat() / maxSteps.toFloat()) * size.height
                Offset(x, y)
            }

            // Smooth curve through the points (quadratic Bezier via midpoints).
            val linePath = Path().apply {
                moveTo(points.first().x, points.first().y)
                for (i in 0 until points.size - 1) {
                    val current = points[i]
                    val next = points[i + 1]
                    val midX = (current.x + next.x) / 2
                    quadraticBezierTo(current.x, current.y, midX, (current.y + next.y) / 2)
                    quadraticBezierTo(midX, (current.y + next.y) / 2, next.x, next.y)
                }
            }

            // Filled area under the curve, fading to transparent.
            val fillPath = Path().apply {
                addPath(linePath)
                lineTo(points.last().x, size.height)
                lineTo(points.first().x, size.height)
                close()
            }
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(lineColor.copy(alpha = 0.35f), Color.Transparent)
                )
            )

            drawPath(
                path = linePath,
                color = lineColor,
                style = Stroke(width = 5f, cap = StrokeCap.Round)
            )

            // Vertical marker for the tapped day.
            selectedIndex?.let { index ->
                val x = points[index].x
                drawLine(
                    color = highlightColor,
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = 2f
                )
            }

            // Dot at each day. Fewer, bigger dots read better than 30 tiny ones.
            val dotRadius = if (entries.size > 14) 4f else 7f
            points.forEachIndexed { index, point ->
                val isSelected = index == selectedIndex
                drawCircle(
                    color = if (isSelected) highlightColor else lineColor,
                    radius = if (isSelected) dotRadius + 4f else dotRadius,
                    center = point
                )
                drawCircle(
                    color = dotCenterColor,
                    radius = if (isSelected) dotRadius else dotRadius * 0.45f,
                    center = point
                )
            }
        }

        // Dates along the bottom: first, middle and last day.
        if (entries.size >= 2) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                listOf(entries.first(), entries[entries.size / 2], entries.last()).forEach { entry ->
                    Text(
                        text = shortDate(entry.date),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/** "2026-12-12" -> "12 Dec". Falls back to the raw text if it can't parse. */
private fun shortDate(isoDate: String): String = try {
    LocalDate.parse(isoDate).format(DateTimeFormatter.ofPattern("d MMM", Locale.getDefault()))
} catch (e: Exception) {
    isoDate
}