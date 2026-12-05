package com.example.pilahin.ui.pickup

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.pilahin.data.ApiClient
import com.example.pilahin.data.AppNotification
import com.example.pilahin.data.NasabahInfo
import com.example.pilahin.data.NasabahRepository
import com.example.pilahin.data.PengajuanInput
import com.example.pilahin.data.NotificationRepository
import com.example.pilahin.data.PickupRepository
import com.example.pilahin.data.PickupRequest
import com.example.pilahin.data.PickupStatus
import com.example.pilahin.data.SessionManager
import com.example.pilahin.data.WasteCategory
import com.example.pilahin.data.parsePickups
import java.io.ByteArrayOutputStream
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class PickupViewModel(private val app: Application) : AndroidViewModel(app) {

    private val pickupRepo = PickupRepository(app)
    private val notifRepo = NotificationRepository(app)
    private val session = SessionManager(app)

    private val _requests = MutableStateFlow(pickupRepo.getAll())
    val requests: StateFlow<List<PickupRequest>> = _requests.asStateFlow()

    private val _notifications = MutableStateFlow(notifRepo.getAll())
    val notifications: StateFlow<List<AppNotification>> = _notifications.asStateFlow()

    // Status nasabah Bank Sampah Pusat (hanya bank sampah unit/sektoral ber-SK yang boleh minta jemput)
    private val nasabahRepo = NasabahRepository(app)
    private val _nasabah = MutableStateFlow(nasabahRepo.cached())
    val nasabah: StateFlow<NasabahInfo> = _nasabah.asStateFlow()

    /** true selama pengajuan nasabah sedang dikirim. */
    private val _mengirimPengajuan = MutableStateFlow(false)
    val mengirimPengajuan: StateFlow<Boolean> = _mengirimPengajuan.asStateFlow()

    init {
        // Ambil status terbaru dari server secara berkala (admin bisa mengubahnya kapan saja)
        viewModelScope.launch {
            while (true) {
                fetch()
                fetchNasabah()
                delay(POLL_MS)
            }
        }
    }

    private fun toast(message: String) =
        Toast.makeText(app, message, Toast.LENGTH_LONG).show()

    private suspend fun fetch() {
        val token = session.token ?: return
        val res = ApiClient.request("GET", "/api/pickups", token = token)
        if (!res.isSuccess) return
        val list = parsePickups(res.body.optJSONArray("pickups"))
        notifyChanges(_requests.value, list)
        updateRequests(list)
    }

    private suspend fun fetchNasabah() {
        val before = _nasabah.value
        nasabahRepo.status().onSuccess { info ->
            if (before.loaded && !before.bolehJemput && info.bolehJemput) {
                pushNotification(
                    "Terdaftar sebagai nasabah Pusat",
                    "Bank sampah kamu sudah diverifikasi. Sekarang bisa minta dijemput Bank Sampah Pusat."
                )
            }
            _nasabah.value = info
        }
    }

    /** Muat ulang status nasabah sekarang (setelah kirim pengajuan / tarik layar). */
    fun refreshNasabah() {
        viewModelScope.launch { fetchNasabah() }
    }

    /** Kirim pengajuan bank sampah + foto SK. onResult(null) = berhasil, onResult("pesan") = gagal. */
    fun submitPengajuan(input: PengajuanInput, fotoSk: Uri, onResult: (String?) -> Unit) {
        if (_mengirimPengajuan.value) return
        _mengirimPengajuan.value = true
        viewModelScope.launch {
            val jpeg = withContext(Dispatchers.IO) { runCatching { compressImage(fotoSk) }.getOrNull() }
            if (jpeg == null) {
                _mengirimPengajuan.value = false
                onResult("Foto SK tidak bisa dibaca. Pilih foto lain.")
                return@launch
            }
            val hasil = nasabahRepo.ajukan(input, jpeg)
            _mengirimPengajuan.value = false
            hasil
                .onSuccess {
                    pushNotification(
                        "Pengajuan nasabah terkirim",
                        "Admin Bank Sampah Pusat akan memeriksa SK ${input.namaBankSampah}."
                    )
                    fetchNasabah()
                    onResult(null)
                }
                .onFailure { onResult(it.message ?: "Gagal mengirim pengajuan") }
        }
    }

    /** Foto SK diperkecil (sisi terpanjang 1600 px) dan dikompres JPEG supaya cepat terkirim. */
    private fun compressImage(uri: Uri, maxSide: Int = 1600): ByteArray {
        val resolver = app.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= maxSide || bounds.outHeight / (sample * 2) >= maxSide) {
            sample *= 2
        }
        val decoded = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: error("Gambar tidak bisa dibaca")
        val scale = minOf(1f, maxSide.toFloat() / maxOf(decoded.width, decoded.height))
        val bitmap = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                decoded, (decoded.width * scale).toInt(), (decoded.height * scale).toInt(), true
            )
        } else decoded
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
        return out.toByteArray()
    }

    /** Buat notifikasi saat admin mengubah status request. */
    private fun notifyChanges(old: List<PickupRequest>, new: List<PickupRequest>) {
        val before = old.associateBy { it.id }
        new.forEach { r ->
            val prev = before[r.id] ?: return@forEach
            if (prev.status == r.status && prev.slot == r.slot) return@forEach
            when (r.status) {
                PickupStatus.DITERIMA -> {
                    val jam = if (r.slot.isNotBlank()) ", pukul ${r.slot}" else ""
                    pushNotification(
                        "Request disetujui",
                        "Petugas akan menjemput ${formatDay(r.dayMillis)}$jam. Siapkan sampahmu."
                    )
                }
                PickupStatus.DITOLAK -> {
                    val alasan = if (r.adminNote.isNotBlank()) " Alasan: ${r.adminNote}" else ""
                    pushNotification(
                        "Request ditolak",
                        "Request jemput ${formatDay(r.dayMillis)} ditolak.$alasan"
                    )
                }
                PickupStatus.DIJEMPUT -> pushNotification(
                    "Petugas sedang menuju lokasimu",
                    "Bank Sampah Pusat sedang menjemput sampahmu. Siapkan sampah yang sudah dipilah."
                )
                PickupStatus.SELESAI -> {
                    val berat = r.weightKg?.let { " Berat tercatat ${formatKg(it)} kg." } ?: ""
                    pushNotification(
                        "Penjemputan selesai",
                        "Sampahmu pada ${formatDay(r.dayMillis)} sudah dijemput.$berat Terima kasih!"
                    )
                }
                else -> Unit
            }
        }
    }

    /** Parameter slot diabaikan: jam penjemputan ditentukan admin. */
    fun create(
        address: String,
        detail: String,
        latitude: Double,
        longitude: Double,
        dayMillis: Long,
        slot: String,
        types: List<WasteCategory>,
        note: String
    ) {
        viewModelScope.launch {
            val token = session.token
            if (token == null) {
                toast("Sesi tidak valid, silakan login ulang")
                return@launch
            }
            val body = JSONObject()
                .put("address", address)
                .put("detail", detail)
                .put("latitude", latitude)
                .put("longitude", longitude)
                .put("day", dayMillis)
                .put("types", JSONArray(types.map { it.name }))
                .put("note", note)
            val res = ApiClient.request("POST", "/api/pickups", body, token)
            if (res.isSuccess) {
                pushNotification(
                    "Request terkirim",
                    "Menunggu konfirmasi admin untuk ${formatDay(dayMillis)}."
                )
                fetch()
            } else {
                toast(res.message)
            }
        }
    }

    fun cancel(id: String) {
        viewModelScope.launch {
            val token = session.token ?: return@launch
            val res = ApiClient.request("POST", "/api/pickups/$id/cancel", token = token)
            if (res.isSuccess) {
                pushNotification("Request dibatalkan", "Request jemput kamu telah dibatalkan.")
                fetch()
            } else {
                toast(res.message)
            }
        }
    }

    fun delete(id: String) {
        viewModelScope.launch {
            val token = session.token ?: return@launch
            val res = ApiClient.request("DELETE", "/api/pickups/$id", token = token)
            if (res.isSuccess) fetch() else toast(res.message)
        }
    }

    fun markAllRead() {
        if (_notifications.value.none { !it.read }) return
        updateNotifications(_notifications.value.map { it.copy(read = true) })
    }

    fun deleteNotification(id: String) {
        updateNotifications(_notifications.value.filter { it.id != id })
    }

    fun clearNotifications() {
        updateNotifications(emptyList())
    }

    private fun updateRequests(list: List<PickupRequest>) {
        _requests.value = list
        pickupRepo.saveAll(list)
    }

    private fun updateNotifications(list: List<AppNotification>) {
        _notifications.value = list
        notifRepo.saveAll(list)
    }

    private fun pushNotification(title: String, message: String) {
        val item = AppNotification(
            id = UUID.randomUUID().toString(),
            title = title,
            message = message,
            timeMillis = System.currentTimeMillis(),
            read = false
        )
        updateNotifications(listOf(item) + _notifications.value)
    }

    private companion object {
        const val POLL_MS = 10_000L
    }
}