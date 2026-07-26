package pk.edu.nust.nusthealth.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.viewmodel.compose.viewModel
import pk.edu.nust.nusthealth.viewmodel.HealthConnectStatus
import pk.edu.nust.nusthealth.viewmodel.HealthConnectViewModel
import pk.edu.nust.nusthealth.data.health.HealthConnectRepository

@Composable
fun HealthConnectCheckScreen(
    onReady: @Composable () -> Unit,
    viewModel: HealthConnectViewModel = viewModel()
) {
    val context = LocalContext.current

    // Health Connect provides its own Activity Result contract for
    // requesting permissions -- this launcher opens Health Connect's
    // dedicated permission UI and reports back which permissions were granted.
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = PermissionController.createRequestPermissionResultContract()
    ) { grantedPermissions ->
        android.util.Log.d("NUSTHealth", "Permission result received: $grantedPermissions")
        viewModel.onPermissionResultReceived()
    }

    when (viewModel.status) {
        HealthConnectStatus.CHECKING -> {
            Box(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        }

        HealthConnectStatus.NOT_INSTALLED -> {
            Box(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Health Connect Required",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "NUST Health needs the Health Connect app to read your step count. Please install or update it to continue.",
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(onClick = {
                        val uri = Uri.parse("market://details?id=com.google.android.apps.healthdata")
                        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                    }) {
                        Text("Install Health Connect")
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    TextButton(onClick = { viewModel.checkAvailability() }) {
                        Text("I've installed it — check again")
                    }
                }
            }
        }

        HealthConnectStatus.NEEDS_PERMISSION -> {
            Box(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "One More Step",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "NUST Health needs permission to read your daily step count.",
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(24.dp))
//                    Button(onClick = {
//                        permissionLauncher.launch(HealthConnectRepository.PERMISSIONS)
//                    }) {
//                        Text("Grant Permission")
//                    }
                    Button(onClick = {
                        android.util.Log.d("NUSTHealth", "Grant Permission tapped, launching with permissions: ${HealthConnectRepository.PERMISSIONS}")
                        permissionLauncher.launch(HealthConnectRepository.PERMISSIONS)
                    }) {
                        Text("Grant Permission")
                    }
                }
            }
        }

        HealthConnectStatus.READY -> {
            onReady()
        }
    }
}