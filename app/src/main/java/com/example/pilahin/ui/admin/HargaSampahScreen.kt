package com.example.pilahin.ui.admin

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.LocalDrink
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WineBar
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.pilahin.data.HargaInput
import com.example.pilahin.data.HargaSampah
import com.example.pilahin.data.KelompokSampah
import com.example.pilahin.data.formatRupiah
import com.example.pilahin.ui.common.CardBorderStroke
import com.example.pilahin.ui.common.InfoCard
import com.example.pilahin.ui.common.ScreenColumn
import com.example.pilahin.ui.common.reveal
import com.example.pilahin.ui.theme.ChipBorder
import com.example.pilahin.ui.theme.GreenDark
import com.example.pilahin.ui.theme.GreenPrimary
import com.example.pilahin.ui.theme.Lime
import com.example.pilahin.ui.theme.TextDark
import com.example.pilahin.ui.theme.TextMuted
import java.text.SimpleDateFormat
import java.util.Locale

private val Bahaya = Color(0xFFC62828)

/** Warna, latar, dan ikon tiap kelompok, selaras dengan warna kategori di aplikasi. */
private fun KelompokSampah.warna(): Color = when (this) {
    KelompokSampah.PLASTIK -> Color(0xFF1E7FD1)
    KelompokSampah.LOGAM -> Color(0xFF546E7A)
    KelompokSampah.KERTAS -> Color(0xFF8D6E3F)
    KelompokSampah.BOTOL_KACA -> Color(0xFF00897B)
    KelompokSampah.MINYAK_JELANTAH -> Color(0xFFE66A00)
}

private fun KelompokSampah.latar(): Color = when (this) {
    KelompokSampah.PLASTIK -> Color(0xFFE1EFFB)
    KelompokSampah.LOGAM -> Color(0xFFECEFF1)
    KelompokSampah.KERTAS -> Color(0xFFF5EBDD)
    KelompokSampah.BOTOL_KACA -> Color(0xFFDFF3F1)
    KelompokSampah.MINYAK_JELANTAH -> Color(0xFFFFEBD6)
}

private fun KelompokSampah.ikon(): ImageVector = when (this) {
    KelompokSampah.PLASTIK -> Icons.Rounded.LocalDrink
    KelompokSampah.LOGAM -> Icons.Rounded.Build
    KelompokSampah.KERTAS -> Icons.Rounded.Description
    KelompokSampah.BOTOL_KACA -> Icons.Rounded.WineBar
    KelompokSampah.MINYAK_JELANTAH -> Icons.Rounded.WaterDrop
}

/** "2026-11-22T17:05:00" -> "22 Nov 2026" */
private fun tanggalPendek(iso: String?): String? {
    if (iso.isNullOrBlank()) return null
    return runCatching {
        val masuk = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
        SimpleDateFormat("d MMM yyyy", Locale("id", "ID")).format(masuk.parse(iso.take(19).replace(' ', 'T'))!!)
    }.getOrNull()
}

