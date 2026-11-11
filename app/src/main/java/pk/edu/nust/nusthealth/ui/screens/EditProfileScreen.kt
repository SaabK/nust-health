package pk.edu.nust.nusthealth.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import pk.edu.nust.nusthealth.ui.components.Avatar
import pk.edu.nust.nusthealth.viewmodel.EditProfileViewModel
import pk.edu.nust.nusthealth.viewmodel.MAX_BIO_LENGTH

@Composable
fun EditProfileScreen(
    onDone: () -> Unit,
    viewModel: EditProfileViewModel = viewModel()
) {
    // Android's system photo picker: no storage permission needed.
    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.onPhotoPicked(uri)
    }

    if (viewModel.isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.Center) {
            Avatar(photoBytes = viewModel.photoBytes, name = viewModel.displayName, size = 120.dp)
            if (viewModel.isProcessingPhoto) CircularProgressIndicator()
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text(viewModel.displayName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

        Spacer(modifier = Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(
                onClick = {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                enabled = !viewModel.isProcessingPhoto
            ) {
                Text(if (viewModel.photoBytes == null) "Choose Photo" else "Change Photo")
            }
            if (viewModel.photoBytes != null) {
                TextButton(onClick = viewModel::onRemovePhoto) { Text("Remove") }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        OutlinedTextField(
            value = viewModel.bio,
            onValueChange = viewModel::onBioChanged,
            label = { Text("Short bio") },
            placeholder = { Text("e.g. Evening walker. Chasing the podium.") },
            supportingText = { Text("${viewModel.bio.length}/$MAX_BIO_LENGTH") },
            minLines = 2,
            maxLines = 3,
            modifier = Modifier.fillMaxWidth()
        )

        if (viewModel.errorMessage != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                viewModel.errorMessage ?: "",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = { viewModel.onSaveClicked(onDone) },
            enabled = !viewModel.isSaving && !viewModel.isProcessingPhoto,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (viewModel.isSaving) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp
                )
            } else {
                Text("Save")
            }
        }
    }
}