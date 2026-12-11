package pk.edu.nust.nusthealth.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import pk.edu.nust.nusthealth.model.Achievement
import pk.edu.nust.nusthealth.model.WeeklyPlacement
import pk.edu.nust.nusthealth.util.LeagueProgress
import pk.edu.nust.nusthealth.util.NumberFormatter
import pk.edu.nust.nusthealth.viewmodel.AchievementsViewModel
import androidx.compose.material.icons.filled.EmojiEvents
import pk.edu.nust.nusthealth.ui.components.EmptyState
import pk.edu.nust.nusthealth.ui.components.ErrorState
import pk.edu.nust.nusthealth.ui.components.LoadingState

private fun placementLabel(rank: Int): String = when (rank) {
    1 -> "🥇"
    2 -> "🥈"
    3 -> "🥉"
    else -> "#$rank"
}

private fun weeks(count: Int): String = "$count week${if (count == 1) "" else "s"}"

@Composable
fun AchievementsScreen(
    viewModel: AchievementsViewModel = viewModel()
) {
    if (viewModel.isLoading) {
        LoadingState(Modifier.fillMaxSize())
        return
    }

    if (viewModel.loadFailed) {
        ErrorState(
            message = "Couldn't load your achievements. Check your connection and try again.",
            onRetry = viewModel::load,
            modifier = Modifier.fillMaxSize()
        )
        return
    }

    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp)) {

        // Level card.
        item {
            Card(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        "Level ${viewModel.currentLevel()}",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "${NumberFormatter.formatWithCommas(viewModel.lifetimeSteps)} lifetime steps",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    LinearProgressIndicator(
                        progress = { viewModel.levelProgressFraction() },
                        modifier = Modifier.fillMaxWidth().height(8.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "${NumberFormatter.formatWithCommas(viewModel.stepsIntoLevel())} / " +
                                "${NumberFormatter.formatWithCommas(viewModel.stepsForNextLevel())} " +
                                "to Level ${viewModel.currentLevel() + 1}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Fun Facts.
        if (viewModel.funStatistics.isNotEmpty()) {
            item {
                Card(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Fun Facts", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        viewModel.funStatistics.forEach { stat ->
                            Text(
                                "🚶 ${stat.text}",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        // League record summary.
        item { LeagueRecordCard(viewModel.progress) }

        // Achievements.
        item {
            Text(
                "Achievements",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }
        items(viewModel.progress.achievements) { achievement ->
            AchievementRow(achievement)
        }

        // Trophy cabinet: every week finished in the top 10.
        item {
            Text(
                "Trophy Cabinet",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
            )
        }
        if (viewModel.placements.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Filled.EmojiEvents,
                    title = "Your trophy cabinet is empty",
                    message = "Finish a weekly league in the top 10 and your first trophy lands here.",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        } else {
            items(viewModel.placements) { placement ->
                PlacementRow(placement)
            }
        }
    }
}

@Composable
private fun LeagueRecordCard(progress: LeagueProgress) {
    Card(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("League Record", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                RecordStat("Top 10s", progress.top10Finishes)
                RecordStat("Podiums", progress.podiums)
                RecordStat("Wins", progress.wins)
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                "Podium streak: ${weeks(progress.currentPodiumStreak)} now · best ${weeks(progress.bestPodiumStreak)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun RecordStat(label: String, value: Int) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("$value", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun AchievementRow(achievement: Achievement) {
    val unlocked = achievement.isUnlocked

    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (unlocked) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!unlocked) {
                    Icon(
                        Icons.Filled.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        achievement.title,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(achievement.description, style = MaterialTheme.typography.bodySmall)
                }
                if (unlocked) {
                    Text("Unlocked", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
            }
            if (!unlocked) {
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { achievement.progressFraction },
                    modifier = Modifier.fillMaxWidth().height(6.dp)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "${achievement.current.coerceAtMost(achievement.target)} / ${achievement.target}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PlacementRow(placement: WeeklyPlacement) {
    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                placementLabel(placement.rank),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.width(48.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Week ${placement.weekNumber}, ${placement.year}",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "${NumberFormatter.formatWithCommas(placement.steps)} steps",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                "of ${placement.participants}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}