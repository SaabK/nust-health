package pk.edu.nust.nusthealth.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import pk.edu.nust.nusthealth.util.NumberFormatter
import pk.edu.nust.nusthealth.viewmodel.ALL_DEPARTMENTS
import pk.edu.nust.nusthealth.viewmodel.LeaderboardPeriod
import pk.edu.nust.nusthealth.viewmodel.LeaderboardViewModel
import pk.edu.nust.nusthealth.viewmodel.NUST_DEPARTMENTS

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LeaderboardScreen(
    viewModel: LeaderboardViewModel = viewModel()
) {
    var departmentMenuExpanded by remember { mutableStateOf(false) }
    val departmentOptions = listOf(ALL_DEPARTMENTS) + NUST_DEPARTMENTS

    Column(modifier = Modifier.fillMaxSize()) {

        // Today/Week/Month/All-Time chips.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LeaderboardPeriod.entries.forEach { period ->
                FilterChip(
                    selected = viewModel.selectedPeriod == period,
                    onClick = { viewModel.onPeriodSelected(period) },
                    label = { Text(period.label) }
                )
            }
        }

        // Department filter dropdown.
        ExposedDropdownMenuBox(
            expanded = departmentMenuExpanded,
            onExpandedChange = { departmentMenuExpanded = it },
            modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 8.dp)
        ) {
            OutlinedTextField(
                value = viewModel.selectedDepartment,
                onValueChange = {},
                readOnly = true,
                label = { Text("Department") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = departmentMenuExpanded) },
                modifier = Modifier.fillMaxWidth().menuAnchor()
            )
            ExposedDropdownMenu(
                expanded = departmentMenuExpanded,
                onDismissRequest = { departmentMenuExpanded = false }
            ) {
                departmentOptions.forEach { dept ->
                    DropdownMenuItem(
                        text = { Text(dept) },
                        onClick = {
                            viewModel.onDepartmentSelected(dept)
                            departmentMenuExpanded = false
                        }
                    )
                }
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when {
                viewModel.isLoading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }

                viewModel.errorMessage != null -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(viewModel.errorMessage ?: "", color = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(onClick = { viewModel.loadLeaderboard() }) {
                            Text("Try Again")
                        }
                    }
                }

                viewModel.entries.isEmpty() -> {
                    Text(
                        "No steps recorded yet",
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)
                    ) {
                        itemsIndexed(viewModel.entries) { index, entry ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "#${index + 1}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.width(48.dp)
                                    )
                                    Text(
                                        text = entry.displayName,
                                        style = MaterialTheme.typography.bodyLarge,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = NumberFormatter.formatWithCommas(entry.steps),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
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