@Composable
fun HargaSampahScreen(viewModel: HargaSampahViewModel = viewModel()) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsState()

    var cari by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf<String?>(null) }
    var formUntuk by remember { mutableStateOf<HargaSampah?>(null) }
    var formBaru by remember { mutableStateOf(false) }
    var hapusTarget by remember { mutableStateOf<HargaSampah?>(null) }

    val kataCari = cari.trim()
    val tampil = state.items
        .filter { filter == null || it.kelompok.name == filter }
        .filter {
            kataCari.isEmpty() ||
                it.nama.contains(kataCari, true) ||
                it.contoh.contains(kataCari, true)
        }
    val tertinggi = state.items.maxByOrNull { it.harga }

    ScreenColumn(title = "Harga Sampah", onBack = null) {
        // ===== Kartu ringkasan hijau =====
        AdminHero(
            icon = Icons.Rounded.Payments,
            title = "Harga beli sampah",
            subtitle = tanggalPendek(state.diperbarui)?.let { "Diperbarui $it" } ?: "UPT Bank Sampah",
            modifier = Modifier.reveal(0),
            actions = {
                HeroIconButton(Icons.Rounded.Refresh, "Muat ulang") { viewModel.muat() }
            }
        ) {
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HeroStat(value = "${state.items.size}", label = "Jenis sampah", selected = false, onClick = {}, modifier = Modifier.weight(1f))
                HeroStat(value = "${state.items.map { it.kelompok }.distinct().size}", label = "Kelompok", selected = false, onClick = {}, modifier = Modifier.weight(1f))
            }
            if (tertinggi != null) {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.10f))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Harga tertinggi", fontSize = 11.sp, color = Color.White.copy(alpha = 0.75f))
                        Text(
                            tertinggi.nama, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White,
                            maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        "${formatRupiah(tertinggi.harga)}/${tertinggi.satuan}",
                        fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = Lime
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = { formBaru = true },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = Lime, contentColor = GreenDark),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Add, null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
                Text("Tambah jenis sampah", fontWeight = FontWeight.Bold)
            }
        }

        Spacer(Modifier.height(14.dp))

        // ===== Pencarian =====
        OutlinedTextField(
            value = cari,
            onValueChange = { cari = it },
            placeholder = { Text("Cari nama atau contoh barang", fontSize = 13.sp) },
            leadingIcon = { Icon(Icons.Rounded.Search, null, tint = GreenPrimary) },
            trailingIcon = {
                if (cari.isNotEmpty()) {
                    Icon(
                        Icons.Rounded.Close, "Hapus pencarian", tint = TextMuted,
                        modifier = Modifier.clip(CircleShape).clickable { cari = "" }
                    )
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(50),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = GreenPrimary,
                unfocusedBorderColor = ChipBorder,
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                cursorColor = GreenPrimary,
                focusedTextColor = TextDark,
                unfocusedTextColor = TextDark
            ),
            modifier = Modifier.fillMaxWidth().reveal(2)
        )

        Spacer(Modifier.height(12.dp))

        // ===== Filter kelompok =====
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()).reveal(3),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AdminFilterChip(
                label = "Semua",
                count = state.items.size,
                selected = filter == null,
                fg = GreenDark,
                bg = Lime,
                onClick = { filter = null }
            )
            KelompokSampah.entries.forEach { k ->
                AdminFilterChip(
                    label = k.label,
                    count = state.items.count { it.kelompok == k },
                    selected = filter == k.name,
                    fg = k.warna(),
                    bg = k.latar(),
                    onClick = { filter = k.name }
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // ===== Isi daftar =====
        when {
            state.loading && state.items.isEmpty() -> InfoCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(color = GreenPrimary, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(12.dp))
                    Text("Memuat daftar harga…", fontSize = 13.sp, color = TextDark)
                }
            }

            state.error != null && state.items.isEmpty() -> AdminEmptyState(
                icon = Icons.Rounded.ErrorOutline,
                title = "Gagal memuat harga",
                message = state.error ?: "",
                accent = Bahaya,
                actionLabel = "Coba lagi",
                onAction = { viewModel.muat() }
            )

            tampil.isEmpty() -> AdminEmptyState(
                icon = Icons.Rounded.Search,
                title = "Tidak ada yang cocok",
                message = "Coba kata kunci atau kelompok lain."
            )

            else -> KelompokSampah.entries.forEach { k ->
                val isi = tampil.filter { it.kelompok == k }.sortedBy { it.no }
                if (isi.isNotEmpty()) {
                    JudulKelompok(k, isi.size, isi.first().satuan)
                    Spacer(Modifier.height(8.dp))
                    isi.forEach { item ->
                        KartuHarga(item, onClick = { formUntuk = item })
                        Spacer(Modifier.height(8.dp))
                    }
                    Spacer(Modifier.height(10.dp))
                }
            }
        }

        Text(
            "Harga dapat berubah sewaktu-waktu sesuai harga pasar.",
            fontSize = 11.sp, color = TextMuted,
            modifier = Modifier.padding(top = 4.dp, bottom = 24.dp)
        )
    }

    // ===== Dialog tambah / ubah =====
    if (formBaru || formUntuk != null) {
        val target = formUntuk
        FormHargaDialog(
            awal = target,
            kelompokAwal = filter?.let { KelompokSampah.dari(it) } ?: KelompokSampah.PLASTIK,
            menyimpan = state.saving,
            onDismiss = { formBaru = false; formUntuk = null },
            onSimpan = { input ->
                viewModel.simpan(target?.id, input) { err ->
                    if (err == null) {
                        formBaru = false; formUntuk = null
                        Toast.makeText(context, if (target == null) "Jenis sampah ditambahkan" else "Harga diperbarui", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                    }
                }
            },
            onHapus = if (target != null) ({ hapusTarget = target; formUntuk = null }) else null
        )
    }

    hapusTarget?.let { item ->
        AlertDialog(
            onDismissRequest = { hapusTarget = null },
            containerColor = Color.White,
            title = { Text("Hapus ${item.nama}?", fontWeight = FontWeight.Bold) },
            text = { Text("No. ${item.no} akan dihapus dari daftar harga.", color = TextMuted) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.hapus(item.id) { err ->
                        Toast.makeText(context, err ?: "Dihapus", Toast.LENGTH_SHORT).show()
                    }
                    hapusTarget = null
                }) { Text("Hapus", color = Bahaya, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { hapusTarget = null }) { Text("Batal", color = TextMuted) }
            }
        )
    }
}

