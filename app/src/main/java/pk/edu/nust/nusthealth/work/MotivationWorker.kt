package pk.edu.nust.nusthealth.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import kotlinx.coroutines.CancellationException
import pk.edu.nust.nusthealth.util.MotivationNotifier

/** Runs once a day. Whether a reminder actually goes out is decided inside MotivationNotifier. */
class MotivationWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        try {
            MotivationNotifier.maybeSend(applicationContext)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // A missed reminder isn't worth retrying; tomorrow's run tries again.
        }
        return Result.success()
    }
}