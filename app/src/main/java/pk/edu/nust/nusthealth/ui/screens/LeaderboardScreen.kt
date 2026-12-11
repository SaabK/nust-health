package pk.edu.nust.nusthealth.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import pk.edu.nust.nusthealth.data.remote.LastWeekResult
import pk.edu.nust.nusthealth.data.remote.RatingBadge
import pk.edu.nust.nusthealth.data.remote.UserTag
import pk.edu.nust.nusthealth.model.LeaderboardEntry
import pk.edu.nust.nusthealth.ui.components.Avatar
import pk.edu.nust.nusthealth.ui.components.NameWithTag
import pk.edu.nust.nusthealth.ui.components.RatingChip
import pk.edu.nust.nusthealth.ui.components.rememberRatings
import pk.edu.nust.nusthealth.ui.components.rememberTags
import pk.edu.nust.nusthealth.ui.components.rememberThumbnails
import pk.edu.nust.nusthealth.util.NumberFormatter
import pk.edu.nust.nusthealth.viewmodel.ALL_DEPARTMENTS
import pk.edu.nust.nusthealth.viewmodel.LeaderboardPeriod
import pk.edu.nust.nusthealth.viewmodel.LeaderboardViewModel
import pk.edu.nust.nusthealth.viewmodel.NUST_DEPARTMENTS
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import pk.edu.nust.nusthealth.ui.components.EmptyState
import pk.edu.nust.nusthealth.ui.components.ErrorState
import pk.edu.nust.nusthealth.ui.components.LoadingState
import kotlinx.coroutines.launch

