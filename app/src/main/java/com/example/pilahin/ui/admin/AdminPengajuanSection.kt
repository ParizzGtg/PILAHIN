package com.example.pilahin.ui.admin

import android.app.Application
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.pilahin.data.ApiClient
import com.example.pilahin.data.NasabahRepository
import com.example.pilahin.data.Pengajuan
import com.example.pilahin.ui.common.InfoCard
import com.example.pilahin.ui.theme.ChipBorder
import com.example.pilahin.ui.theme.GreenDark
import com.example.pilahin.ui.theme.GreenPrimary
import com.example.pilahin.ui.theme.Lime
import com.example.pilahin.ui.theme.TextDark
import com.example.pilahin.ui.theme.TextMuted
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private val PjOrange = Color(0xFFE66A00)
private val PjOrangeBg = Color(0xFFFFEBD6)
private val PjRed = Color(0xFFC62828)
private val PjRedBg = Color(0xFFFFEDEA)
private val pjTanggal = SimpleDateFormat("d MMM yyyy, HH.mm", Locale("id", "ID"))

data class PengajuanState(
    val items: List<Pengajuan> = emptyList(),
    val loaded: Boolean = false,
    val error: String? = null,
    val saving: Boolean = false
)

/** Admin: daftar pengajuan bank sampah unit/sektoral sebagai nasabah Bank Sampah Pusat. */
class AdminPengajuanViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = NasabahRepository(app)
    private val _state = MutableStateFlow(PengajuanState())
    val state: StateFlow<PengajuanState> = _state.asStateFlow()

    /** Token login admin, untuk memuat foto SK yang hanya boleh dibuka admin. */
    val token: String? get() = repo.token

    init {
        viewModelScope.launch {
            while (true) {
                muat()
                delay(30_000L)
            }
        }
    }

    private suspend fun muat() {
        repo.daftarPengajuan()
            .onSuccess { list -> _state.update { it.copy(items = list, loaded = true, error = null) } }
            .onFailure { e -> _state.update { it.copy(loaded = true, error = e.message) } }
    }

    fun refresh() {
        viewModelScope.launch { muat() }
    }

    /** aksi = "SETUJUI" / "TOLAK". onResult(null) = berhasil. */
    fun proses(id: String, aksi: String, catatan: String, onResult: (String?) -> Unit) {
        viewModelScope.launch {
            _state.update { it.copy(saving = true) }
            val hasil = repo.proses(id, aksi, catatan)
            _state.update { it.copy(saving = false) }
            hasil
                .onSuccess {
                    muat()
                    onResult(null)
                }
                .onFailure { onResult(it.message ?: "Gagal memproses pengajuan") }
        }
    }
}

/**
 * Bagian "Pengajuan nasabah Pusat" di tab Pengguna.
 * onChanged dipanggil setelah pengajuan disetujui / ditolak (daftar pengguna ikut dimuat ulang).
 */
@Composable
fun AdminPengajuanSection(
    onChanged: () -> Unit,
    viewModel: AdminPengajuanViewModel = viewModel()
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsState()
    var lihatRiwayat by remember { mutableStateOf(false) }
    var detail by remember { mutableStateOf<Pengajuan?>(null) }

    val menunggu = state.items.filter { it.status == "MENUNGGU" }
    val riwayat = state.items.filter { it.status != "MENUNGGU" }

    // Tidak ada pengajuan sama sekali: bagian ini tidak perlu ditampilkan
    if (!state.loaded || state.items.isEmpty()) return

    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            "Pengajuan nasabah Pusat",
            fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextDark,
            modifier = Modifier.weight(1f)
        )
        if (menunggu.isNotEmpty()) StatusPill("${menunggu.size} menunggu", PjOrange, PjOrangeBg)
    }
    Text(
        "Bank sampah unit/sektoral yang melampirkan SK dari kelurahan.",
        fontSize = 12.sp, color = TextMuted
    )
    Spacer(Modifier.height(10.dp))

    if (menunggu.isEmpty()) {
        Text(
            "Tidak ada pengajuan yang menunggu pemeriksaan.",
            fontSize = 13.sp, color = TextMuted,
            modifier = Modifier.padding(bottom = 6.dp)
        )
    }
    menunggu.forEach { p ->
        PjCard(p) { detail = p }
        Spacer(Modifier.height(10.dp))
    }
    if (riwayat.isNotEmpty()) {
        TextButton(onClick = { lihatRiwayat = !lihatRiwayat }) {
            Text(
                if (lihatRiwayat) "Sembunyikan riwayat pengajuan" else "Lihat riwayat pengajuan (${riwayat.size})",
                color = GreenPrimary, fontWeight = FontWeight.SemiBold
            )
        }
        if (lihatRiwayat) {
            riwayat.forEach { p ->
                PjCard(p) { detail = p }
                Spacer(Modifier.height(10.dp))
            }
        }
    }
    Spacer(Modifier.height(14.dp))

    detail?.let { p ->
        PjDetailDialog(
            p = p,
            token = viewModel.token,
            saving = state.saving,
            onDismiss = { detail = null },
            onDecide = { aksi, catatan ->
                viewModel.proses(p.id, aksi, catatan) { err ->
                    if (err == null) {
                        Toast.makeText(
                            context,
                            if (aksi == "SETUJUI") "${p.namaBankSampah} jadi nasabah Pusat" else "Pengajuan ditolak",
                            Toast.LENGTH_SHORT
                        ).show()
                        detail = null
                        onChanged()
                    } else {
                        Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                    }
                }
            }
        )
    }
}

