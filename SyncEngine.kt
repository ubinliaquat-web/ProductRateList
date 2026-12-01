package com.productratelist.sync

import android.content.Context
import com.productratelist.data.AppDatabase
import com.productratelist.drive.DriveBackup
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SyncEngine(context: Context) {
    private val appContext = context.applicationContext
    private val dao = AppDatabase.get(appContext).productDao()
    private val drive = DriveBackup(appContext)
    private val prefs = appContext.getSharedPreferences("sync", Context.MODE_PRIVATE)

    fun lastSync(): Long = prefs.getLong("last", 0L)
    private fun stamp() = prefs.edit().putLong("last", System.currentTimeMillis()).apply()

    /** Two-way merge: the newest version of each product wins (deletions included). */
    suspend fun sync(email: String) = withContext(Dispatchers.IO) {
        val remote = drive.download(email).orEmpty()
        val merged = (dao.all() + remote)
            .groupBy { it.id }
            .map { (_, versions) -> versions.maxBy { it.updatedAt } }
        dao.upsertAll(merged)
        drive.upload(email, merged)
        stamp()
    }

    /** Overwrite Drive with what is on this phone. */
    suspend fun backup(email: String) = withContext(Dispatchers.IO) {
        drive.upload(email, dao.all())
        stamp()
    }

    /** Overwrite this phone with the Drive backup. False if no backup exists. */
    suspend fun restore(email: String): Boolean = withContext(Dispatchers.IO) {
        val remote = drive.download(email) ?: return@withContext false
        dao.replaceAll(remote)
        stamp()
        true
    }
}
