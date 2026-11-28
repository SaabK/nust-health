package pk.edu.nust.nusthealth.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import com.google.firebase.firestore.FirebaseFirestore

/**
 * Tells Firestore when the phone has no network at all.
 *
 * While Firestore's network is disabled, every read is answered instantly
 * from the copy saved on the phone and every write is queued; both resume
 * normally when it's re-enabled. Without this, each read waits to find out
 * for itself that the server is unreachable, which made screens look frozen.
 *
 * Only "no network" counts as offline here. A connection that exists but
 * doesn't actually reach the internet is left to Firestore, because judging
 * that ourselves would wrongly cut off students on Wi-Fi networks (such as a
 * campus one) that block the checks Android uses to verify connectivity.
 */
object FirestoreNetworkMonitor {

    @Volatile
    private var started = false

    @Volatile
    private var offline: Boolean? = null

    /** Call once at app start. Safe to call again. */
    fun start(context: Context) {
        if (started) return
        started = true

        val manager = context.applicationContext
            .getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

        // Set the starting state right away. The callback below only reports
        // changes, and doesn't fire at all if there's no network when we start.
        apply(!hasNetwork(manager))

        manager.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                apply(!capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET))
            }

            override fun onLost(network: Network) {
                // If another network takes over, onCapabilitiesChanged fires again.
                apply(true)
            }
        })
    }

    private fun hasNetwork(manager: ConnectivityManager): Boolean {
        val network = manager.activeNetwork ?: return false
        val capabilities = manager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    @Synchronized
    private fun apply(isOffline: Boolean) {
        if (offline == isOffline) return
        offline = isOffline

        val firestore = FirebaseFirestore.getInstance()
        if (isOffline) firestore.disableNetwork() else firestore.enableNetwork()
    }
}