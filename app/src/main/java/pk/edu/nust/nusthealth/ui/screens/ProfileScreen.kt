package pk.edu.nust.nusthealth.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseAuth
import pk.edu.nust.nusthealth.data.remote.ProfileRepository
import pk.edu.nust.nusthealth.data.remote.StepsRepository
import pk.edu.nust.nusthealth.data.remote.UserRepository
import pk.edu.nust.nusthealth.model.HistoryEntry
import pk.edu.nust.nusthealth.ui.components.Avatar
import pk.edu.nust.nusthealth.ui.components.CompactHeatmap
import pk.edu.nust.nusthealth.util.GoalHistory
import pk.edu.nust.nusthealth.util.LevelCalculator
import pk.edu.nust.nusthealth.util.NumberFormatter
import pk.edu.nust.nusthealth.util.StreakCalculator
import pk.edu.nust.nusthealth.util.safely
import pk.edu.nust.nusthealth.ui.components.BackgroundSyncCard
import pk.edu.nust.nusthealth.ui.components.TagChip
import pk.edu.nust.nusthealth.ui.components.rememberTags
import pk.edu.nust.nusthealth.ui.components.MotivationToggleCard

@Composable
fun ProfileScreen(
    onSignedOut: () -> Unit,
    onViewAchievements: () -> Unit,
    onViewWeeklyReport: () -> Unit,
    onEditProfile: () -> Unit,
    onEditGoal: () -> Unit
) {
    val context = LocalContext.current
    val auth = FirebaseAuth.getInstance()
    val userRepository = remember { UserRepository() }
    val stepsRepository = remember { StepsRepository() }
    val profileRepository = remember { ProfileRepository(context.applicationContext) }
    val myTags = rememberTags(listOfNotNull(auth.currentUser?.uid))
    val myTag = myTags[auth.currentUser?.uid ?: ""]

    var displayName by remember { mutableStateOf("") }
    var department by remember { mutableStateOf("") }
    var bio by remember { mutableStateOf("") }
    var photoBytes by remember { mutableStateOf<ByteArray?>(null) }
    var rating by remember { mutableStateOf<Double?>(null) }
    var ratingTitle by remember { mutableStateOf("Unrated") }
    var dailyGoal by remember { mutableStateOf(10000) }
    var friendCount by remember { mutableStateOf(0) }
    var lifetimeSteps by remember { mutableStateOf(0L) }
    var weeklySteps by remember { mutableStateOf(0L) }
    var monthlySteps by remember { mutableStateOf(0L) }
    var todayRank by remember { mutableStateOf<Int?>(null) }
    var currentStreak by remember { mutableStateOf(0) }
    var heatmapEntries by remember { mutableStateOf<List<HistoryEntry>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var loadFailed by remember { mutableStateOf(false) }
    var reloadKey by remember { mutableStateOf(0) }

    LaunchedEffect(reloadKey) {
        isLoading = true
        loadFailed = false

        // Each piece loads on its own: a failure leaves that piece at its
        // default instead of crashing the screen.
        val privateProfile = safely { userRepository.getUserProfile() }
        val publicProfile = safely { profileRepository.getMyPublicProfile() }

        if (privateProfile == null && publicProfile == null) {
            loadFailed = true
            isLoading = false
            return@LaunchedEffect
        }

        displayName = publicProfile?.displayName ?: privateProfile?.displayName ?: ""
        department = publicProfile?.department ?: privateProfile?.department ?: ""
        bio = publicProfile?.bio ?: ""
        photoBytes = publicProfile?.photo
        rating = publicProfile?.rating
        ratingTitle = publicProfile?.ratingTitle ?: "Unrated"
        dailyGoal = privateProfile?.dailyGoal ?: 10000
        friendCount = privateProfile?.friendCount ?: 0
        val goalHistory = privateProfile?.goalHistory ?: emptyMap()

        lifetimeSteps = safely { stepsRepository.getMyLifetimeSteps() } ?: 0L
        todayRank = safely { stepsRepository.getMyTodayRank() }

        // Each day is judged by the goal the student had on that day.
        val streakData = safely { stepsRepository.getMyStepsForStreak() } ?: emptyList()
        val streakResult = StreakCalculator.calculateStreaks(streakData) { date ->
            GoalHistory.goalFor(date, goalHistory, dailyGoal)
        }
        currentStreak = streakResult.currentStreak

        heatmapEntries = safely { stepsRepository.getMyHistoryExtended(60) } ?: emptyList()

        val monday = pk.edu.nust.nusthealth.util.LeagueWeek.mondayOf(java.time.LocalDate.now()).toString()
        val firstOfMonth = java.time.LocalDate.now().withDayOfMonth(1).toString()
        weeklySteps = heatmapEntries.filter { it.date >= monday }.sumOf { it.steps }
        monthlySteps = heatmapEntries.filter { it.date >= firstOfMonth }.sumOf { it.steps }

        isLoading = false
    }

    if (isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    if (loadFailed) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "Couldn't load your profile. Check your connection and try again.",
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 32.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = { reloadKey++ }) { Text("Try Again") }
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp)
    ) {
        item {
            Column(
                modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Avatar(photoBytes = photoBytes, name = displayName, size = 96.dp)
                Spacer(modifier = Modifier.height(12.dp))
                Text(displayName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                if (myTag != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    TagChip(myTag)
                }
                Text(
                    department,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (bio.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        bio,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(onClick = onEditProfile) {
                    Text("Edit Profile")
                }
            }
        }

        item { RatingCard(rating = rating, title = ratingTitle) }

        item {
            StatsGrid(
                lifetimeSteps = lifetimeSteps,
                level = LevelCalculator.currentLevel(lifetimeSteps),
                dailyGoal = dailyGoal,
                weeklySteps = weeklySteps,
                monthlySteps = monthlySteps,
                todayRank = todayRank,
                currentStreak = currentStreak,
                friendCount = friendCount
            )
        }

        item {
            Spacer(modifier = Modifier.height(24.dp))
            Card(modifier = Modifier.fillMaxWidth()) {
                Box(modifier = Modifier.padding(16.dp)) {
                    CompactHeatmap(entries = heatmapEntries, dailyGoal = dailyGoal)
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(24.dp))
            BackgroundSyncCard()
        }

        item {
            Spacer(modifier = Modifier.height(12.dp))
            MotivationToggleCard()
        }

        item {
            Spacer(modifier = Modifier.height(24.dp))
            Button(onClick = onViewAchievements, modifier = Modifier.fillMaxWidth()) {
                Text("View Achievements")
            }
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedButton(onClick = onViewWeeklyReport, modifier = Modifier.fillMaxWidth()) {
                Text("Weekly Report")
            }
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedButton(onClick = onEditGoal, modifier = Modifier.fillMaxWidth()) {
                Text("Change Daily Goal")
            }
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedButton(
                onClick = {
                    auth.signOut()
                    onSignedOut()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Sign Out")
            }
        }


    }
}

@Composable
private fun RatingCard(rating: Double?, title: String) {
    Card(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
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
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { (rating / 10.0).toFloat().coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(8.dp)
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

@Composable
private fun StatsGrid(
    lifetimeSteps: Long,
    level: Int,
    dailyGoal: Int,
    weeklySteps: Long,
    monthlySteps: Long,
    todayRank: Int?,
    currentStreak: Int,
    friendCount: Int
) {
    val stats = listOf(
        "Level" to "$level",
        "Lifetime Steps" to NumberFormatter.formatWithCommas(lifetimeSteps),
        "Today's Rank" to (todayRank?.let { "#$it" } ?: "Not ranked yet"),
        "Daily Goal" to NumberFormatter.formatWithCommas(dailyGoal.toLong()),
        "This Week" to NumberFormatter.formatWithCommas(weeklySteps),
        "This Month" to NumberFormatter.formatWithCommas(monthlySteps),
        "Current Streak" to "$currentStreak days",
        "Friends" to "$friendCount"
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
                            Text(
                                label,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                value,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                if (rowStats.size == 1) Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}