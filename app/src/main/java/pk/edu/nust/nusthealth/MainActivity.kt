package pk.edu.nust.nusthealth

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull
import pk.edu.nust.nusthealth.data.remote.UserRepository
import pk.edu.nust.nusthealth.ui.screens.DisplayNameScreen
import pk.edu.nust.nusthealth.ui.screens.HealthConnectCheckScreen
import pk.edu.nust.nusthealth.ui.screens.MainScreen
import pk.edu.nust.nusthealth.ui.screens.SignInScreen
import pk.edu.nust.nusthealth.ui.theme.NUSTHealthTheme
import pk.edu.nust.nusthealth.util.FirestoreNetworkMonitor
import pk.edu.nust.nusthealth.util.NotificationHelper
import pk.edu.nust.nusthealth.work.StepSyncScheduler
import pk.edu.nust.nusthealth.work.MotivationScheduler

class MainActivity : ComponentActivity() {

    private val firebaseAuth = FirebaseAuth.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Before anything reads from Firestore, so offline reads answer instantly.
        FirestoreNetworkMonitor.start(this)

        NotificationHelper.createNotificationChannel(this)
        MotivationScheduler.schedule(this)

        // Makes sure the repeating background sync exists. Safe to call every launch.
        StepSyncScheduler.schedule(this)

        setContent {
            NUSTHealthTheme {
                Surface(modifier = Modifier.fillMaxSize()) {

                    // Tracks whether we've confirmed a signed-in user.
                    // Starts by checking if Firebase already remembers a session.
                    var isSignedIn by remember {
                        mutableStateOf(firebaseAuth.currentUser != null)
                    }

                    val notificationPermissionLauncher = rememberLauncherForActivityResult(
                        ActivityResultContracts.RequestPermission()
                    ) { /* result ignored: if denied, notifications simply don't show */ }

                    LaunchedEffect(Unit) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }

                    if (isSignedIn) {
                        // hasProfile: null = still checking, false = needs to set up
                        // name/height/weight, true = ready to proceed.
                        var hasProfile by remember { mutableStateOf<Boolean?>(null) }
                        var profileCheckFailed by remember { mutableStateOf(false) }
                        var checkKey by remember { mutableStateOf(0) }

                        // Re-check on sign-in and whenever Try Again is tapped.
                        LaunchedEffect(isSignedIn, checkKey) {
                            profileCheckFailed = false
                            try {
                                // Gives up after 15 seconds instead of spinning forever.
                                // The result is Boolean? so null can only mean "timed out".
                                val exists = withTimeoutOrNull(15_000L) {
                                    UserRepository().getUserProfile() != null
                                }
                                if (exists == null) {
                                    profileCheckFailed = true
                                } else {
                                    hasProfile = exists
                                }
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                // We couldn't reach the server and have nothing saved.
                                // Never treat this as "no profile": that would send an
                                // existing student back through setup.
                                profileCheckFailed = true
                            }
                        }

                        when {
                            profileCheckFailed -> {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            "Couldn't reach the server. Check your connection and try again.",
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(horizontal = 32.dp)
                                        )
                                        Spacer(modifier = Modifier.height(16.dp))
                                        Button(onClick = { checkKey++ }) { Text("Try Again") }
                                    }
                                }
                            }

                            hasProfile == null -> {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator()
                                }
                            }

                            hasProfile == false -> {
                                DisplayNameScreen(onSaved = { hasProfile = true })
                            }

                            else -> {
                                HealthConnectCheckScreen(
                                    onReady = {
                                        MainScreen(onSignedOut = { isSignedIn = false })
                                    }
                                )
                            }
                        }
                    } else {
                        SignInScreen(onSignedIn = { isSignedIn = true })
                    }
                }
            }
        }
    }
}