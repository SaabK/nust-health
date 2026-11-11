package pk.edu.nust.nusthealth

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.google.firebase.auth.FirebaseAuth
import pk.edu.nust.nusthealth.data.remote.UserRepository
import pk.edu.nust.nusthealth.ui.screens.DisplayNameScreen
import pk.edu.nust.nusthealth.ui.screens.HealthConnectCheckScreen
import pk.edu.nust.nusthealth.ui.screens.MainScreen
import pk.edu.nust.nusthealth.ui.screens.SignInScreen
import pk.edu.nust.nusthealth.ui.theme.NUSTHealthTheme
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen

class MainActivity : ComponentActivity() {

    private val firebaseAuth = FirebaseAuth.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        pk.edu.nust.nusthealth.util.NotificationHelper.createNotificationChannel(this)
        enableEdgeToEdge()

        setContent {
            NUSTHealthTheme {
                Surface(modifier = Modifier.fillMaxSize()) {



                    // Tracks whether we've confirmed a signed-in user.
                    // Starts by checking if Firebase already remembers a session.
                    var isSignedIn by remember {
                        mutableStateOf(firebaseAuth.currentUser != null)
                    }

                    val notificationPermissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
                        contract = androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
                    ) { /* result ignored -- if denied, notifications just silently won't show, no crash */ }

                    LaunchedEffect(Unit) {
                        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                            notificationPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }

                    // Handles the case where the app was opened FRESH via the
                    // email sign-in link (not already running).
                    completeSignInIfNeeded(intent, onSuccess = { isSignedIn = true })

                    if (isSignedIn) {
                        // hasProfile: null = still checking, false = needs to
                        // set up name/department, true = ready to proceed.
                        var hasProfile by remember { mutableStateOf<Boolean?>(null) }

                        // Re-check every time isSignedIn flips true (covers both
                        // fresh sign-in and returning-session cases).
                        LaunchedEffect(isSignedIn) {
                            hasProfile = UserRepository().getUserProfile() != null
                        }

                        when (hasProfile) {
                            null -> CircularProgressIndicator()

                            false -> DisplayNameScreen(
                                onSaved = { hasProfile = true }
                            )

                            true -> HealthConnectCheckScreen(
                                onReady = {
                                    MainScreen(onSignedOut = { isSignedIn = false })
                                }
                            )
                        }
                    } else {
                        SignInScreen()
                    }
                }
            }
        }
    }

    // Handles the case where the app was ALREADY running in the background
    // and the link opens it again -- Android delivers this via onNewIntent
    // rather than a fresh onCreate.
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        completeSignInIfNeeded(intent, onSuccess = { /* recomposition handled by state above */ })
    }

    /**
     * Checks if [intent] contains a valid Firebase sign-in link, and if so,
     * completes the sign-in using the email saved locally when the link
     * was originally requested.
     */
    private fun completeSignInIfNeeded(intent: Intent?, onSuccess: () -> Unit) {
        val link = intent?.data?.toString() ?: return
        if (!firebaseAuth.isSignInWithEmailLink(link)) return

        val prefs = getSharedPreferences("auth_prefs", MODE_PRIVATE)
        val pendingEmail = prefs.getString("pending_sign_in_email", null) ?: return

        firebaseAuth.signInWithEmailLink(pendingEmail, link)
            .addOnSuccessListener {
                prefs.edit().remove("pending_sign_in_email").apply()
                onSuccess()
            }
            .addOnFailureListener { /* silently fail for now */ }
    }
}