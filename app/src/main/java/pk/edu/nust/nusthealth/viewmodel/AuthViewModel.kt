package pk.edu.nust.nusthealth.viewmodel

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import pk.edu.nust.nusthealth.data.remote.AuthRepository
import androidx.core.content.edit

/**
 * Holds all UI state for the sign-in screen and mediates between
 * the Composable UI and AuthRepository (which talks to Firebase).
 *
 * Extends AndroidViewModel (not plain ViewModel) so we get safe access
 * to the Application context for SharedPreferences -- this never leaks,
 * because Application outlives every Activity/ViewModel.
 */
class AuthViewModel(application: Application) : AndroidViewModel(application) {

    private val authRepository = AuthRepository()

    // What the student has typed into the email field.
    var email by mutableStateOf("")
        private set

    // True while we're waiting on Firebase's sendSignInLink call.
    var isLoading by mutableStateOf(false)
        private set

    // Null = no error. Non-null = show this message to the student.
    var errorMessage by mutableStateOf<String?>(null)
        private set

    // True once the link has been successfully sent -- UI switches to
    // a "check your inbox" message.
    var linkSent by mutableStateOf(false)
        private set

    /** Called on every keystroke in the email field. */
    fun onEmailChanged(newEmail: String) {
        email = newEmail
        errorMessage = null // clear old errors as soon as the user starts fixing it
    }

    /** Called when the student taps "Send Sign-In Link". */
    fun onSendLinkClicked() {
        if (!authRepository.isNustEmail(email)) {
            errorMessage = "Please use an allowed email domain"
            return
        }

        // Save the email locally so MainActivity can retrieve it when the
        // sign-in link is tapped (Firebase requires it to complete sign-in).
        // Uses the Application context -- safe, no leak.
        getApplication<Application>()
            .getSharedPreferences("auth_prefs", Context.MODE_PRIVATE)
            .edit {
                putString("pending_sign_in_email", email)
            }

        isLoading = true
        errorMessage = null

        authRepository.sendSignInLink(
            email = email,
            onSuccess = {
                isLoading = false
                linkSent = true
            },
            onFailure = { exception ->
                isLoading = false
                errorMessage = exception.localizedMessage ?: "Something went wrong. Please try again."
            }
        )
    }
}