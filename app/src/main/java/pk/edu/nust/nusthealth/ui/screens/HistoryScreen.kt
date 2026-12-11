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
import pk.edu.nust.nusthealth.util.DateFormatter
import pk.edu.nust.nusthealth.viewmodel.HistoryRange
import pk.edu.nust.nusthealth.viewmodel.HistoryViewModel
import pk.edu.nust.nusthealth.ui.components.StepsLineChart
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import pk.edu.nust.nusthealth.ui.components.EmptyState
import pk.edu.nust.nusthealth.ui.components.ErrorState
import pk.edu.nust.nusthealth.ui.components.LoadingState

@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel = viewModel()
) {
    Column(modifier = Modifier.fillMaxSize()) {

        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HistoryRange.entries.forEach { range ->
                FilterChip(
                    selected = viewModel.selectedRange == range,
                    onClick = { viewModel.onRangeSelected(range) },
                    label = { Text(range.label) }
                )
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when {
                viewModel.isLoading -> {
                    LoadingState(Modifier.fillMaxSize())
                }

                viewModel.errorMessage != null -> {
                    ErrorState(
                        message = viewModel.errorMessage ?: "",
                        onRetry = viewModel::loadHistory,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                viewModel.totalSteps() == 0L -> {
                    EmptyState(
                        icon = Icons.AutoMirrored.Filled.DirectionsWalk,
                        title = "No steps in this range yet",
                        message = "Go for a walk, then open the Home tab. Your steps sync and show up here.",
                        modifier = Modifier.fillMaxSize()
                    )
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)
                    ) {
                        item {
                            StepsLineChart(
                                entries = viewModel.entries,
                                modifier = Modifier.padding(bottom = 16.dp)
                            )
                        }
                        // Summary card -- totals for the whole selected range.
                        item {
                            Card(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(
                                        "Total (${viewModel.selectedRange.label})",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("${pk.edu.nust.nusthealth.util.NumberFormatter.formatWithCommas(viewModel.totalSteps())} steps")
                                    Text(String.format("%.2f km", viewModel.totalDistanceKm()))
                                    Text(String.format("%.0f kcal", viewModel.totalCalories()))
                                }
                            }
                        }

                        items(viewModel.entries.reversed()) { entry ->
                            Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(
                                        DateFormatter.formatWithOrdinal(entry.date),
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                        Text(
                                            "${pk.edu.nust.nusthealth.util.NumberFormatter.formatWithCommas(entry.steps)} steps",
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        Text(
                                            String.format("%.2f km", entry.distanceKm),
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        Text(
                                            String.format("%.0f kcal", entry.calories),
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}