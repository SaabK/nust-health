package pk.edu.nust.nusthealth.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CancellationException
import pk.edu.nust.nusthealth.data.health.HealthConnectRepository
import pk.edu.nust.nusthealth.data.remote.StepSyncRepository

/**
 * Runs every few hours, even when the app is closed. If anything it needs is
 * missing (signed out, no Health Connect, permission not granted) it quietly
 * does nothing, because that's a settings matter, not an error to retry.
 */
class StepSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        if (FirebaseAuth.getInstance().currentUser == null) return Result.success()

        val health = HealthConnectRepository(applicationContext)
        if (!health.isAvailable()) return Result.success()

        return try {
            if (!health.hasPermissions() || !health.hasBackgroundPermission()) {
                Result.success()
            } else {
                StepSyncRepository().syncRecentDaysAndWait(health)
                Result.success()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: SecurityException) {
            // Health Connect refused the background read. Nothing to retry.
            Result.success()
        } catch (e: Exception) {
            // Most likely no connection or a slow server. Try again a few times,
            // then wait for the next scheduled run.
            if (runAttemptCount < 3) Result.retry() else Result.success()
        }
    }
}