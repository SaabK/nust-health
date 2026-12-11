package pk.edu.nust.nusthealth.ui.screens

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import pk.edu.nust.nusthealth.data.remote.UserRepository
import pk.edu.nust.nusthealth.data.remote.UserTag
import pk.edu.nust.nusthealth.model.FriendProfile
import pk.edu.nust.nusthealth.ui.components.Avatar
import pk.edu.nust.nusthealth.ui.components.NameWithTag
import pk.edu.nust.nusthealth.ui.components.rememberTags
import pk.edu.nust.nusthealth.ui.components.rememberThumbnails
import pk.edu.nust.nusthealth.util.NumberFormatter
import pk.edu.nust.nusthealth.util.safely
import pk.edu.nust.nusthealth.viewmodel.FriendsListViewModel
import pk.edu.nust.nusthealth.viewmodel.FriendsViewModel
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Share
import kotlinx.coroutines.launch
import pk.edu.nust.nusthealth.ui.components.EmptyState

@Composable
fun FriendsScreen(
    onStudentClick: (String) -> Unit,
    listViewModel: FriendsListViewModel = viewModel(),
    addViewModel: FriendsViewModel = viewModel()
) {
    var myFriendCode by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        myFriendCode = safely { UserRepository().getUserProfile() }?.friendCode ?: ""
    }

    val friendUids = listViewModel.friends.map { it.uid }
    val photos = rememberThumbnails(friendUids)
    val tags = rememberTags(friendUids)

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            item {
                Card(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Your Friend Code", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                myFriendCode.ifBlank { "…" },
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(myFriendCode))
                                    scope.launch { snackbarHostState.showSnackbar("Friend code copied") }
                                },
                                enabled = myFriendCode.isNotBlank()
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = "Copy friend code")
                            }
                            IconButton(
                                onClick = {
                                    val send = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "Add me on NUST Health! My friend code is $myFriendCode"
                                        )
                                    }
                                    context.startActivity(Intent.createChooser(send, "Share friend code"))
                                },
                                enabled = myFriendCode.isNotBlank()
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = "Share friend code")
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))

                        Text("Add a Friend", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = addViewModel.codeInput,
                            onValueChange = addViewModel::onCodeChanged,
                            label = { Text("Friend's code") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (addViewModel.message != null) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                addViewModel.message ?: "",
                                color = if (addViewModel.isError) MaterialTheme.colorScheme.error
                                else MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = {
                                addViewModel.onAddFriendClicked()
                                listViewModel.load() // refresh the list below after adding
                            },
                            enabled = !addViewModel.isAdding,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (addViewModel.isAdding) "Adding..." else "Add Friend")
                        }
                    }
                }
            }

            item {
                Text(
                    "Your Friends",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            if (listViewModel.isLoading) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            } else if (listViewModel.friends.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Filled.PersonAdd,
                        title = "No friends yet",
                        message = "Share your friend code above with classmates, or type in theirs to compare steps.",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                items(listViewModel.friends) { friend ->
                    FriendCard(
                        friend = friend,
                        photo = photos[friend.uid],
                        tag = tags[friend.uid],
                        onClick = { onStudentClick(friend.uid) }
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp)
        )
    }
}

@Composable
private fun FriendCard(friend: FriendProfile, photo: ByteArray?, tag: UserTag?, onClick: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Avatar(photoBytes = photo, name = friend.displayName, size = 48.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NameWithTag(
                        text = friend.displayName,
                        tag = tag,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        "Level ${friend.level}",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
                Text(
                    friend.department,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(
                        "Today: ${NumberFormatter.formatWithCommas(friend.todaySteps)}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        "Week: ${NumberFormatter.formatWithCommas(friend.weeklySteps)}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }
}