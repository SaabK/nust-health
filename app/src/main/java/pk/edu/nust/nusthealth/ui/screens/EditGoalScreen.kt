package pk.edu.nust.nusthealth.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import pk.edu.nust.nusthealth.data.remote.MAX_DAILY_GOAL
import pk.edu.nust.nusthealth.data.remote.MIN_DAILY_GOAL
import pk.edu.nust.nusthealth.util.NumberFormatter
import pk.edu.nust.nusthealth.util.RatingCalculator
import pk.edu.nust.nusthealth.viewmodel.EditGoalViewModel
import pk.edu.nust.nusthealth.viewmodel.GOAL_STEP

@Composable
fun EditGoalScreen(
    onDone: () -> Unit,
    viewModel: EditGoalViewModel = viewModel()
) {
    if (viewModel.isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    // How much a day at this goal is worth toward the Walker Rating.
    val goalValuePercent = ((viewModel.goal.toFloat() / RatingCalculator.GOAL_CREDIT_CAP) * 100)
        .toInt()
        .coerceAtMost(100)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Daily Goal", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            "Pick the step count you want to hit every day.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(32.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IconButton(
                onClick = { viewModel.onStep(-GOAL_STEP) },
                enabled = viewModel.goal > MIN_DAILY_GOAL
            ) {
                Icon(Icons.Filled.Remove, contentDescription = "Decrease goal")
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    NumberFormatter.formatWithCommas(viewModel.goal.toLong()),
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "steps per day",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            IconButton(
                onClick = { viewModel.onStep(GOAL_STEP) },
                enabled = viewModel.goal < MAX_DAILY_GOAL
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Increase goal")
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 40 intervals of 1,000 between 10,000 and 50,000 means 39 stops in between.
        Slider(
            value = viewModel.goal.toFloat(),
            onValueChange = viewModel::onSliderChanged,
            valueRange = MIN_DAILY_GOAL.toFloat()..MAX_DAILY_GOAL.toFloat(),
            steps = (MAX_DAILY_GOAL - MIN_DAILY_GOAL) / GOAL_STEP - 1,
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                "Min ${NumberFormatter.formatWithCommas(MIN_DAILY_GOAL.toLong())}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                "Max ${NumberFormatter.formatWithCommas(MAX_DAILY_GOAL.toLong())}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Live payoff line: updates as the slider moves.
        Text(
            if (goalValuePercent >= 100) {
                "Each day you reach this goal earns full credit toward your Walker Rating."
            } else {
                "Each day you reach this goal earns $goalValuePercent% credit toward your " +
                        "Walker Rating. A ${NumberFormatter.formatWithCommas(RatingCalculator.GOAL_CREDIT_CAP.toLong())} goal earns 100%."
            },
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Before you change it", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "A higher goal is worth more. Your Walker Rating, the ★ badge next to your " +
                            "name on the leaderboard, gives credit for every day you reach your goal, " +
                            "and bigger goals earn more credit per day. The credit only counts on days " +
                            "you actually reach the goal, so pick one you can hit.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "Raising your goal never hurts your past: your streak and rating judge each " +
                            "earlier day by the goal you had on that day. Your goal can be set " +
                            "between ${NumberFormatter.formatWithCommas(MIN_DAILY_GOAL.toLong())} and " +
                            "${NumberFormatter.formatWithCommas(MAX_DAILY_GOAL.toLong())}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (viewModel.errorMessage != null) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                viewModel.errorMessage ?: "",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = { viewModel.onSaveClicked(onDone) },
            enabled = viewModel.hasChanged && !viewModel.isSaving,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (viewModel.isSaving) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp
                )
            } else {
                Text("Save Goal")
            }
        }
    }
}