@Composable
private fun FilterChipHarga(
    label: String,
    ikon: ImageVector?,
    warna: Color,
    latar: Color,
    dipilih: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (dipilih) latar else Color.White)
            .border(1.dp, if (dipilih) warna.copy(alpha = 0.5f) else ChipBorder, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (ikon != null) {
            Icon(ikon, null, tint = if (dipilih) warna else TextMuted, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(
            label,
            fontSize = 12.sp,
            fontWeight = if (dipilih) FontWeight.Bold else FontWeight.Medium,
            color = if (dipilih) warna else TextDark
        )
    }
}

@Composable
private fun JudulKelompok(k: KelompokSampah, jumlah: Int, satuan: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier.size(30.dp).clip(CircleShape).background(k.latar()),
            contentAlignment = Alignment.Center
        ) {
            Icon(k.ikon(), null, tint = k.warna(), modifier = Modifier.size(17.dp))
        }
        Spacer(Modifier.width(8.dp))
        Text(k.label, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextDark)
        Spacer(Modifier.width(6.dp))
        Text("• $jumlah jenis • per $satuan", fontSize = 12.sp, color = TextMuted)
    }
}

@Composable
private fun KartuHarga(item: HargaSampah, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        border = CardBorderStroke,
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Nomor urut (sama seperti kolom No. di daftar harga bank sampah)
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(item.kelompok.latar()),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "${item.no}", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold,
                    color = item.kelompok.warna(), maxLines = 1
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    item.nama, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextDark,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                if (item.contoh.isNotBlank()) {
                    Text(
                        item.contoh, fontSize = 12.sp, color = TextMuted, lineHeight = 16.sp,
                        maxLines = 2, overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(formatRupiah(item.harga), fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = GreenDark)
                Text("per ${item.satuan}", fontSize = 11.sp, color = TextMuted)
            }
        }
    }
}

