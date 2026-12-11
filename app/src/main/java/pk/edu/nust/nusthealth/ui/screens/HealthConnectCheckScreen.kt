package pk.edu.nust.nusthealth.ui.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.viewmodel.compose.viewModel
import pk.edu.nust.nusthealth.data.health.HealthConnectRepository
import pk.edu.nust.nusthealth.ui.components.CenteredScrollColumn
import pk.edu.nust.nusthealth.ui.components.LoadingState
import pk.edu.nust.nusthealth.viewmodel.HealthConnectStatus
import pk.edu.nust.nusthealth.viewmodel.HealthConnectViewModel

private const val HEALTH_CONNECT_PACKAGE = "com.google.android.apps.healthdata"

@Composable
fun HealthConnectCheckScreen(
    onReady: @Composable () -> Unit,
    viewModel: HealthConnectViewModel = viewModel()
) {
    val context = LocalContext.current

    // Health Connect's own permission screen. It reports back which permissions
    // were granted; the ViewModel then re-checks and moves on if all is well.
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = PermissionController.createRequestPermissionResultContract()
    ) {
        viewModel.onPermissionResultReceived()
    }

    when (viewModel.status) {
        HealthConnectStatus.CHECKING -> {
            LoadingState(Modifier.fillMaxSize())
        }

        HealthConnectStatus.NOT_INSTALLED -> {
            CenteredScrollColumn {
                StepHeader(
                    icon = Icons.Filled.Download,
                    title = "Install Health Connect",
                    message = "NUST Health reads your step count through Health Connect, Google's free " +
                            "health data app. Install or update it, then come back here."
                )
                Spacer(modifier = Modifier.height(32.dp))
                Button(
                    onClick = {
                        // Play Store app first; the web page if the Play Store isn't available.
                        try {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$HEALTH_CONNECT_PACKAGE"))
                            )
                        } catch (e: ActivityNotFoundException) {
                            context.startActivity(
                                Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse("https://play.google.com/store/apps/details?id=$HEALTH_CONNECT_PACKAGE")
                                )
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) {
                    Text("Install Health Connect", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(onClick = { viewModel.checkAvailability() }) {
                    Text("I've installed it, check again")
                }
            }
        }

        HealthConnectStatus.NEEDS_PERMISSION -> {
            CenteredScrollColumn {
                StepHeader(
                    icon = Icons.Filled.Favorite,
                    title = "One more step",
                    message = "Allow NUST Health to read your steps so it can track your goal and put you on the leaderboard."
                )
                Spacer(modifier = Modifier.height(24.dp))

                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(vertical = 8.dp)) {
                        PromiseRow(Icons.Filled.Visibility, "We only read step counts", "No heart rate, sleep, location or anything else.")
                        PromiseRow(Icons.Filled.Lock, "You stay in control", "Change this any time in Health Connect settings.")
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))
                Button(
                    onClick = { permissionLauncher.launch(HealthConnectRepository.PERMISSIONS) },
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) {
                    Text("Allow step access", style = MaterialTheme.typography.titleMedium)
                }
            }
        }

        HealthConnectStatus.READY -> {
            onReady()
        }
    }
}

@Composable
private fun StepHeader(icon: ImageVector, title: String, message: String) {
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.size(72.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(40.dp)
            )
        }
    }
    Spacer(modifier = Modifier.height(16.dp))
    Text(
        text = title,
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center
    )
    Spacer(modifier = Modifier.height(8.dp))
    Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
    )
}

@Composable
private fun PromiseRow(icon: ImageVector, title: String, subtitle: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.width(16.dp))
        Column {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}