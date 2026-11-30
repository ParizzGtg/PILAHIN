package com.example.pilahin.ui.scan

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dangerous
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Recycling
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.pilahin.data.WasteCategory
import com.example.pilahin.ui.auth.PrimaryButton
import com.example.pilahin.ui.common.Reveal
import com.example.pilahin.ui.common.ScreenColumn
import com.example.pilahin.ui.common.reveal
import com.example.pilahin.ui.theme.ChipBorder
import com.example.pilahin.ui.theme.GreenDark
import com.example.pilahin.ui.theme.TextDark
import com.example.pilahin.ui.theme.TextMuted
import java.io.File

private fun WasteCategory.binName(): String = when (this) {
    WasteCategory.ORGANIK -> "HIJAU"
    WasteCategory.ANORGANIK -> "KUNING"
    WasteCategory.B3 -> "MERAH"
    WasteCategory.RESIDU -> "ABU-ABU"
}

/** Warna tong sampah; dipakai sebagai warna utama hasil scan. */
private fun WasteCategory.binColor(): Color = when (this) {
    WasteCategory.ORGANIK -> Color(0xFF43A047)
    WasteCategory.ANORGANIK -> Color(0xFFFBC02D)
    WasteCategory.B3 -> Color(0xFFE53935)
    WasteCategory.RESIDU -> Color(0xFF78909C)
}

/** Warna teks/ikon di atas warna tong (kuning butuh teks gelap). */
private fun WasteCategory.onBin(): Color =
    if (this == WasteCategory.ANORGANIK) Color(0xFF3A2F00) else Color.White

/** Versi lebih gelap dari warna tong untuk teks di atas latar putih. */
private fun WasteCategory.binStrong(): Color = when (this) {
    WasteCategory.ORGANIK -> Color(0xFF2E7D32)
    WasteCategory.ANORGANIK -> Color(0xFF9A7B00)
    WasteCategory.B3 -> Color(0xFFC62828)
    WasteCategory.RESIDU -> Color(0xFF546E7A)
}

private fun WasteCategory.icon(): ImageVector = when (this) {
    WasteCategory.ORGANIK -> Icons.Rounded.Eco
    WasteCategory.ANORGANIK -> Icons.Rounded.Recycling
    WasteCategory.B3 -> Icons.Rounded.Dangerous
    WasteCategory.RESIDU -> Icons.Rounded.DeleteOutline
}

/** Alasan umum kategori; dipakai kalau server tidak mengirim alasan. */
private fun WasteCategory.generalReason(): String = when (this) {
    WasteCategory.ORGANIK ->
        "Berasal dari makhluk hidup (tumbuhan, hewan, atau sisa makanan), sehingga bisa diurai bakteri dan jamur menjadi tanah atau kompos."
    WasteCategory.ANORGANIK ->
        "Dibuat dari bahan buatan atau tambang seperti plastik, logam, atau kaca. Bahan ini sulit terurai alami, tetapi banyak yang bisa didaur ulang."
    WasteCategory.B3 ->
        "Mengandung zat kimia berbahaya atau beracun yang bisa mencemari tanah dan air serta membahayakan kesehatan, sehingga butuh penanganan khusus."
    WasteCategory.RESIDU ->
        "Sudah tercampur atau terkontaminasi, sehingga tidak bisa dikomposkan maupun didaur ulang dan hanya bisa berakhir di tempat pembuangan akhir."
}

private fun WasteCategory.avoid(): String = when (this) {
    WasteCategory.ORGANIK -> "Jangan dicampur dengan plastik atau kaca agar kompos tidak tercemar."
    WasteCategory.ANORGANIK -> "Jangan dibuang dalam keadaan kotor berminyak atau masih berisi cairan."
    WasteCategory.B3 -> "Jangan dibakar, dibuang ke selokan, atau dicampur dengan sampah rumah tangga."
    WasteCategory.RESIDU -> "Jangan dibakar karena asapnya mencemari udara."
}

