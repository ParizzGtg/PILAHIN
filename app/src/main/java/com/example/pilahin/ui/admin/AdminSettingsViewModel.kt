package com.example.pilahin.ui.admin

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.pilahin.data.AdminNotification
import com.example.pilahin.data.AdminRepository
import com.example.pilahin.data.SessionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Data akun admin yang ditampilkan di Pengaturan. */
data class AdminAccount(
    val name: String,
    val username: String,
    val email: String,
    val phone: String,
    val photoUrl: String?,
    val viaGoogle: Boolean
)

data class AdminSettingsState(
    val account: AdminAccount,
    val notifications: List<AdminNotification> = emptyList(),
    val lastSeenMillis: Long = 0L,
    val loading: Boolean = true,
    val error: String? = null
) {
    /** Jumlah notifikasi yang lebih baru dari terakhir dilihat. */
    val unread: Int get() = notifications.count { it.timeMillis > lastSeenMillis }
}

/** Halaman Pengaturan admin: akun sendiri + notifikasi. */
class AdminSettingsViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = AdminRepository(app)
    private val session = SessionManager(app)

    private val _state = MutableStateFlow(
        AdminSettingsState(account = accountFromSession(), lastSeenMillis = repo.lastSeenMillis)
    )
    val state: StateFlow<AdminSettingsState> = _state.asStateFlow()

    init {
        muat()
    }

    fun muat() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            // Data akun terbaru dari server (kalau gagal, tetap pakai data di HP)
            repo.me().onSuccess { _state.update { it.copy(account = accountFromSession()) } }
            repo.notifications()
                .onSuccess { list -> _state.update { it.copy(notifications = list, loading = false) } }
                .onFailure { e ->
                    _state.update { it.copy(loading = false, error = e.message ?: "Gagal memuat notifikasi") }
                }
        }
    }

    /** Tandai semua notifikasi sudah dibaca. */
    fun tandaiDibaca() {
        val terbaru = _state.value.notifications.maxOfOrNull { it.timeMillis } ?: System.currentTimeMillis()
        repo.lastSeenMillis = terbaru
        _state.update { it.copy(lastSeenMillis = terbaru) }
    }

    private fun accountFromSession() = AdminAccount(
        name = session.name,
        username = session.username,
        email = session.email,
        phone = session.phone,
        photoUrl = session.photoPath,
        viaGoogle = session.loginViaGoogle
    )
}
