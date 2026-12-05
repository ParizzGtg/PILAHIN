package com.example.pilahin.ui.pickup

import android.app.DatePickerDialog
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.pilahin.data.PengajuanInput
import com.example.pilahin.ui.common.InfoCard
import com.example.pilahin.ui.common.ScreenColumn
import com.example.pilahin.ui.theme.ChipBg
import com.example.pilahin.ui.theme.ChipBorder
import com.example.pilahin.ui.theme.GreenDark
import com.example.pilahin.ui.theme.GreenPrimary
import com.example.pilahin.ui.theme.Lime
import com.example.pilahin.ui.theme.TextDark
import com.example.pilahin.ui.theme.TextMuted
import java.util.Calendar

/**
 * Form pengajuan bank sampah unit/sektoral sebagai nasabah Bank Sampah Pusat.
 * Syarat dari mitra: SK keputusan pembentukan pengurus bank sampah dari kelurahan setempat.
 * Admin Pusat memeriksa foto SK lalu menyetujui atau menolak.
 */
@Composable
fun PengajuanScreen(
    viewModel: PickupViewModel,
    onBack: () -> Unit,
    onSubmitted: () -> Unit
) {
    val context = LocalContext.current
    val mengirim by viewModel.mengirimPengajuan.collectAsState()

    var nama by rememberSaveable { mutableStateOf("") }
    var jenis by rememberSaveable { mutableStateOf("UNIT") }
    var ketua by rememberSaveable { mutableStateOf("") }
    var alamat by rememberSaveable { mutableStateOf("") }
    var kelurahan by rememberSaveable { mutableStateOf("") }
    var kecamatan by rememberSaveable { mutableStateOf("") }
    var noSk by rememberSaveable { mutableStateOf("") }
    var tanggalSk by rememberSaveable { mutableStateOf("") }     // YYYY-MM-DD
    var fotoSk by rememberSaveable { mutableStateOf<String?>(null) }  // Uri dalam bentuk teks
    var cobaKirim by rememberSaveable { mutableStateOf(false) }

    val pilihFoto = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) fotoSk = uri.toString()
    }

    fun wajib(v: String) = if (cobaKirim && v.isBlank()) "Wajib diisi" else null

    fun kirim() {
        cobaKirim = true
        val lengkap = listOf(nama, ketua, alamat, kelurahan, kecamatan, noSk).all { it.isNotBlank() }
        if (!lengkap) {
            Toast.makeText(context, "Lengkapi isian yang wajib", Toast.LENGTH_SHORT).show()
            return
        }
        val foto = fotoSk
        if (foto == null) {
            Toast.makeText(context, "Lampirkan foto SK dari kelurahan", Toast.LENGTH_SHORT).show()
            return
        }
        val input = PengajuanInput(
            namaBankSampah = nama.trim(),
            jenis = jenis,
            namaKetua = ketua.trim(),
            alamat = alamat.trim(),
            kelurahan = kelurahan.trim(),
            kecamatan = kecamatan.trim(),
            noSk = noSk.trim(),
            tanggalSk = tanggalSk
        )
        viewModel.submitPengajuan(input, Uri.parse(foto)) { err ->
            if (err == null) {
                Toast.makeText(context, "Pengajuan terkirim. Tunggu pemeriksaan admin.", Toast.LENGTH_LONG).show()
                onSubmitted()
            } else {
                Toast.makeText(context, err, Toast.LENGTH_LONG).show()
            }
        }
    }

    ScreenColumn(title = "Ajukan Nasabah Pusat", onBack = onBack) {
        InfoCard {
            Text("Syarat nasabah Bank Sampah Pusat", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextDark)
            Text(
                "Khusus bank sampah unit atau sektoral yang memiliki SK keputusan pembentukan " +
                        "pengurus bank sampah dari kelurahan setempat. Admin akan memeriksa SK " +
                        "sebelum akunmu bisa minta dijemput.",
                fontSize = 12.sp, color = TextMuted, lineHeight = 17.sp
            )
        }
        Spacer(Modifier.height(16.dp))

        PjLabel("Data bank sampah")
        PjField(nama, { nama = it.take(150) }, "Nama bank sampah, mis. Bank Sampah Unit Adipura", wajib(nama))
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("UNIT" to "Bank sampah unit", "SEKTORAL" to "Bank sampah sektoral").forEach { (kode, label) ->
                val dipilih = jenis == kode
                Text(
                    label,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (dipilih) GreenDark else TextMuted,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (dipilih) Lime else Color.White)
                        .border(1.dp, if (dipilih) Lime else ChipBorder, RoundedCornerShape(50))
                        .clickable { jenis = kode }
                        .padding(horizontal = 14.dp, vertical = 9.dp)
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        PjField(ketua, { ketua = it.take(100) }, "Nama ketua pengurus (sesuai SK)", wajib(ketua))
        Spacer(Modifier.height(10.dp))
        PjField(alamat, { alamat = it.take(255) }, "Alamat bank sampah", wajib(alamat), minLines = 2)
        Spacer(Modifier.height(10.dp))
        PjField(kelurahan, { kelurahan = it.take(100) }, "Kelurahan", wajib(kelurahan))
        Spacer(Modifier.height(10.dp))
        PjField(kecamatan, { kecamatan = it.take(100) }, "Kecamatan", wajib(kecamatan))

        Spacer(Modifier.height(18.dp))
        PjLabel("Surat Keputusan (SK) dari kelurahan")
        PjField(noSk, { noSk = it.take(100) }, "Nomor SK", wajib(noSk))
        Spacer(Modifier.height(10.dp))
        OutlinedButton(
            onClick = {
                val c = Calendar.getInstance()
                DatePickerDialog(context, { _, y, m, d ->
                    tanggalSk = "%04d-%02d-%02d".format(y, m + 1, d)
                }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).apply {
                    datePicker.maxDate = System.currentTimeMillis()
                }.show()
            },
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, ChipBorder),
            modifier = Modifier.fillMaxWidth().height(54.dp)
        ) {
            Icon(Icons.Rounded.Event, null, tint = GreenPrimary, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                if (tanggalSk.isBlank()) "Tanggal SK (boleh dikosongkan)" else "Tanggal SK: $tanggalSk",
                color = if (tanggalSk.isBlank()) TextMuted else TextDark,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(10.dp))

        // Foto SK
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(if (fotoSk == null) ChipBg else Color.White)
                .border(
                    1.dp,
                    if (cobaKirim && fotoSk == null) Color(0xFFC62828) else ChipBorder,
                    RoundedCornerShape(18.dp)
                )
                .clickable { pilihFoto.launch("image/*") },
            contentAlignment = Alignment.Center
        ) {
            val foto = fotoSk
            if (foto == null) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.AddAPhoto, null, tint = GreenPrimary, modifier = Modifier.size(36.dp))
                    Spacer(Modifier.height(6.dp))
                    Text("Pilih foto SK", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = GreenDark)
                    Text("Pastikan nomor SK dan tanda tangan terbaca jelas", fontSize = 11.sp, color = TextMuted)
                }
            } else {
                AsyncImage(
                    model = Uri.parse(foto),
                    contentDescription = "Foto SK",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth().height(200.dp)
                )
            }
        }
        if (fotoSk != null) {
            Text(
                "Ketuk foto untuk mengganti",
                fontSize = 11.sp, color = TextMuted,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        Spacer(Modifier.height(20.dp))
        Button(
            onClick = { kirim() },
            enabled = !mengirim,
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(containerColor = Lime, contentColor = TextDark),
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) {
            if (mengirim) {
                CircularProgressIndicator(color = GreenDark, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Text("Mengirim…", fontWeight = FontWeight.Bold)
            } else {
                Text("Kirim pengajuan", fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun PjLabel(text: String) {
    Text(
        text, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextDark,
        modifier = Modifier.padding(bottom = 8.dp)
    )
}

@Composable
private fun PjField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    error: String?,
    minLines: Int = 1
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        singleLine = minLines == 1,
        minLines = minLines,
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = GreenPrimary,
            unfocusedBorderColor = ChipBorder,
            focusedContainerColor = Color.White,
            unfocusedContainerColor = Color.White,
            errorContainerColor = Color.White,
            focusedLabelColor = GreenPrimary,
            cursorColor = GreenPrimary,
            focusedTextColor = TextDark,
            unfocusedTextColor = TextDark
        ),
        modifier = Modifier.fillMaxWidth()
    )
}