@Composable
private fun PjStatus(status: String) = when (status) {
    "DISETUJUI" -> StatusPill("Disetujui", GreenDark, Lime)
    "DITOLAK" -> StatusPill("Ditolak", PjRed, PjRedBg)
    else -> StatusPill("Menunggu", PjOrange, PjOrangeBg)
}

@Composable
private fun PjCard(p: Pengajuan, onClick: () -> Unit) {
    InfoCard(modifier = Modifier.clickable(onClick = onClick)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(42.dp).clip(CircleShape).background(Color(0xFFEAF6DD)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Description, null, tint = GreenPrimary, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    p.namaBankSampah, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextDark,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${p.jenisLabel} · Kel. ${p.kelurahan}, Kec. ${p.kecamatan}",
                    fontSize = 12.sp, color = TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(6.dp))
            PjStatus(p.status)
        }
        Spacer(Modifier.height(8.dp))
        PjLine("Ketua", p.namaKetua)
        PjLine("No. SK", p.noSk)
        PjLine("Pengaju", listOf(p.pemohon, p.hpPemohon).filter { it.isNotBlank() }.joinToString(" · "))
        if (p.dibuatMillis > 0) PjLine("Dikirim", pjTanggal.format(Date(p.dibuatMillis)))
        Spacer(Modifier.height(4.dp))
        Text(
            if (p.status == "MENUNGGU") "Ketuk untuk memeriksa SK" else "Ketuk untuk melihat SK",
            fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = GreenPrimary
        )
    }
}

@Composable
private fun PjLine(label: String, value: String) {
    if (value.isBlank()) return
    Row(modifier = Modifier.padding(vertical = 1.dp)) {
        Text(label, fontSize = 12.sp, color = TextMuted, modifier = Modifier.width(70.dp))
        Text(value, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = TextDark)
    }
}

@Composable
private fun PjDetailDialog(
    p: Pengajuan,
    token: String?,
    saving: Boolean,
    onDismiss: () -> Unit,
    onDecide: (aksi: String, catatan: String) -> Unit
) {
    val context = LocalContext.current
    var menolak by remember { mutableStateOf(false) }
    var alasan by remember { mutableStateOf("") }
    var perbesar by remember { mutableStateOf(false) }

    val foto = remember(p.id, token) {
        ImageRequest.Builder(context)
            .data(ApiClient.BASE_URL + p.skUrl)
            .apply { if (token != null) addHeader("Authorization", "Bearer $token") }
            .crossfade(true)
            .build()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = { Text(p.namaBankSampah, fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusPill(p.jenisLabel, GreenDark, Color(0xFFEAF6DD))
                    PjStatus(p.status)
                }
                Spacer(Modifier.height(10.dp))
                // Foto SK (hanya bisa dimuat dengan token admin)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFF1F4EE))
                        .clickable { perbesar = true },
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = foto,
                        contentDescription = "Foto SK ${p.namaBankSampah}",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Text(
                    "Ketuk foto untuk memperbesar",
                    fontSize = 11.sp, color = TextMuted, modifier = Modifier.padding(top = 4.dp)
                )
                Spacer(Modifier.height(10.dp))
                PjLine("Ketua", p.namaKetua)
                PjLine("No. SK", p.noSk)
                PjLine("Tgl. SK", p.tanggalSk)
                PjLine("Alamat", p.alamat)
                PjLine("Kelurahan", p.kelurahan)
                PjLine("Kecamatan", p.kecamatan)
                PjLine("Pengaju", p.pemohon)
                PjLine("Email", p.emailPemohon)
                PjLine("No HP", p.hpPemohon)
                if (p.catatanAdmin.isNotBlank()) PjLine("Catatan", p.catatanAdmin)

                if (p.status == "MENUNGGU" && menolak) {
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = alasan,
                        onValueChange = { alasan = it.take(255) },
                        label = { Text("Alasan penolakan") },
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PjRed,
                            unfocusedBorderColor = ChipBorder,
                            focusedLabelColor = PjRed,
                            cursorColor = PjRed
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("SK tidak terbaca", "Bukan SK kelurahan", "Data tidak sesuai SK").forEach { a ->
                            Text(
                                a, fontSize = 11.sp, color = TextDark,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(PjRedBg)
                                    .clickable { alasan = a }
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (p.status == "MENUNGGU") {
                if (menolak) {
                    TextButton(
                        enabled = !saving && alasan.isNotBlank(),
                        onClick = { onDecide("TOLAK", alasan.trim()) }
                    ) { Text("Tolak pengajuan", color = PjRed, fontWeight = FontWeight.Bold) }
                } else {
                    Button(
                        enabled = !saving,
                        onClick = { onDecide("SETUJUI", "") },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = Lime, contentColor = TextDark)
                    ) {
                        Icon(Icons.Rounded.Verified, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Setujui", fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                TextButton(onClick = onDismiss) { Text("Tutup", color = GreenPrimary, fontWeight = FontWeight.Bold) }
            }
        },
        dismissButton = {
            if (p.status == "MENUNGGU") {
                TextButton(onClick = { if (menolak) menolak = false else menolak = true }) {
                    Text(if (menolak) "Kembali" else "Tolak", color = if (menolak) TextMuted else PjRed)
                }
            }
        }
    )

    if (perbesar) {
        Dialog(
            onDismissRequest = { perbesar = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
                AsyncImage(
                    model = foto,
                    contentDescription = "Foto SK",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
                IconButton(
                    onClick = { perbesar = false },
                    modifier = Modifier.align(Alignment.TopEnd).padding(16.dp)
                ) { Icon(Icons.Rounded.Close, "Tutup", tint = Color.White) }
            }
        }
    }
}
