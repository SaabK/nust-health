package pk.edu.nust.nusthealth.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import pk.edu.nust.nusthealth.model.HistoryEntry
import pk.edu.nust.nusthealth.util.NumberFormatter
import pk.edu.nust.nusthealth.viewmodel.DashboardViewModel
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.time.format.TextStyle as DateTextStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel = viewModel()
) {
    var isRefreshing by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current

    // Goal reached: a buzz, then the banner hides itself after 3 seconds.
    LaunchedEffect(viewModel.justReachedGoal) {
        if (viewModel.justReachedGoal) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            delay(3000)
            viewModel.onCelebrationShown()
        }
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = {
            coroutineScope.launch {
                isRefreshing = true
                viewModel.loadTodaySteps()
                isRefreshing = false
            }
        },
        modifier = Modifier.fillMaxSize()
    ) {
        when {
            viewModel.errorMessage != null -> {
                // Scrollable so pull-to-refresh still works from the error state.
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = viewModel.errorMessage ?: "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = { coroutineScope.launch { viewModel.loadTodaySteps() } }) {
                        Text("Try Again")
                    }
                }
            }

            viewModel.todaySteps == null -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }

            else -> DashboardContent(viewModel)
        }
    }
}

@Composable
private fun DashboardContent(viewModel: DashboardViewModel) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Greeting(firstName = viewModel.firstName)

        AnimatedVisibility(
            visible = viewModel.justReachedGoal,
            enter = fadeIn() + scaleIn(),
            exit = fadeOut() + scaleOut()
        ) {
            Surface(
                color = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "🎉 Goal reached! Nice work.",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }

        GoalRingCard(
            steps = viewModel.todaySteps ?: 0L,
            goal = viewModel.dailyGoal,
            progress = viewModel.progressFraction(),
            percent = viewModel.percentageComplete(),
            stepsRemaining = viewModel.stepsRemaining()
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile(
                icon = Icons.AutoMirrored.Filled.DirectionsWalk,
                value = String.format(Locale.getDefault(), "%.2f km", viewModel.todayDistanceKm),
                label = "Distance",
                modifier = Modifier.weight(1f)
            )
            StatTile(
                icon = Icons.Filled.LocalFireDepartment,
                value = String.format(Locale.getDefault(), "%.0f kcal", viewModel.todayCalories),
                label = "Calories",
                modifier = Modifier.weight(1f)
            )
            StatTile(
                icon = Icons.Filled.EventAvailable,
                value = viewModel.currentStreak?.let { if (it == 1) "1 day" else "$it days" } ?: "–",
                label = "Streak",
                modifier = Modifier.weight(1f)
            )
        }

        if (viewModel.weekEntries.isNotEmpty()) {
            WeekBarsCard(entries = viewModel.weekEntries, goal = viewModel.dailyGoal)
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun Greeting(firstName: String) {
    val hour = LocalTime.now().hour
    val greeting = when {
        hour < 12 -> "Good morning"
        hour < 17 -> "Good afternoon"
        else -> "Good evening"
    }
    val date = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault()))

    Column {
        Text(
            text = if (firstName.isBlank()) greeting else "$greeting, $firstName",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = date,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun GoalRingCard(
    steps: Long,
    goal: Int,
    progress: Float,
    percent: Int,
    stepsRemaining: Long
) {
    val goalReached = stepsRemaining <= 0L
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(durationMillis = 800),
        label = "goalProgress"
    )
    // The ring turns gold once the goal is reached.
    val ringColor by animateColorAsState(
        targetValue = if (goalReached) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
        label = "ringColor"
    )
    val stepsText = NumberFormatter.formatWithCommas(steps)
    val goalText = NumberFormatter.formatWithCommas(goal.toLong())

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(220.dp)
                    // TalkBack reads the ring as one sentence instead of separate numbers.
                    .semantics(mergeDescendants = true) {
                        contentDescription = "$stepsText of $goalText steps, $percent percent of your goal"
                    }
            ) {
                CircularProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier.fillMaxSize(),
                    color = ringColor,
                    strokeWidth = 14.dp,
                    trackColor = ringColor.copy(alpha = 0.15f),
                    strokeCap = StrokeCap.Round
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stepsText,
                        style = MaterialTheme.typography.displayMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Text(
                        text = "of $goalText steps",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = if (goalReached) "Goal complete for today!"
                else "${NumberFormatter.formatWithCommas(stepsRemaining)} steps to go",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "$percent% of your daily goal",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun StatTile(
    icon: ImageVector,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Card(modifier = modifier) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp)) {
            Icon(
                imageVector = icon,
                contentDescription = null, // the label below says what it is
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Seven bars, oldest on the left and today on the right, with a line at the goal. */
@Composable
private fun WeekBarsCard(entries: List<HistoryEntry>, goal: Int) {
    val chartHeight = 120.dp
    // Scale to whichever is bigger, the best day or the goal, so the goal line always fits.
    val scale = maxOf(entries.maxOf { it.steps }, goal.toLong(), 1L).toFloat()
    val goalFraction = (goal / scale).coerceIn(0f, 1f)
    val daysHit = entries.count { it.steps >= goal }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Last 7 days", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                "Goal reached on $daysHit of ${entries.size} days",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(16.dp))

            Box(modifier = Modifier.fillMaxWidth().height(chartHeight)) {
                Row(modifier = Modifier.fillMaxSize()) {
                    entries.forEachIndexed { index, entry ->
                        val isToday = index == entries.lastIndex
                        val fraction = (entry.steps / scale).coerceIn(0f, 1f)
                        val animatedFraction by animateFloatAsState(
                            targetValue = fraction,
                            animationSpec = tween(durationMillis = 600, delayMillis = index * 40),
                            label = "bar$index"
                        )
                        val barColor = when {
                            entry.steps >= goal -> MaterialTheme.colorScheme.primary
                            isToday -> MaterialTheme.colorScheme.secondary
                            else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                        }
                        // Each day gets an equal-width cell so bars line up with the labels below.
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .semantics(mergeDescendants = true) {
                                    contentDescription =
                                        "${dayName(entry.date, DateTextStyle.FULL)}: ${NumberFormatter.formatWithCommas(entry.steps)} steps"
                                },
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(24.dp)
                                    .fillMaxHeight(animatedFraction.coerceAtLeast(0.02f))
                                    .background(barColor, RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                            )
                        }
                    }
                }
                // Goal line.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset(y = chartHeight * (1f - goalFraction))
                        .height(1.dp)
                        .background(MaterialTheme.colorScheme.outline)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                entries.forEachIndexed { index, entry ->
                    Text(
                        text = if (index == entries.lastIndex) "Today" else dayName(entry.date, DateTextStyle.SHORT),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

/** "2026-12-12" -> "Sat" (SHORT) or "Saturday" (FULL). Falls back to the raw date if it can't parse. */
private fun dayName(isoDate: String, style: DateTextStyle): String = try {
    LocalDate.parse(isoDate).dayOfWeek.getDisplayName(style, Locale.getDefault())
} catch (e: Exception) {
    isoDate
}