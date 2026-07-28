package pk.edu.nust.nusthealth.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import pk.edu.nust.nusthealth.model.HistoryEntry

/**
 * A polished-looking line chart of steps-per-day: smooth curve, gradient
 * fill underneath, subtle horizontal grid lines, and a max-value label.
 * Still plain Canvas -- no charting library dependency needed for
 * something this simple.
 */
@Composable
fun StepsLineChart(
    entries: List<HistoryEntry>,
    modifier: Modifier = Modifier
) {
    val lineColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val maxSteps = (entries.maxOfOrNull { it.steps } ?: 1L).coerceAtLeast(1L)

    androidx.compose.foundation.layout.Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = "$maxSteps steps",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
                .padding(top = 8.dp)
        ) {
            if (entries.size < 2) return@Canvas

            // Subtle horizontal grid lines (4 evenly spaced rows).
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

            // Build a smooth curve through the points using quadratic
            // Bezier segments between each pair's midpoint, rather than
            // sharp straight-line connections -- reads as much more polished.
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

            // Filled area under the curve, fading to transparent --
            // gives the chart visual weight instead of a bare thin line.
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

            // The curve line itself, on top of the fill.
            drawPath(
                path = linePath,
                color = lineColor,
                style = Stroke(width = 5f, cap = StrokeCap.Round)
            )

            // Dot at each real data point.
            points.forEach { point ->
                drawCircle(color = lineColor, radius = 7f, center = point)
                drawCircle(
                    color = Color.White,
                    radius = 3f,
                    center = point
                )
            }
        }
    }
}