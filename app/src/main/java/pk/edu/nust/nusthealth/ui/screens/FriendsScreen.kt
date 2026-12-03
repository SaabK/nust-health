package pk.edu.nust.nusthealth.ui.screens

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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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

    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        item {
            Card(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Your Friend Code", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        myFriendCode,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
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
                Text(
                    "No friends yet. Add one above!",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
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