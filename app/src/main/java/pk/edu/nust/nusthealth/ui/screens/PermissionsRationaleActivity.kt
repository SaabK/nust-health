package pk.edu.nust.nusthealth.ui.screens

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import pk.edu.nust.nusthealth.ui.theme.NUSTHealthTheme

/**
 * Health Connect REQUIRES apps to provide this: a screen explaining why
 * we request health permissions. Shown when a student taps "privacy policy"
 * on Health Connect's own permission screen. Without this Activity declared
 * in the Manifest, Health Connect silently refuses to show the permission
 * dialog at all.
 */
class PermissionsRationaleActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            NUSTHealthTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    Column(modifier = Modifier.fillMaxSize().padding(24.dp)) {
                        Text(
                            "NUST Health reads your daily step count from Health Connect solely to display it on your dashboard and leaderboards. We do not share this data with third parties.",
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            }
        }
    }
}