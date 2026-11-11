package pk.edu.nust.nusthealth.viewmodel

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import pk.edu.nust.nusthealth.data.remote.ProfileRepository
import pk.edu.nust.nusthealth.data.remote.ThumbnailRepository
import pk.edu.nust.nusthealth.util.ImageCompressor

const val MAX_BIO_LENGTH = 100

class EditProfileViewModel(application: Application) : AndroidViewModel(application) {

    private val profileRepository = ProfileRepository(application)
    private val thumbnailRepository = ThumbnailRepository.get(application)

    var displayName by mutableStateOf("")
        private set

    var bio by mutableStateOf("")
        private set

    // What the screen shows: the saved photo, or a newly picked one.
    var photoBytes by mutableStateOf<ByteArray?>(null)
        private set

    var isLoading by mutableStateOf(true)
        private set

    var isProcessingPhoto by mutableStateOf(false)
        private set

    var isSaving by mutableStateOf(false)
        private set

    var errorMessage by mutableStateOf<String?>(null)
        private set

    // Tracks what actually changed, so Save only uploads what's needed.
    private var photoChanged = false
    private var photoRemoved = false

    init {
        viewModelScope.launch {
            val profile = try { profileRepository.getMyPublicProfile() } catch (e: Exception) { null }
            displayName = profile?.displayName ?: ""
            bio = profile?.bio ?: ""
            photoBytes = profile?.photo
            isLoading = false
        }
    }

    fun onBioChanged(newBio: String) {
        if (newBio.length <= MAX_BIO_LENGTH) {
            bio = newBio.replace("\n", " ") // single-paragraph bios only
        }
        errorMessage = null
    }

    fun onPhotoPicked(uri: Uri) {
        isProcessingPhoto = true
        errorMessage = null
        viewModelScope.launch {
            // Decoding and compressing happen off the main thread.
            val bytes = withContext(Dispatchers.Default) {
                try { ImageCompressor.compressToAvatar(getApplication(), uri) } catch (e: Exception) { null }
            }
            if (bytes == null) {
                errorMessage = "Couldn't read that image. Try a different photo."
            } else {
                photoBytes = bytes
                photoChanged = true
                photoRemoved = false
            }
            isProcessingPhoto = false
        }
    }

    fun onRemovePhoto() {
        photoBytes = null
        photoChanged = false
        photoRemoved = true
    }

    fun onSaveClicked(onSuccess: () -> Unit) {
        isSaving = true
        errorMessage = null
        viewModelScope.launch {
            try {
                profileRepository.saveBioAndPhoto(
                    bio = bio.trim(),
                    newPhoto = if (photoChanged) photoBytes else null,
                    removePhoto = photoRemoved
                )

                // Best effort: the small copy used in lists. A failure here must
                // not report the (already successful) profile save as failed.
                try {
                    val current = photoBytes
                    if (photoRemoved) {
                        thumbnailRepository.deleteMyThumbnail()
                    } else if (current != null) {
                        thumbnailRepository.saveMyThumbnail(current)
                    }
                } catch (e: Exception) {
                    // Retried automatically at the next save.
                }

                onSuccess()
            } catch (e: Exception) {
                errorMessage = "Couldn't save. Check your connection, and reopen the app once if it keeps failing."
            } finally {
                isSaving = false
            }
        }
    }
}