private fun rankLabel(rank: Int): String = when (rank) {
    1 -> "🥇"
    2 -> "🥈"
    3 -> "🥉"
    else -> "#$rank"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LeaderboardScreen(
    onStudentClick: (String) -> Unit,
    viewModel: LeaderboardViewModel = viewModel()
) {
    var departmentMenuExpanded by remember { mutableStateOf(false) }
    val departmentOptions = listOf(ALL_DEPARTMENTS) + NUST_DEPARTMENTS
    val isLeague = viewModel.selectedPeriod == LeaderboardPeriod.LEAGUE

    // Photos, ratings and tags for the top 100 rows plus last week's podium. Rows
    // beyond that show an initial letter and no badges, which keeps the number
    // of downloads bounded.
    val visibleUids = remember(viewModel.entries, viewModel.lastWeek) {
        (viewModel.entries.take(100).map { it.uid } +
                (viewModel.lastWeek?.podium?.map { it.uid } ?: emptyList())).distinct()
    }
    val photos = rememberThumbnails(visibleUids)
    val ratings = rememberRatings(visibleUids)
    val tags = rememberTags(visibleUids)

    // "Your rank" bar: shown at the bottom when your own row is scrolled off-screen.
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val myIndex = remember(viewModel.entries, viewModel.myUid) {
        viewModel.entries.indexOfFirst { it.uid == viewModel.myUid }
    }
    // Items above the first leaderboard row: league card, last week's card (if any), "Current standings".
    val headerCount = if (isLeague) {
        2 + if (viewModel.lastWeek?.podium?.isNotEmpty() == true) 1 else 0
    } else 0
    val myListIndex = headerCount + myIndex
    val showMyRankBar by remember(myIndex, myListIndex) {
        derivedStateOf {
            myIndex >= 0 && listState.layoutInfo.visibleItemsInfo.none { it.index == myListIndex }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {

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

        // The league is one global competition, so no department filter there.
        if (!isLeague) {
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
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when {
                viewModel.isLoading -> {
                    LoadingState(Modifier.fillMaxSize())
                }

                viewModel.errorMessage != null -> {
                    ErrorState(
                        message = viewModel.errorMessage ?: "",
                        onRetry = { viewModel.loadLeaderboard() },
                        modifier = Modifier.fillMaxSize()
                    )
                }

                else -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                        contentPadding = PaddingValues(bottom = 88.dp)
                    ) {
                        if (isLeague) {
                            item {
                                LeagueHeaderCard(
                                    weekNumber = viewModel.leagueWeekNumber(),
                                    daysLeft = viewModel.leagueDaysLeft()
                                )
                            }
                            viewModel.lastWeek?.takeIf { it.podium.isNotEmpty() }?.let { result ->
                                item { LastWeekCard(result, photos, ratings, tags, onStudentClick) }
                            }
                            item {
                                Text(
                                    "Current standings",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(top = 4.dp, bottom = 4.dp)
                                )
                            }
                        }

                        if (viewModel.entries.isEmpty()) {
                            item {
                                EmptyState(
                                    icon = Icons.AutoMirrored.Filled.DirectionsWalk,
                                    title = if (isLeague) "This week's league is wide open" else "No steps recorded yet",
                                    message = if (isLeague) "Nobody has synced steps this week. Walk now and grab the top spot."
                                    else "Try another time period or department, or be the first on the board.",
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        } else {
                            itemsIndexed(viewModel.entries) { index, entry ->
                                LeaderboardRow(
                                    rank = index + 1,
                                    entry = entry,
                                    isMe = entry.uid == viewModel.myUid,
                                    photo = photos[entry.uid],
                                    rating = ratings[entry.uid]?.score,
                                    tag = tags[entry.uid],
                                    onClick = { onStudentClick(entry.uid) }
                                )
                            }
                        }
                    }

                    val me = viewModel.entries.getOrNull(myIndex)
                    MyRankBar(
                        visible = showMyRankBar && me != null,
                        rank = myIndex + 1,
                        steps = me?.steps ?: 0L,
                        onClick = { scope.launch { listState.animateScrollToItem(myListIndex) } },
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }
        }
    }
}

/** Slides up from the bottom while your own row is off-screen. Tap it to scroll to your row. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MyRankBar(
    visible: Boolean,
    rank: Int,
    steps: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = slideInVertically { it } + fadeIn(),
        exit = slideOutVertically { it } + fadeOut()
    ) {
        Surface(
            onClick = onClick,
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shadowElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = rankLabel(rank),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.width(56.dp)
                )
                Text(
                    text = "Your rank · tap to jump",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = NumberFormatter.formatWithCommas(steps),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun LeagueHeaderCard(weekNumber: Int, daysLeft: Long) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    "Week $weekNumber League",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text("Monday to Sunday", style = MaterialTheme.typography.bodySmall)
            }
            Text(
                when {
                    daysLeft <= 0L -> "Final day"
                    daysLeft == 1L -> "1 day left"
                    else -> "$daysLeft days left"
                },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun LastWeekCard(
    result: LastWeekResult,
    photos: Map<String, ByteArray?>,
    ratings: Map<String, RatingBadge>,
    tags: Map<String, UserTag?>,
    onStudentClick: (String) -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
        Column(modifier = Modifier.padding(vertical = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "Week ${result.weekNumber} Results",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    if (result.isFinal) "Final" else "Provisional",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (result.isFinal) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            result.podium.forEachIndexed { index, entry ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onStudentClick(entry.uid) }
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(rankLabel(index + 1), modifier = Modifier.width(40.dp))
                    Avatar(photoBytes = photos[entry.uid], name = entry.displayName, size = 36.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    NameWithTag(
                        text = entry.displayName,
                        tag = tags[entry.uid],
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f)
                    )
                    ratings[entry.uid]?.score?.let { score ->
                        RatingChip(score)
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        NumberFormatter.formatWithCommas(entry.steps),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun LeaderboardRow(
    rank: Int,
    entry: LeaderboardEntry,
    isMe: Boolean,
    photo: ByteArray?,
    rating: Double?,
    tag: UserTag?,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        colors = if (isMe) CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        else CardDefaults.cardColors()
    ) {
        // The click sits on the Row inside the Card, so the ripple follows the Card's rounded corners.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = rankLabel(rank),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.width(44.dp)
            )
            Avatar(photoBytes = photo, name = entry.displayName, size = 40.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                NameWithTag(
                    text = if (isMe) "${entry.displayName} (you)" else entry.displayName,
                    tag = tag,
                    style = MaterialTheme.typography.bodyLarge
                )
                // Second line: rating badge, then department. Skipped when both are empty.
                if (rating != null || entry.department.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (rating != null) {
                            RatingChip(rating)
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        if (entry.department.isNotBlank()) {
                            Text(
                                text = entry.department,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = NumberFormatter.formatWithCommas(entry.steps),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}