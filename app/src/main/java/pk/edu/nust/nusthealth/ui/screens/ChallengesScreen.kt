package pk.edu.nust.nusthealth.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import pk.edu.nust.nusthealth.model.Challenge
import pk.edu.nust.nusthealth.util.NumberFormatter
import pk.edu.nust.nusthealth.viewmodel.ChallengesViewModel
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@Composable
fun ChallengesScreen(
    viewModel: ChallengesViewModel = viewModel()
) {
    when {
        viewModel.isLoading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }

        viewModel.errorMessage != null -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(viewModel.errorMessage ?: "", color = MaterialTheme.colorScheme.error)
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = { viewModel.load() }) { Text("Try Again") }
                }
            }
        }

        viewModel.challenges.isEmpty() -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No active challenges right now — check back soon!")
            }
        }

        else -> {
            LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                items(viewModel.challenges) { challenge ->
                    ChallengeCard(challenge)
                }
            }
        }
    }
}

@Composable
private fun ChallengeCard(challenge: Challenge) {
    val daysRemaining = try {
        val end = LocalDate.parse(challenge.endDate)
        val today = LocalDate.now()
        ChronoUnit.DAYS.between(today, end).coerceAtLeast(0)
    } catch (e: Exception) {
        0L
    }

    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(challenge.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (challenge.isComplete) {
                    Text("🎉 Complete!", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                challenge.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))

            LinearProgressIndicator(
                progress = { challenge.progressFraction },
                modifier = Modifier.fillMaxWidth().height(8.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "${NumberFormatter.formatWithCommas(challenge.currentProgress)} / ${NumberFormatter.formatWithCommas(challenge.targetSteps)} steps",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    if (daysRemaining > 0) "$daysRemaining days left" else "Ends today",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    "🎁 ${challenge.reward}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}