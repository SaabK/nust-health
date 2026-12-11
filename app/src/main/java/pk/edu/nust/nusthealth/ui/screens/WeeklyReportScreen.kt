package pk.edu.nust.nusthealth.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import pk.edu.nust.nusthealth.model.WeeklyPlacement
import pk.edu.nust.nusthealth.ui.components.StepsLineChart
import pk.edu.nust.nusthealth.util.DateFormatter
import pk.edu.nust.nusthealth.util.NumberFormatter
import pk.edu.nust.nusthealth.viewmodel.WeeklyReportViewModel
import pk.edu.nust.nusthealth.ui.components.ErrorState
import pk.edu.nust.nusthealth.ui.components.LoadingState

private fun medal(rank: Int): String = when (rank) {
    1 -> "🥇"
    2 -> "🥈"
    3 -> "🥉"
    else -> "#$rank"
}

@Composable
fun WeeklyReportScreen(
    viewModel: WeeklyReportViewModel = viewModel()
) {
    if (viewModel.isLoading) {
        LoadingState(Modifier.fillMaxSize(), message = "Putting your week together…")
        return
    }

    if (viewModel.loadFailed) {
        ErrorState(
            message = "Couldn't load your weekly report. Check your connection and try again.",
            onRetry = viewModel::load,
            modifier = Modifier.fillMaxSize()
        )
        return
    }

    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        item {
            Text(
                "This Week",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 16.dp)
            )
        }

        item {
            Card(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
                Box(modifier = Modifier.padding(16.dp)) {
                    StepsLineChart(entries = viewModel.entries)
                }
            }
        }

        item { ReportStatsGrid(viewModel) }

        if (viewModel.bestDay != null || viewModel.worstDay != null) {
            item {
                Spacer(modifier = Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    viewModel.bestDay?.let { day ->
                        Card(modifier = Modifier.weight(1f)) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("Best Day", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(DateFormatter.formatWithOrdinal(day.date), style = MaterialTheme.typography.bodySmall)
                                Text("${NumberFormatter.formatWithCommas(day.steps)} steps", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    viewModel.worstDay?.let { day ->
                        Card(modifier = Modifier.weight(1f)) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("Lowest Day", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(DateFormatter.formatWithOrdinal(day.date), style = MaterialTheme.typography.bodySmall)
                                Text("${NumberFormatter.formatWithCommas(day.steps)} steps", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        if (viewModel.levelGained > 0) {
            item {
                Spacer(modifier = Modifier.height(16.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Text(
                        "⬆️ You gained ${viewModel.levelGained} level${if (viewModel.levelGained > 1) "s" else ""} this week!",
                        modifier = Modifier.padding(16.dp),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Last locked-in league result, only if the student finished in the top 10.
        viewModel.lastLeaguePlacement?.let { placement ->
            item {
                Spacer(modifier = Modifier.height(16.dp))
                LeagueResultCard(placement)
            }
        }

        if (viewModel.newAchievements.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    "Newly Unlocked",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }
            items(viewModel.newAchievements) { achievement ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(achievement.title, fontWeight = FontWeight.Bold)
                        Text(achievement.description, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun LeagueResultCard(placement: WeeklyPlacement) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                medal(placement.rank),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.width(56.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text("Last League Result", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    "Week ${placement.weekNumber}, ${placement.year}",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "${NumberFormatter.formatWithCommas(placement.steps)} steps · of ${placement.participants}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ReportStatsGrid(viewModel: WeeklyReportViewModel) {
    val stats = listOf(
        "Total Steps" to NumberFormatter.formatWithCommas(viewModel.totalSteps),
        "Avg Steps/Day" to NumberFormatter.formatWithCommas(viewModel.averageSteps),
        "Distance" to String.format("%.2f km", viewModel.totalDistanceKm),
        "Calories" to String.format("%.0f kcal", viewModel.totalCalories),
        "Current Streak" to "${viewModel.currentStreak} days",
        "Longest Streak" to "${viewModel.longestStreak} days"
    )

    Column {
        stats.chunked(2).forEach { rowStats ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowStats.forEach { (label, value) ->
                    Card(modifier = Modifier.weight(1f)) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}