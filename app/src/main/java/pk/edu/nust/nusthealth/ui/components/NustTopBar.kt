package pk.edu.nust.nusthealth.ui.components

import androidx.compose.foundation.layout.RowScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.People
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import pk.edu.nust.nusthealth.ui.theme.NUSTHealthTheme

/**
 * The one top bar used on every screen.
 *
 * @param onBack pass a lambda to show a back arrow (detail screens), or null to hide it (main tabs).
 * @param scrollBehavior lets the bar change colour slightly when the content under it is scrolled.
 * @param actions icons shown on the right, e.g. the Friends button on Home.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NustTopBar(
    title: String,
    onBack: (() -> Unit)?,
    scrollBehavior: TopAppBarScrollBehavior? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    TopAppBar(
        title = {
            Text(
                text = title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontWeight = FontWeight.SemiBold
            )
        },
        navigationIcon = {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            }
        },
        actions = actions,
        scrollBehavior = scrollBehavior,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surface,
            scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer
        )
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Preview(name = "Tab screen", showBackground = true)
@Composable
private fun NustTopBarTabPreview() {
    NUSTHealthTheme {
        NustTopBar(title = "Home", onBack = null, actions = {
            IconButton(onClick = {}) { Icon(Icons.Filled.People, contentDescription = "Friends") }
        })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Preview(name = "Detail screen", showBackground = true)
@Composable
private fun NustTopBarDetailPreview() {
    NUSTHealthTheme {
        NustTopBar(title = "Weekly Report", onBack = {})
    }
}