package com.productratelist.sync

import android.content.Context
import androidx.work.*
import com.productratelist.auth.AuthManager
import java.io.IOException
import java.util.concurrent.TimeUnit

class SyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val email = AuthManager(applicationContext).currentAccount()?.email
            ?: return Result.success() // not signed in: nothing to sync
        return try {
            SyncEngine(applicationContext).sync(email)
            Result.success()
        } catch (e: IOException) {
            Result.retry()
        } catch (e: Exception) {
            Result.failure()
        }
    }
}

object SyncManager {
    private val needsInternet = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

    /** Runs as soon as internet is available. */
    fun enqueue(context: Context) {
        val req = OneTimeWorkRequestBuilder<SyncWorker>().setConstraints(needsInternet).build()
        WorkManager.getInstance(context)
            .enqueueUniqueWork("sync_now", ExistingWorkPolicy.REPLACE, req)
    }

    fun schedulePeriodic(context: Context) {
        val req = PeriodicWorkRequestBuilder<SyncWorker>(12, TimeUnit.HOURS)
            .setConstraints(needsInternet).build()
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork("sync_periodic", ExistingPeriodicWorkPolicy.KEEP, req)
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork("sync_now")
    }
}
