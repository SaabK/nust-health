package pk.edu.nust.nusthealth.data.remote

import android.content.Context
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

/** What happened when the student tried to sign in. */
sealed interface SignInResult {
    object Success : SignInResult
    /** The student closed the account chooser. Not an error. */
    object Cancelled : SignInResult
    class Error(val message: String) : SignInResult
}

class AuthRepository {

    private val firebaseAuth = FirebaseAuth.getInstance()

    /**
     * Shows Google's account chooser, then signs in to Firebase with the
     * chosen account. [activityContext] must be an Activity (Credential
     * Manager draws its sheet on top of it); [serverClientId] is the web
     * client ID from google-services.json.
     */
    suspend fun signInWithGoogle(activityContext: Context, serverClientId: String): SignInResult {
        return try {
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(GetSignInWithGoogleOption.Builder(serverClientId).build())
                .build()

            val response = CredentialManager.create(activityContext)
                .getCredential(activityContext, request)

            val credential = response.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleToken = GoogleIdTokenCredential.createFrom(credential.data)
                val firebaseCredential = GoogleAuthProvider.getCredential(googleToken.idToken, null)
                firebaseAuth.signInWithCredential(firebaseCredential).await()
                SignInResult.Success
            } else {
                Log.w(TAG, "Unexpected credential type: ${credential.type}")
                SignInResult.Error("Google sign-in didn't complete. Please try again.")
            }
        } catch (e: GetCredentialCancellationException) {
            SignInResult.Cancelled
        } catch (e: NoCredentialException) {
            // Also what Android reports when the SHA-1 or web client ID is
            // misconfigured, so the details go to Logcat for debugging.
            Log.w(TAG, "No credential available", e)
            SignInResult.Error(
                "Couldn't find a Google account to use. Make sure a Google account is added " +
                        "on this phone, then try again."
            )
        } catch (e: GetCredentialException) {
            Log.w(TAG, "Credential Manager failed", e)
            SignInResult.Error("Google sign-in didn't complete. Please try again.")
        } catch (e: CancellationException) {
            throw e // the screen was closed mid-sign-in; let that propagate
        } catch (e: FirebaseNetworkException) {
            SignInResult.Error("No internet connection. Check your connection and try again.")
        } catch (e: Exception) {
            Log.w(TAG, "Sign-in failed", e)
            SignInResult.Error("Sign-in failed. Please try again.")
        }
    }

    private companion object {
        const val TAG = "AuthRepository"
    }
}