@Composable
private fun FormHargaDialog(
    awal: HargaSampah?,
    kelompokAwal: KelompokSampah,
    menyimpan: Boolean,
    onDismiss: () -> Unit,
    onSimpan: (HargaInput) -> Unit,
    onHapus: (() -> Unit)?
) {
    var nama by remember { mutableStateOf(awal?.nama ?: "") }
    var contoh by remember { mutableStateOf(awal?.contoh ?: "") }
    var harga by remember { mutableStateOf(awal?.harga?.toString() ?: "") }
    var kelompok by remember { mutableStateOf(awal?.kelompok ?: kelompokAwal) }
    var satuan by remember { mutableStateOf(awal?.satuan ?: kelompok.satuanBawaan) }
    var pesan by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!menyimpan) onDismiss() },
        containerColor = Color.White,
        title = {
            Text(if (awal == null) "Tambah jenis sampah" else "Ubah harga", fontWeight = FontWeight.Bold)
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text("Kelompok", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextMuted)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    KelompokSampah.entries.forEach { k ->
                        FilterChipHarga(
                            label = k.label, ikon = k.ikon(), warna = k.warna(), latar = k.latar(),
                            dipilih = kelompok == k,
                            onClick = {
                                kelompok = k
                                if (awal == null) satuan = k.satuanBawaan
                            }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                FieldHarga(nama, { nama = it.take(100) }, "Nama jenis sampah")
                Spacer(Modifier.height(8.dp))
                FieldHarga(contoh, { contoh = it.take(255) }, "Contoh barang (boleh kosong)", singleLine = false)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FieldHarga(
                        harga, { harga = it.filter { c -> c.isDigit() }.take(9) }, "Harga (Rp)",
                        angka = true, modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    listOf("kg", "pcs").forEach { s ->
                        Text(
                            "/$s",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (satuan == s) GreenDark else TextMuted,
                            modifier = Modifier
                                .padding(start = 4.dp)
                                .clip(RoundedCornerShape(50))
                                .background(if (satuan == s) Lime else Color.White)
                                .border(1.dp, ChipBorder, RoundedCornerShape(50))
                                .clickable { satuan = s }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
                val nilai = harga.toLongOrNull()
                if (nilai != null) {
                    Spacer(Modifier.height(6.dp))
                    Text("${formatRupiah(nilai)} per $satuan", fontSize = 12.sp, color = GreenPrimary, fontWeight = FontWeight.SemiBold)
                }
                pesan?.let {
                    Spacer(Modifier.height(6.dp))
                    Text(it, fontSize = 12.sp, color = Bahaya)
                }
                if (onHapus != null) {
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(enabled = !menyimpan, onClick = onHapus)
                            .padding(vertical = 6.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Delete, null, tint = Bahaya, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Hapus jenis sampah ini", fontSize = 13.sp, color = Bahaya, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !menyimpan,
                onClick = {
                    val nilai = harga.toLongOrNull()
                    pesan = when {
                        nama.isBlank() -> "Nama wajib diisi"
                        nilai == null -> "Harga wajib diisi"
                        else -> null
                    }
                    if (pesan == null && nilai != null) {
                        onSimpan(HargaInput(nama.trim(), kelompok, contoh.trim(), nilai, satuan))
                    }
                }
            ) {
                if (menyimpan) {
                    CircularProgressIndicator(color = GreenPrimary, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                } else {
                    Text("Simpan", color = GreenPrimary, fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(enabled = !menyimpan, onClick = onDismiss) { Text("Batal", color = TextMuted) }
        }
    )
}

@Composable
private fun FieldHarga(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier.fillMaxWidth(),
    angka: Boolean = false,
    singleLine: Boolean = true
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = singleLine,
        maxLines = if (singleLine) 1 else 3,
        keyboardOptions = KeyboardOptions(keyboardType = if (angka) KeyboardType.Number else KeyboardType.Text),
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = GreenPrimary,
            unfocusedBorderColor = ChipBorder,
            focusedLabelColor = GreenPrimary,
            cursorColor = GreenPrimary,
            focusedTextColor = TextDark,
            unfocusedTextColor = TextDark
        ),
        modifier = modifier
    )
}
