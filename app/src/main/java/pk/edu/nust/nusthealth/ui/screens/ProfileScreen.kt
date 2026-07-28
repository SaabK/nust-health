package pk.edu.nust.nusthealth.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.firebase.auth.FirebaseAuth
import pk.edu.nust.nusthealth.data.remote.StepsRepository
import pk.edu.nust.nusthealth.data.remote.UserRepository
import pk.edu.nust.nusthealth.util.LevelCalculator
import pk.edu.nust.nusthealth.util.NumberFormatter
import pk.edu.nust.nusthealth.util.StreakCalculator
import pk.edu.nust.nusthealth.viewmodel.FriendsViewModel

@Composable
fun ProfileScreen(
    onSignedOut: () -> Unit,
    onViewAchievements: () -> Unit,
    onViewFriends: () -> Unit
) {
    val auth = FirebaseAuth.getInstance()
    val userRepository = remember { UserRepository() }
    val stepsRepository = remember { StepsRepository() }
    val friendsViewModel: FriendsViewModel = viewModel()

    var displayName by remember { mutableStateOf("") }
    var department by remember { mutableStateOf("") }
    var dailyGoal by remember { mutableStateOf(10000) }
    var friendCode by remember { mutableStateOf("") }
    var lifetimeSteps by remember { mutableStateOf(0L) }
    var weeklySteps by remember { mutableStateOf(0L) }
    var monthlySteps by remember { mutableStateOf(0L) }
    var todayRank by remember { mutableStateOf<Int?>(null) }
    var currentStreak by remember { mutableStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        val profile = userRepository.getUserProfile()
        displayName = profile?.displayName ?: ""
        department = profile?.department ?: ""
        dailyGoal = profile?.dailyGoal ?: 10000
        friendCode = profile?.friendCode ?: ""

        lifetimeSteps = stepsRepository.getMyLifetimeSteps()
        weeklySteps = stepsRepository.getWeeklyLeaderboard()
            .find { it.uid == auth.currentUser?.uid }?.steps ?: 0L
        monthlySteps = stepsRepository.getMonthlyLeaderboard()
            .find { it.uid == auth.currentUser?.uid }?.steps ?: 0L
        todayRank = stepsRepository.getMyTodayRank()

        val streakData = stepsRepository.getMyStepsForStreak()
        val streakResult = StreakCalculator.calculateStreaks(streakData, dailyGoal)
        currentStreak = streakResult.currentStreak

        isLoading = false
    }

    if (isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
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
                Surface(
                    shape = androidx.compose.foundation.shape.CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(80.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = displayName.firstOrNull()?.uppercase() ?: "?",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(displayName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    department,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            StatsGrid(
                lifetimeSteps = lifetimeSteps,
                level = LevelCalculator.currentLevel(lifetimeSteps),
                dailyGoal = dailyGoal,
                weeklySteps = weeklySteps,
                monthlySteps = monthlySteps,
                todayRank = todayRank,
                currentStreak = currentStreak
            )
        }

        item {
            Spacer(modifier = Modifier.height(24.dp))
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Your Friend Code", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        friendCode,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    Text("Add a Friend", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = friendsViewModel.codeInput,
                        onValueChange = friendsViewModel::onCodeChanged,
                        label = { Text("Friend's code") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (friendsViewModel.message != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            friendsViewModel.message ?: "",
                            color = if (friendsViewModel.isError) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = { friendsViewModel.onAddFriendClicked() },
                        enabled = !friendsViewModel.isAdding,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (friendsViewModel.isAdding) "Adding..." else "Add Friend")
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedButton(
                onClick = onViewFriends,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("View Friends")
            }
        }

        item {
            Spacer(modifier = Modifier.height(24.dp))
            Button(onClick = onViewAchievements, modifier = Modifier.fillMaxWidth()) {
                Text("View Achievements")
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
private fun StatsGrid(
    lifetimeSteps: Long,
    level: Int,
    dailyGoal: Int,
    weeklySteps: Long,
    monthlySteps: Long,
    todayRank: Int?,
    currentStreak: Int
) {
    val stats = listOf(
        "Level" to "$level",
        "Lifetime Steps" to NumberFormatter.formatWithCommas(lifetimeSteps),
        "Today's Rank" to (todayRank?.let { "#$it" } ?: "Not ranked yet"),
        "Daily Goal" to NumberFormatter.formatWithCommas(dailyGoal.toLong()),
        "This Week" to NumberFormatter.formatWithCommas(weeklySteps),
        "This Month" to NumberFormatter.formatWithCommas(monthlySteps),
        "Current Streak" to "$currentStreak days",
        "Friends" to "Coming soon"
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