@Composable
fun ResultScreen(
    viewModel: ScanViewModel,
    onBack: () -> Unit,
    onRescan: () -> Unit,
    onGuide: () -> Unit
) {
    val state by viewModel.state.collectAsState()
    val item = state.current
    if (item == null) {
        LaunchedEffect(Unit) { onBack() }
        return
    }
    val category = item.category
    val accent = category.binColor()      // warna tong
    val onAccent = category.onBin()       // teks di atas warna tong
    val strong = category.binStrong()     // teks berwarna di atas putih
    val heroShape = RoundedCornerShape(28.dp)

    ScreenColumn(title = "Hasil Klasifikasi", onBack = onBack) {

        // ===== Ringkas: thumbnail + nama =====
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .reveal(0),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = File(item.imagePath),
                contentDescription = item.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(76.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFFE4F1D4))
            )
            Spacer(Modifier.width(14.dp))
            Column {
                Text(
                    text = item.name,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TextDark
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Label kategori dengan warna tong
                    Text(
                        text = category.label,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = onAccent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(accent)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                    Text(
                        text = "Keyakinan ${(item.confidence * 100).toInt()}%",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = GreenDark,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFFEAF6DD))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // ===== Peringatan kalau AI kurang yakin =====
        if (item.uncertain) {
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFFFFF4E0))
                    .padding(14.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(Icons.Rounded.Info, null, tint = Color(0xFFE66A00), modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "AI kurang yakin dengan foto ini. Coba foto ulang dengan cahaya terang, " +
                            "objek di tengah, dan latar polos.",
                    fontSize = 13.sp,
                    color = TextDark,
                    lineHeight = 18.sp
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        // ===== KARTU EDUKASI UTAMA (warna = warna tong) =====
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .reveal(1)
                .shadow(14.dp, heroShape, ambientColor = accent, spotColor = accent)
                .clip(heroShape)
                .background(accent)
                .padding(18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.School, null, tint = strong, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "EDUKASI PEMILAHAN",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.4.sp,
                    color = onAccent,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "Wajib dibaca",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = strong,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.White)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }

            Spacer(Modifier.height(14.dp))

            // === HASIL UTAMA: jenis sampah, ukuran terbesar ===
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color.White)
                    .padding(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(accent),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(category.icon(), null, tint = onAccent, modifier = Modifier.size(36.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(
                            text = "INI ADALAH SAMPAH",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp,
                            color = TextMuted
                        )
                        Text(
                            text = category.label.uppercase(),
                            fontSize = 32.sp,
                            lineHeight = 36.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = strong
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = category.description,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = TextDark
                )

                Spacer(Modifier.height(12.dp))

                // Tong yang dipakai, dijelaskan dengan warna
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFFF3F6F0))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(accent),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Delete, null, tint = onAccent, modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Masukkan ke tong berwarna ${category.binName()}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = TextDark
                        )
                        Text(
                            text = "Warna tong membantu memisahkan jenis sampah.",
                            fontSize = 11.sp,
                            color = TextMuted
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Kenapa benda ini masuk kategori tersebut (alasan dari AI, kalau kosong pakai alasan umum)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(onAccent.copy(alpha = 0.14f))
                    .padding(12.dp)
            ) {
                Text(
                    text = "Kenapa masuk ${category.label}?",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = onAccent
                )
                Text(
                    text = item.reason ?: category.generalReason(),
                    fontSize = 13.sp,
                    color = onAccent,
                    lineHeight = 18.sp
                )
            }

            Spacer(Modifier.height(16.dp))

            // Panel putih: langkah, contoh, tips
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White)
                    .padding(16.dp)
            ) {
                Text(
                    text = "Cara memilah yang tepat",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TextDark
                )
                Spacer(Modifier.height(8.dp))
                // Pakai langkah khusus dari server; kalau kosong pakai langkah umum kategori
                val steps = item.disposal.ifEmpty { category.steps }
                steps.forEachIndexed { index, step ->
                    Row(
                        modifier = Modifier.padding(vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(accent),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${index + 1}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = onAccent
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(step, fontSize = 14.sp, color = TextDark, lineHeight = 19.sp)
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text("Contoh serupa", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = strong)
                Text(category.example, fontSize = 13.sp, color = TextDark, lineHeight = 18.sp)
                Spacer(Modifier.height(8.dp))
                Text("Tips", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = strong)
                Text(category.tip, fontSize = 13.sp, color = TextDark, lineHeight = 18.sp)
            }

            Spacer(Modifier.height(12.dp))

            // Hindari
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFFFFF4E0))
                    .padding(14.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(Icons.Rounded.Warning, null, tint = Color(0xFFE66A00), modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("Hindari", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFFE66A00))
                    Text(category.avoid(), fontSize = 13.sp, color = TextDark, lineHeight = 18.sp)
                }
            }
        }

        // ===== Perkiraan nilai jual =====
        Spacer(Modifier.height(12.dp))
        PriceCard(
            name = item.name,
            category = category,
            modifier = Modifier.reveal(2)
        )

        Spacer(Modifier.height(10.dp))
        Reveal(3) {
            Text(
                text = "Hasil ini berupa perkiraan AI. Jika ragu, periksa kembali lewat Panduan Pemilahan.",
                fontSize = 11.sp,
                color = TextMuted,
                lineHeight = 16.sp
            )
        }

        Spacer(Modifier.height(16.dp))

        Reveal(4) {
            PrimaryButton(
                text = if (state.saved) "Tersimpan di Riwayat ✓" else "Simpan ke Riwayat",
                onClick = { viewModel.saveCurrent() }
            )
        }
        Spacer(Modifier.height(10.dp))
        Reveal(5) {
            OutlinedButton(
                onClick = onGuide,
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, ChipBorder),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = Color.White,
                    contentColor = TextDark
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Icon(Icons.Rounded.MenuBook, null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Lihat panduan lengkap", fontWeight = FontWeight.SemiBold)
            }
        }
        Spacer(Modifier.height(10.dp))
        Reveal(6) {
            OutlinedButton(
                onClick = onRescan,
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, ChipBorder),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = Color.White,
                    contentColor = TextDark
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text("Scan ulang", fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.width(8.dp))
                Icon(Icons.Rounded.DocumentScanner, null, modifier = Modifier.size(20.dp))
            }
        }
        Spacer(Modifier.height(20.dp).navigationBarsPadding())
    }
}