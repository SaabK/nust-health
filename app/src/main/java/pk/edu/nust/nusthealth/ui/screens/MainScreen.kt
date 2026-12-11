package pk.edu.nust.nusthealth.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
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
import pk.edu.nust.nusthealth.ui.components.NustTopBar
import pk.edu.nust.nusthealth.util.rememberIsOnline

sealed class Tab(val route: String, val label: String) {
    object Dashboard : Tab("dashboard", "Home")
    object History : Tab("history", "History")
    object Leaderboard : Tab("leaderboard", "Leaderboard")
    object Profile : Tab("profile", "Profile")
}

private val tabs = listOf(Tab.Dashboard, Tab.History, Tab.Leaderboard, Tab.Profile)

/** Routes for screens that open on top of a tab. They get a back arrow and no bottom bar. */
private object Routes {
    const val ACHIEVEMENTS = "achievements"
    const val FRIENDS = "friends"
    const val WEEKLY_REPORT = "weekly_report"
    const val EDIT_PROFILE = "edit_profile"
    const val EDIT_GOAL = "edit_goal"
    const val STUDENT = "student/{uid}"
}

/** The title shown in the top bar for each route. */
private fun titleFor(route: String?): String = when (route) {
    Tab.Dashboard.route -> "Today"
    Tab.History.route -> "History"
    Tab.Leaderboard.route -> "Leaderboard"
    Tab.Profile.route -> "Profile"
    Routes.ACHIEVEMENTS -> "Achievements"
    Routes.FRIENDS -> "Friends"
    Routes.WEEKLY_REPORT -> "Weekly Report"
    Routes.EDIT_PROFILE -> "Edit Profile"
    Routes.EDIT_GOAL -> "Daily Goal"
    Routes.STUDENT -> "Student Profile"
    else -> "NUST Health"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    onSignedOut: () -> Unit
) {
    val navController = rememberNavController()
    val myUid = remember { FirebaseAuth.getInstance().currentUser?.uid }
    val isOnline = rememberIsOnline()

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val currentRoute = currentDestination?.route
    // null for a moment on first launch; treat it as Home so the bar doesn't flicker.
    val isTopLevel = currentRoute == null || tabs.any { it.route == currentRoute }
    val goBack: () -> Unit = { navController.navigateUp() }

    // A fresh scroll state per screen, so the bar's "scrolled" tint from one
    // screen doesn't carry over to the next.
    val topBarState = key(currentRoute) { rememberTopAppBarState() }
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(topBarState)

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
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            NustTopBar(
                title = titleFor(currentRoute),
                onBack = if (isTopLevel) null else goBack,
                scrollBehavior = scrollBehavior,
                actions = {
                    // Friends used to be a floating icon on the Dashboard; it lives here now.
                    if (currentRoute == Tab.Dashboard.route) {
                        IconButton(onClick = { navController.navigate(Routes.FRIENDS) }) {
                            Icon(Icons.Filled.People, contentDescription = "Friends")
                        }
                    }
                }
            )
        },
        bottomBar = {
            // Only the four main tabs show the bottom bar. Detail screens use the back arrow.
            if (isTopLevel) {
                NavigationBar {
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
        }
    ) { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding)) {
            AnimatedVisibility(visible = !isOnline) {
                OfflineBanner()
            }

            NavHost(
                navController = navController,
                startDestination = Tab.Dashboard.route,
                modifier = Modifier.weight(1f),
                // Quick cross-fades instead of the slow default, so screens feel snappy.
                enterTransition = { fadeIn(tween(220)) },
                exitTransition = { fadeOut(tween(160)) },
                popEnterTransition = { fadeIn(tween(220)) },
                popExitTransition = { fadeOut(tween(160)) }
            ) {
                composable(Tab.Dashboard.route) { DashboardScreen() }
                composable(Tab.History.route) { HistoryScreen() }
                composable(Tab.Leaderboard.route) {
                    LeaderboardScreen(onStudentClick = openStudent)
                }
                composable(Tab.Profile.route) {
                    ProfileScreen(
                        onSignedOut = onSignedOut,
                        onViewAchievements = { navController.navigate(Routes.ACHIEVEMENTS) },
                        onViewWeeklyReport = { navController.navigate(Routes.WEEKLY_REPORT) },
                        onViewFriends = { navController.navigate(Routes.FRIENDS) },
                        onEditProfile = { navController.navigate(Routes.EDIT_PROFILE) },
                        onEditGoal = { navController.navigate(Routes.EDIT_GOAL) }
                    )
                }
                composable(Routes.ACHIEVEMENTS) { AchievementsScreen() }
                composable(Routes.FRIENDS) {
                    FriendsScreen(onStudentClick = openStudent)
                }
                composable(Routes.WEEKLY_REPORT) { WeeklyReportScreen() }
                composable(Routes.EDIT_PROFILE) {
                    EditProfileScreen(onDone = { navController.popBackStack() })
                }
                composable(Routes.EDIT_GOAL) {
                    EditGoalScreen(onDone = { navController.popBackStack() })
                }
                composable(
                    route = Routes.STUDENT,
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