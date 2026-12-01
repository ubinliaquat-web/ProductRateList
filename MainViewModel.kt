package com.productratelist.ui

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.common.api.ApiException
import com.google.api.client.googleapis.extensions.android.gms.auth.UserRecoverableAuthIOException
import com.productratelist.auth.AuthManager
import com.productratelist.data.AppDatabase
import com.productratelist.data.Product
import com.productratelist.sync.SyncEngine
import com.productratelist.sync.SyncManager
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.io.IOException

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val dao = AppDatabase.get(app).productDao()
    private val auth = AuthManager(app)
    private val engine = SyncEngine(app)

    val query = MutableStateFlow("")

    @OptIn(ExperimentalCoroutinesApi::class)
    val products: StateFlow<List<Product>> = query
        .flatMapLatest { dao.search("%${it.trim()}%") }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val totalCount: StateFlow<Int> =
        dao.count().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val email = MutableStateFlow(auth.currentAccount()?.email)
    val busy = MutableStateFlow(false)
    val lastSync = MutableStateFlow(engine.lastSync())
    val messages = MutableSharedFlow<String>(extraBufferCapacity = 8)

    init {
        if (email.value != null) SyncManager.enqueue(app)
    }

    // ---------- products (always local first, so the app works offline) ----------
    fun save(p: Product) = viewModelScope.launch {
        dao.upsert(p.copy(updatedAt = System.currentTimeMillis()))
        autoSync()
    }

    fun delete(p: Product) = viewModelScope.launch {
        dao.softDelete(p.id, System.currentTimeMillis())
        autoSync()
    }

    private fun autoSync() {
        if (email.value != null) SyncManager.enqueue(getApplication())
    }

    // ---------- Google account ----------
    fun signInIntent(): Intent = auth.client.signInIntent

    fun onSignInResult(data: Intent?) {
        viewModelScope.launch {
            try {
                val account = GoogleSignIn.getSignedInAccountFromIntent(data).await()
                email.value = account.email
                messages.tryEmit("Signed in as ${account.email}")
                syncNow()
            } catch (e: ApiException) {
                messages.tryEmit("Sign-in cancelled or failed (code ${e.statusCode})")
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            try { auth.client.signOut().await() } catch (_: Exception) {}
            email.value = null
            SyncManager.cancel(getApplication())
            messages.tryEmit("Signed out. Your data stays on this phone.")
        }
    }

    // ---------- Drive ----------
    private fun withDrive(okMessage: String, block: suspend (String) -> Boolean) {
        val mail = email.value ?: return
        viewModelScope.launch {
            busy.value = true
            try {
                val ok = block(mail)
                lastSync.value = engine.lastSync()
                messages.tryEmit(if (ok) okMessage else "No backup found on Google Drive yet")
            } catch (e: UserRecoverableAuthIOException) {
                messages.tryEmit("Drive permission needed. Sign out and sign in again.")
            } catch (e: IOException) {
                messages.tryEmit("No internet. Your data is safe here and will sync later.")
            } catch (e: Exception) {
                messages.tryEmit("Drive error: ${e.message}")
            }
            busy.value = false
        }
    }

    fun syncNow() = withDrive("Synced with Google Drive") { engine.sync(it); true }
    fun backupNow() = withDrive("Backup saved to Google Drive") { engine.backup(it); true }
    fun restore() = withDrive("Restored from Google Drive") { engine.restore(it) }
}
