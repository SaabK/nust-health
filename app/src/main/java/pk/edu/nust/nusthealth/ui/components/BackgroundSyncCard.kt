package pk.edu.nust.nusthealth.ui.components

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.PermissionController
import pk.edu.nust.nusthealth.data.health.HealthConnectRepository
import pk.edu.nust.nusthealth.util.safely
import pk.edu.nust.nusthealth.work.StepSyncScheduler

private enum class SyncCardState { CHECKING, UNAVAILABLE, OFF, ON }

/**
 * Profile card for the optional background-sync permission. Steps only count
 * on the leaderboard once they reach the server, so this is what keeps a
 * student's numbers current even when they don't open the app.
 */
@Composable
fun BackgroundSyncCard() {
    val context = LocalContext.current
    val repository = remember { HealthConnectRepository(context.applicationContext) }

    var state by remember { mutableStateOf(SyncCardState.CHECKING) }
    var refreshKey by remember { mutableStateOf(0) }
    var requestFailed by remember { mutableStateOf(false) }
    var syncRequested by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        PermissionController.createRequestPermissionResultContract()
    ) { granted ->
        requestFailed = !granted.contains(HealthConnectRepository.BACKGROUND_PERMISSION)
        refreshKey++
    }

    LaunchedEffect(refreshKey) {
        state = when {
            !repository.isAvailable() -> SyncCardState.UNAVAILABLE
            safely { repository.hasBackgroundPermission() } == true -> SyncCardState.ON
            else -> SyncCardState.OFF
        }
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Automatic Sync", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                when (state) {
                    SyncCardState.ON -> Text(
                        "On",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    SyncCardState.OFF -> Text(
                        "Off",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    else -> {}
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                "Your steps only count on the leaderboard once they reach our servers. " +
                        "Turn this on and the app syncs them in the background, even if you " +
                        "don't open it, so you're never left out of the weekly league.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))

            when (state) {
                SyncCardState.CHECKING -> {}

                SyncCardState.UNAVAILABLE -> Text(
                    "Health Connect isn't available on this phone.",
                    style = MaterialTheme.typography.bodySmall
                )

                SyncCardState.OFF -> {
                    Button(
                        onClick = {
                            permissionLauncher.launch(setOf(HealthConnectRepository.BACKGROUND_PERMISSION))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Turn On") }

                    if (requestFailed) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Couldn't turn it on. Update Health Connect in the Play Store, or open " +
                                    "Health Connect settings and allow NUST Health to run in the background.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }

                SyncCardState.ON -> {
                    OutlinedButton(
                        onClick = {
                            StepSyncScheduler.syncNow(context)
                            syncRequested = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Sync now") }

                    if (syncRequested) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "Sync started. It finishes in a few seconds.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            if (state == SyncCardState.ON || state == SyncCardState.OFF) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    "Tip: some phones (Samsung especially) pause apps you don't open. In App " +
                            "settings, set Battery to Unrestricted, or Automatic Sync may not run.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(onClick = {
                    context.startActivity(
                        Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", context.packageName, null)
                        )
                    )
                }) { Text("Open app settings") }
            }
        }
    }
}