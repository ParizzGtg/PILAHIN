package com.example.pilahin.ui.scan

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.pilahin.data.ApiClassifierRepository
import com.example.pilahin.data.ApiException
import com.example.pilahin.data.ClassifierRepository
import com.example.pilahin.data.Detection
import com.example.pilahin.data.DetectionFrame
import com.example.pilahin.data.DetectionRepository
import com.example.pilahin.data.HistoryRepository
import com.example.pilahin.data.ScanResult
import com.example.pilahin.data.autoTarget
import com.example.pilahin.data.cropToDetection
import com.example.pilahin.data.matchPinned
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ScanUiState(
    val processing: Boolean = false,
    val current: ScanResult? = null,
    val saved: Boolean = false,
    val error: String? = null,
    val history: List<ScanResult> = emptyList()
)

class ScanViewModel(private val app: Application) : AndroidViewModel(app) {

    // Foto dikirim ke server, model AI PILAHIN yang menebak kategorinya
    private val classifier: ClassifierRepository = ApiClassifierRepository(app)
    private val detector = DetectionRepository(app)
    private val historyRepo = HistoryRepository(app)

    private val _state = MutableStateFlow(ScanUiState())
    val state: StateFlow<ScanUiState> = _state.asStateFlow()

    /** Hasil deteksi langsung dari kamera (kotak + label). */
    private val _frame = MutableStateFlow<DetectionFrame?>(null)
    val frame: StateFlow<DetectionFrame?> = _frame.asStateFlow()

    /** Objek yang sedang dianalisis (otomatis, atau dipilih pengguna lewat ketukan). */
    private val _target = MutableStateFlow<Detection?>(null)
    val target: StateFlow<Detection?> = _target.asStateFlow()

    /** Objek yang diketuk pengguna; dilacak antar frame sampai hilang dari kamera. */
    @Volatile private var pinned: Detection? = null

    @Volatile private var detecting = false
    @Volatile private var failures = 0
    @Volatile private var lastSent = 0L
    @Volatile private var lastGood = 0L

    init {
        viewModelScope.launch {
            val items = withContext(Dispatchers.IO) { historyRepo.getAll() }
            _state.update { it.copy(history = items) }
        }
    }

    /* ---------- Deteksi langsung ---------- */

    /** Dipanggil saat layar scan dibuka. */
    fun resetDetection() {
        failures = 0
        lastGood = 0L
        pinned = null
        _frame.value = null
        _target.value = null
    }

    /** Murah dicek dari thread kamera. Jeda melebar kalau server sering gagal, tapi tidak pernah berhenti. */
    fun wantsFrame(): Boolean {
        val interval = FRAME_INTERVAL_MS + minOf(failures, 5) * 700L
        return !detecting && !_state.value.processing &&
                System.currentTimeMillis() - lastSent >= interval
    }

    fun onFrame(jpeg: ByteArray, width: Int, height: Int) {
        if (!wantsFrame()) return
        detecting = true
        lastSent = System.currentTimeMillis()
        viewModelScope.launch {
            val result = detector.detect(jpeg, width, height)
            val now = System.currentTimeMillis()
            result.onSuccess { items ->
                failures = 0
                if (items.isNotEmpty()) {
                    lastGood = now
                    _frame.value = DetectionFrame(items, width, height)
                    _target.value = resolveTarget(items)
                } else if (now - lastGood > HOLD_MS) {
                    clearBoxes()
                }
            }.onFailure {
                failures++
                // Kotak lama tetap tampil sebentar supaya tidak berkedip
                if (now - lastGood > HOLD_MS) clearBoxes()
            }
            detecting = false
        }
    }

    private fun clearBoxes() {
        pinned = null
        _frame.value = null
        _target.value = null
    }

    private fun resolveTarget(items: List<Detection>): Detection? {
        val p = pinned
        if (p != null) {
            val match = matchPinned(items, p)
            if (match != null) {
                pinned = match
                return match
            }
            pinned = null // objek pilihan sudah hilang dari kamera
        }
        return autoTarget(items)
    }

    /** Pengguna mengetuk sebuah kotak: jadikan target. */
    fun selectTarget(d: Detection) {
        pinned = d
        _target.value = d
    }

    /** Dipanggil saat tombol foto ditekan, supaya target tidak berubah selama pemotretan. */
    fun currentTarget(): Detection? = _target.value

    /* ---------- Klasifikasi saat foto diambil ---------- */

    /** Kalau [target] ada, foto dipotong mengikuti kotaknya sebelum dikirim ke server. */
    fun classify(file: File, target: Detection?, onDone: () -> Unit) {
        viewModelScope.launch {
            clearBoxes()
            _state.update { it.copy(processing = true) }
            val toSend = if (target != null) cropToDetection(app, file, target) else file
            runClassify(toSend, onDone)
        }
    }

    fun classifyUri(uri: Uri, onDone: () -> Unit) {
        viewModelScope.launch {
            clearBoxes()
            _state.update { it.copy(processing = true) }
            try {
                val file = withContext(Dispatchers.IO) {
                    val f = File(app.cacheDir, "gallery_${System.currentTimeMillis()}.jpg")
                    app.contentResolver.openInputStream(uri)?.use { input ->
                        f.outputStream().use { input.copyTo(it) }
                    } ?: throw IllegalStateException("Gambar tidak dapat dibuka")
                    f
                }
                runClassify(file, onDone)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                _state.update { it.copy(processing = false, error = "Gagal membuka gambar.") }
            }
        }
    }

    private suspend fun runClassify(file: File, onDone: () -> Unit) {
        try {
            val result = classifier.classify(file)
            _state.update { it.copy(processing = false, current = result, saved = false) }
            onDone()
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            // Pesan dari server ditampilkan apa adanya (mis. "Tidak ada sampah terdeteksi...")
            val message = (e as? ApiException)?.message ?: "Gagal menganalisis gambar. Coba lagi."
            _state.update { it.copy(processing = false, error = message) }
        }
    }

    fun saveCurrent() {
        val cur = _state.value.current ?: return
        if (_state.value.saved) return
        viewModelScope.launch {
            val savedItem = withContext(Dispatchers.IO) {
                val dir = File(app.filesDir, "history").apply { mkdirs() }
                val dest = File(dir, "${cur.id}.jpg")
                runCatching { File(cur.imagePath).copyTo(dest, overwrite = true) }
                val item = cur.copy(imagePath = dest.absolutePath)
                historyRepo.add(item)
                item
            }
            val items = withContext(Dispatchers.IO) { historyRepo.getAll() }
            _state.update { it.copy(current = savedItem, saved = true, history = items) }
        }
    }

    fun openFromHistory(item: ScanResult) {
        _state.update { it.copy(current = item, saved = true) }
    }

    fun dismissError() {
        _state.update { it.copy(error = null) }
    }

    private companion object {
        const val FRAME_INTERVAL_MS = 900L
        const val HOLD_MS = 2500L
    }
}