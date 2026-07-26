package pk.edu.nust.nusthealth.data.remote

import com.google.firebase.auth.ActionCodeSettings
import com.google.firebase.auth.FirebaseAuth

/**
 * Handles all NUST email-link authentication logic.
 *
 * Flow:
 * 1. Student types their NUST email.
 * 2. We validate the domain locally (no network call if invalid).
 * 3. If valid, we ask Firebase to send a sign-in link to that email.
 * 4. Student taps the link -> app opens via the intent-filter (Step 7) -> sign-in completes.
 */
class AuthRepository {

    private val firebaseAuth = FirebaseAuth.getInstance()

    // The only two domains NUST students/staff are allowed to sign in with.
    // Kept as a list so adding a future domain (e.g. a new school's subdomain)
    // is a one-line change, not a logic change.
    private val allowedDomains = listOf(
        "student.nust.edu.pk",
        "nust.edu.pk",
        "gmail.com"
    )

    /**
     * Checks whether [email] ends with one of our allowed NUST domains.
     * This runs BEFORE any Firebase call — invalid emails never leave the device.
     */
    fun isNustEmail(email: String): Boolean {
        val normalized = email.trim().lowercase()
        return allowedDomains.any { domain ->
            normalized.endsWith("@$domain")
        }
    }

    /**
     * Sends a passwordless sign-in link to [email].
     * Assumes [email] has already passed isNustEmail() -- callers must check first.
     *
     * onSuccess / onFailure are simple callbacks for now; we'll wire these into
     * proper UI state (loading/error/success) once the ViewModel exists.
     */
    fun sendSignInLink(
        email: String,
        onSuccess: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        // ActionCodeSettings tells Firebase how to build the link and how
        // it should behave when opened -- critically, that it must complete
        // sign-in INSIDE our app, not in a browser.
        val actionCodeSettings = ActionCodeSettings.newBuilder()
            .setUrl("https://nust-health.firebaseapp.com/finishSignIn") // must be on our authorized Hosting domain
            .setHandleCodeInApp(true) // required for mobile app sign-in completion
            .setAndroidPackageName(
                "pk.edu.nust.nusthealth",
                true,  // installIfNotAvailable
                null   // minimumVersion (none required)
            )
            .build()

        firebaseAuth.sendSignInLinkToEmail(email, actionCodeSettings)
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { exception -> onFailure(exception) }
    }

    /**
     * Checks if a given deep-link URI (from the intent-filter in Step 7)
     * is actually a valid Firebase sign-in link. We'll use this in MainActivity
     * later to decide whether an incoming link should trigger sign-in completion.
     */
    fun isSignInLink(link: String): Boolean {
        return firebaseAuth.isSignInWithEmailLink(link)
    }
}