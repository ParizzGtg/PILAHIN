package com.example.pilahin.ui.admin

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.pilahin.data.HargaInput
import com.example.pilahin.data.HargaSampah
import com.example.pilahin.data.HargaSampahRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HargaUiState(
    val items: List<HargaSampah> = emptyList(),
    val loading: Boolean = true,
    val error: String? = null,
    val diperbarui: String? = null,
    val saving: Boolean = false
)

class HargaSampahViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = HargaSampahRepository(app)

    private val _state = MutableStateFlow(HargaUiState())
    val state: StateFlow<HargaUiState> = _state.asStateFlow()

    init {
        muat()
    }

    /** diam = true: muat ulang di belakang layar tanpa tanda loading (setelah simpan/hapus). */
    fun muat(diam: Boolean = false) {
        viewModelScope.launch {
            if (!diam) _state.update { it.copy(loading = true, error = null) }
            repo.daftar()
                .onSuccess { (items, diperbarui) ->
                    _state.update { it.copy(items = items, diperbarui = diperbarui, loading = false) }
                }
                .onFailure { e ->
                    _state.update { it.copy(loading = false, error = e.message ?: "Gagal memuat harga") }
                }
        }
    }

    /** id = null untuk tambah baru. onResult(null) = berhasil, onResult("pesan") = gagal. */
    fun simpan(id: Long?, input: HargaInput, onResult: (String?) -> Unit) {
        viewModelScope.launch {
            _state.update { it.copy(saving = true) }
            val hasil = if (id == null) repo.tambah(input) else repo.ubah(id, input)
            _state.update { it.copy(saving = false) }
            hasil
                .onSuccess { item ->
                    _state.update { s ->
                        val lain = s.items.filterNot { it.id == item.id }
                        s.copy(items = lain + item, diperbarui = item.diubahPada ?: s.diperbarui)
                    }
                    muat(diam = true)  // nomor urut bisa bergeser, ambil ulang dari server
                    onResult(null)
                }
                .onFailure { onResult(it.message ?: "Gagal menyimpan") }
        }
    }

    fun hapus(id: Long, onResult: (String?) -> Unit) {
        viewModelScope.launch {
            _state.update { it.copy(saving = true) }
            val hasil = repo.hapus(id)
            _state.update { it.copy(saving = false) }
            hasil
                .onSuccess {
                    _state.update { s -> s.copy(items = s.items.filterNot { it.id == id }) }
                    muat(diam = true)  // nomor urut bisa bergeser, ambil ulang dari server
                    onResult(null)
                }
                .onFailure { onResult(it.message ?: "Gagal menghapus") }
        }
    }
}
