package com.example.pilahin.ui.admin

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.pilahin.data.AdminRepository
import com.example.pilahin.data.AdminUser
import com.example.pilahin.data.AdminUserInput
import com.example.pilahin.data.NasabahRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdminUsersState(
    val users: List<AdminUser> = emptyList(),
    val totalUser: Int = 0,
    val totalGoogle: Int = 0,
    val loading: Boolean = true,
    val error: String? = null,
    val saving: Boolean = false
)

/** Halaman Pengguna: lihat, tambah, ubah, dan hapus akun pengguna. */
class AdminUsersViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = AdminRepository(app)
    private val nasabahRepo = NasabahRepository(app)

    private val _state = MutableStateFlow(AdminUsersState())
    val state: StateFlow<AdminUsersState> = _state.asStateFlow()

    init {
        muat()
    }

    /** diam = true: muat ulang tanpa tanda loading (setelah simpan / hapus). */
    fun muat(diam: Boolean = false) {
        viewModelScope.launch {
            if (!diam) _state.update { it.copy(loading = true, error = null) }
            repo.users()
                .onSuccess { list ->
                    _state.update {
                        it.copy(
                            users = list.users,
                            totalUser = list.totalUser,
                            totalGoogle = list.totalGoogle,
                            loading = false,
                            error = null
                        )
                    }
                }
                .onFailure { e ->
                    _state.update { it.copy(loading = false, error = e.message ?: "Gagal memuat pengguna") }
                }
        }
    }

    /** id = null untuk tambah. onResult(null) = berhasil, onResult("pesan") = gagal. */
    fun simpan(id: Long?, input: AdminUserInput, onResult: (String?) -> Unit) {
        viewModelScope.launch {
            _state.update { it.copy(saving = true) }
            val hasil = if (id == null) repo.addUser(input) else repo.updateUser(id, input)
            _state.update { it.copy(saving = false) }
            hasil
                .onSuccess {
                    muat(diam = true)
                    onResult(null)
                }
                .onFailure { onResult(it.message ?: "Gagal menyimpan") }
        }
    }

    /** Tetapkan / cabut status nasabah Pusat secara manual (jenis = "UNIT" atau "BUKAN"). */
    fun ubahNasabah(id: Long, jenis: String, onResult: (String?) -> Unit) {
        viewModelScope.launch {
            _state.update { it.copy(saving = true) }
            val hasil = nasabahRepo.ubahJenis(id, jenis)
            _state.update { it.copy(saving = false) }
            hasil
                .onSuccess {
                    _state.update { s ->
                        s.copy(users = s.users.map { if (it.id == id) it.copy(jenisNasabah = jenis) else it })
                    }
                    onResult(null)
                }
                .onFailure { onResult(it.message ?: "Gagal mengubah status nasabah") }
        }
    }

    fun hapus(id: Long, onResult: (String?) -> Unit) {
        viewModelScope.launch {
            _state.update { it.copy(saving = true) }
            val hasil = repo.deleteUser(id)
            _state.update { it.copy(saving = false) }
            hasil
                .onSuccess {
                    _state.update { s -> s.copy(users = s.users.filterNot { it.id == id }) }
                    muat(diam = true)
                    onResult(null)
                }
                .onFailure { onResult(it.message ?: "Gagal menghapus") }
        }
    }
}
