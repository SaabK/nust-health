package pk.edu.nust.nusthealth.work

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

object StepSyncScheduler {

    private const val PERIODIC_NAME = "step_sync"
    private const val ONE_TIME_NAME = "step_sync_now"

    private val needsNetwork = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

    /**
     * Makes sure the repeating job exists. KEEP means calling this on every
     * app start is harmless: an existing schedule is left alone.
     */
    fun schedule(context: Context) {
        val request = PeriodicWorkRequestBuilder<StepSyncWorker>(6, TimeUnit.HOURS)
            .setConstraints(needsNetwork)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10, TimeUnit.MINUTES)
            .build()

        WorkManager.getInstance(context.applicationContext)
            .enqueueUniquePeriodicWork(PERIODIC_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    /** Runs one sync as soon as possible. Used by the Sync now button. */
    fun syncNow(context: Context) {
        val request = OneTimeWorkRequestBuilder<StepSyncWorker>()
            .setConstraints(needsNetwork)
            .build()

        WorkManager.getInstance(context.applicationContext)
            .enqueueUniqueWork(ONE_TIME_NAME, androidx.work.ExistingWorkPolicy.REPLACE, request)
    }
}