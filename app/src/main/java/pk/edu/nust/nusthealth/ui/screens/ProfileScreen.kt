package pk.edu.nust.nusthealth.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.People
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.firebase.auth.FirebaseAuth
import pk.edu.nust.nusthealth.ui.components.Avatar
import pk.edu.nust.nusthealth.ui.components.BackgroundSyncCard
import pk.edu.nust.nusthealth.ui.components.CompactHeatmap
import pk.edu.nust.nusthealth.ui.components.MotivationToggleCard
import pk.edu.nust.nusthealth.ui.components.TagChip
import pk.edu.nust.nusthealth.ui.components.rememberTags
import pk.edu.nust.nusthealth.util.LevelCalculator
import pk.edu.nust.nusthealth.util.NumberFormatter
import pk.edu.nust.nusthealth.viewmodel.ProfileViewModel

@Composable
fun ProfileScreen(
    onSignedOut: () -> Unit,
    onViewAchievements: () -> Unit,
    onViewWeeklyReport: () -> Unit,
    onViewFriends: () -> Unit,
    onEditProfile: () -> Unit,
    onEditGoal: () -> Unit,
    viewModel: ProfileViewModel = viewModel()
) {
    val auth = remember { FirebaseAuth.getInstance() }
    val myUid = auth.currentUser?.uid
    val myTag = rememberTags(listOfNotNull(myUid))[myUid ?: ""]
    var showSignOutDialog by remember { mutableStateOf(false) }

    // Every time the tab opens: shows saved data right away (if any) and refreshes
    // quietly, so edits from Edit Profile / Daily Goal show up when you come back.
    LaunchedEffect(Unit) { viewModel.refresh() }

    if (viewModel.isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    if (viewModel.loadFailed) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "Couldn't load your profile. Check your connection and try again.",
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 32.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = viewModel::retry) { Text("Try Again") }
            }
        }
        return
    }

    // A plain scrolling Column, not a LazyColumn: this screen has only ~10 blocks,
    // and a lazy list would throw them away and rebuild them (re-decoding the photo,
    // re-checking Health Connect) every time they scroll back into view.
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // ---- Who you are ----
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Avatar(photoBytes = viewModel.photoBytes, name = viewModel.displayName, size = 96.dp)
            Spacer(modifier = Modifier.height(12.dp))
            Text(viewModel.displayName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            if (myTag != null) {
                Spacer(modifier = Modifier.height(6.dp))
                TagChip(myTag)
            }
            if (viewModel.department.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    viewModel.department,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (viewModel.bio.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(viewModel.bio, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
            }
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedButton(onClick = onEditProfile) { Text("Edit Profile") }
        }

        // ---- How you're doing ----
        RatingCard(rating = viewModel.rating, title = viewModel.ratingTitle)

        StatsCard(
            level = viewModel.lifetimeSteps?.let { LevelCalculator.currentLevel(it) },
            currentStreak = viewModel.currentStreak,
            todayRank = viewModel.todayRank,
            weeklySteps = viewModel.weeklySteps,
            monthlySteps = viewModel.monthlySteps,
            lifetimeSteps = viewModel.lifetimeSteps
        )

        if (viewModel.heatmapEntries.isNotEmpty()) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Box(modifier = Modifier.padding(16.dp)) {
                    CompactHeatmap(entries = viewModel.heatmapEntries, dailyGoal = viewModel.dailyGoal)
                }
            }
        }

        // ---- Places to go ----
        SectionHeader("Activity")
        Card(modifier = Modifier.fillMaxWidth()) {
            NavRow(Icons.Filled.EmojiEvents, "Achievements", "Levels, badges and trophies", onViewAchievements)
            HorizontalDivider(modifier = Modifier.padding(start = 56.dp))
            NavRow(Icons.Filled.Assessment, "Weekly Report", "How this week went", onViewWeeklyReport)
            HorizontalDivider(modifier = Modifier.padding(start = 56.dp))
            NavRow(
                Icons.Filled.People,
                "Friends",
                if (viewModel.friendCount == 1) "1 friend" else "${viewModel.friendCount} friends",
                onViewFriends
            )
        }

        // ---- Settings ----
        SectionHeader("Settings")
        Card(modifier = Modifier.fillMaxWidth()) {
            NavRow(
                Icons.Filled.Flag,
                "Daily goal",
                "${NumberFormatter.formatWithCommas(viewModel.dailyGoal.toLong())} steps",
                onEditGoal
            )
        }
        BackgroundSyncCard()
        MotivationToggleCard()

        TextButton(
            onClick = { showSignOutDialog = true },
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Sign Out")
        }
    }

    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            icon = { Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null) },
            title = { Text("Sign out?") },
            text = { Text("Your steps stay saved. Sign back in any time with the same Google account to pick up where you left off.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showSignOutDialog = false
                        auth.signOut()
                        onSignedOut()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("Sign Out") }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutDialog = false }) { Text("Cancel") }
            }
        )
    }
}


@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp, top = 8.dp)
    )
}

/** A full-width tappable row: icon, title, subtitle, and a ">" on the right. */
@Composable
private fun NavRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun RatingCard(rating: Double?, title: String) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Walker Rating", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))

            if (rating == null) {
                Text("Unrated", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Your rating appears after your first week in the app.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        String.format("%.1f", rating),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        " / 10",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (rating >= 8.0) MaterialTheme.colorScheme.tertiary
                        else MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { (rating / 10.0).toFloat().coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(8.dp),
                    color = if (rating >= 8.0) MaterialTheme.colorScheme.tertiary
                    else MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "Based on your last 30 days and recent league finishes. Walk 8,000+ steps " +
                            "most days, reach your daily goal (a higher goal counts for more), and " +
                            "place in the weekly league to climb.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** Six numbers in one card, two rows of three. "–" means that number is still loading. */
@Composable
private fun StatsCard(
    level: Int?,
    currentStreak: Int?,
    todayRank: Int?,
    weeklySteps: Long?,
    monthlySteps: Long?,
    lifetimeSteps: Long?
) {
    fun steps(value: Long?) = value?.let { NumberFormatter.formatWithCommas(it) } ?: "–"

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(vertical = 16.dp)) {
            Row(modifier = Modifier.fillMaxWidth()) {
                StatCell("Level", level?.toString() ?: "–", Modifier.weight(1f))
                StatCell(
                    "Streak",
                    currentStreak?.let { if (it == 1) "1 day" else "$it days" } ?: "–",
                    Modifier.weight(1f)
                )
                StatCell("Today's rank", todayRank?.let { "#$it" } ?: "–", Modifier.weight(1f))
            }
            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                StatCell("This week", steps(weeklySteps), Modifier.weight(1f))
                StatCell("This month", steps(monthlySteps), Modifier.weight(1f))
                StatCell("Lifetime", steps(lifetimeSteps), Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun StatCell(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1)
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}