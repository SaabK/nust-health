package pk.edu.nust.nusthealth.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.google.firebase.auth.FirebaseAuth
import pk.edu.nust.nusthealth.util.rememberIsOnline

sealed class Tab(val route: String, val label: String) {
    object Dashboard : Tab("dashboard", "Home")
    object History : Tab("history", "History")
    object Leaderboard : Tab("leaderboard", "Leaderboard")
    object Profile : Tab("profile", "Profile")
}

private val tabs = listOf(Tab.Dashboard, Tab.History, Tab.Leaderboard, Tab.Profile)

@Composable
fun MainScreen(
    onSignedOut: () -> Unit
) {
    val navController = rememberNavController()
    val myUid = remember { FirebaseAuth.getInstance().currentUser?.uid }
    val isOnline = rememberIsOnline()

    // Tapping yourself goes to your own Profile tab (where you can edit it);
    // tapping anyone else opens their public profile.
    val openStudent: (String) -> Unit = { uid ->
        if (uid == myUid) {
            navController.navigate(Tab.Profile.route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        } else {
            navController.navigate("student/$uid")
        }
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentDestination = navBackStackEntry?.destination

                tabs.forEach { tab ->
                    val isSelected = currentDestination?.hierarchy?.any { it.route == tab.route } == true

                    NavigationBarItem(
                        selected = isSelected,
                        onClick = {
                            navController.navigate(tab.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = when (tab) {
                                    Tab.Dashboard -> Icons.Filled.Home
                                    Tab.History -> Icons.Filled.History
                                    Tab.Leaderboard -> Icons.Filled.Leaderboard
                                    Tab.Profile -> Icons.Filled.Person
                                },
                                contentDescription = tab.label
                            )
                        },
                        label = { Text(tab.label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding)) {
            AnimatedVisibility(visible = !isOnline) {
                OfflineBanner()
            }

            NavHost(
                navController = navController,
                startDestination = Tab.Dashboard.route,
                modifier = Modifier.weight(1f)
            ) {
                composable(Tab.Dashboard.route) {
                    DashboardScreen(onViewFriends = { navController.navigate("friends") })
                }
                composable(Tab.History.route) { HistoryScreen() }
                composable(Tab.Leaderboard.route) {
                    LeaderboardScreen(onStudentClick = openStudent)
                }
                composable(Tab.Profile.route) {
                    ProfileScreen(
                        onSignedOut = onSignedOut,
                        onViewAchievements = { navController.navigate("achievements") },
                        onViewWeeklyReport = { navController.navigate("weekly_report") },
                        onEditProfile = { navController.navigate("edit_profile") },
                        onEditGoal = { navController.navigate("edit_goal") }
                    )
                }
                composable("achievements") { AchievementsScreen() }
                composable("friends") {
                    FriendsScreen(onStudentClick = openStudent)
                }
                composable("weekly_report") { WeeklyReportScreen() }
                composable("edit_profile") {
                    EditProfileScreen(onDone = { navController.popBackStack() })
                }
                composable("edit_goal") {
                    EditGoalScreen(onDone = { navController.popBackStack() })
                }
                composable(
                    route = "student/{uid}",
                    arguments = listOf(navArgument("uid") { type = NavType.StringType })
                ) {
                    StudentProfileScreen()
                }
            }
        }
    }
}

@Composable
private fun OfflineBanner() {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "You're offline. Showing saved data; your steps sync when you reconnect.",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onErrorContainer,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
        )
    }
}