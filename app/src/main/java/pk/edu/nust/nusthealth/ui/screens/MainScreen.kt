package pk.edu.nust.nusthealth.ui.screens

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.compose.material.icons.filled.History
import pk.edu.nust.nusthealth.ui.screens.AchievementsScreen
import pk.edu.nust.nusthealth.ui.screens.FriendsScreen

/**
 * Each tab is a sealed route -- using a sealed class instead of raw strings
 * avoids typos when navigating (compiler catches mistakes instead of a
 * silent runtime failure from a mistyped route string).
 */
sealed class Tab(val route: String, val label: String) {
    object Dashboard : Tab("dashboard", "Home")
    object History : Tab("history", "History")
    object Leaderboard : Tab("leaderboard", "Leaderboard")
    object Profile : Tab("profile", "Profile")
}

private val tabs = listOf(Tab.Dashboard, Tab.History, Tab.Leaderboard, Tab.Profile)

/**
 * The main app shell once a student is signed in and Health Connect is ready.
 * Owns the bottom nav bar and the NavHost that swaps content between tabs.
 *
 * onSignedOut is passed down to ProfileScreen so it can bubble back up to
 * MainActivity, which is responsible for flipping isSignedIn back to false
 * and returning to the SignInScreen.
 */
@Composable
fun MainScreen(
    onSignedOut: () -> Unit
) {
    val navController = rememberNavController()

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
                                // Avoids building up a huge back stack of
                                // repeated tab visits -- always pop back to
                                // the graph's start before navigating.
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
        NavHost(
            navController = navController,
            startDestination = Tab.Dashboard.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Tab.Dashboard.route) { DashboardScreen() }
            composable(Tab.History.route) { HistoryScreen() }
            composable(Tab.Leaderboard.route) { LeaderboardScreen() }
            composable(Tab.Profile.route) {
                ProfileScreen(
                    onSignedOut = onSignedOut,
                    onViewAchievements = { navController.navigate("achievements") },
                    onViewFriends = { navController.navigate("friends") }
                )
            }
            composable("achievements") { AchievementsScreen() }
            composable("friends") { FriendsScreen() }
        }
    }
}