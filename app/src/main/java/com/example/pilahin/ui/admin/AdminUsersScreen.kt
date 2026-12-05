package com.example.pilahin.ui.admin

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.pilahin.data.AdminUser
import com.example.pilahin.data.AdminUserInput
import com.example.pilahin.ui.common.InfoCard
import com.example.pilahin.ui.common.ScreenColumn
import com.example.pilahin.ui.common.reveal
import com.example.pilahin.ui.theme.ChipBg
import com.example.pilahin.ui.theme.ChipBorder
import com.example.pilahin.ui.theme.GreenDark
import com.example.pilahin.ui.theme.GreenPrimary
import com.example.pilahin.ui.theme.Lime
import com.example.pilahin.ui.theme.TextDark
import com.example.pilahin.ui.theme.TextMuted
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val UsrDanger = Color(0xFFC62828)
private val UsrDangerBg = Color(0xFFFDECEA)
private val GoogleBlue = Color(0xFF1A73E8)
private val GoogleBg = Color(0xFFE8F0FE)
private val NasabahFg = Color(0xFF6A3DB8)
private val NasabahBg = Color(0xFFEEE7FA)
private val tanggalFormat = SimpleDateFormat("d MMM yyyy", Locale("id", "ID"))

/** Halaman Pengguna untuk admin: lihat semua akun, tambah, ubah, hapus. */
@Composable
fun AdminUsersScreen(viewModel: AdminUsersViewModel = viewModel()) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsState()

    var cari by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf("SEMUA") }   // SEMUA / GOOGLE / REQUEST
    var formBaru by remember { mutableStateOf(false) }
    var ubahTarget by remember { mutableStateOf<AdminUser?>(null) }
    var hapusTarget by remember { mutableStateOf<AdminUser?>(null) }
    var nasabahTarget by remember { mutableStateOf<AdminUser?>(null) }

    val q = cari.trim().lowercase()
    val tampil = state.users
        .filter {
            when (filter) {
                "GOOGLE" -> it.viaGoogle
                "REQUEST" -> it.totalRequest > 0
                "NASABAH" -> it.isNasabah
                else -> true
            }
        }
        .filter {
            q.isEmpty() || listOf(it.fullName, it.username, it.email, it.phone)
                .any { teks -> teks.lowercase().contains(q) }
        }

    ScreenColumn(title = "Pengguna", onBack = null) {
        // ===== Kartu ringkasan hijau =====
        AdminHero(
            icon = Icons.Rounded.Group,
            title = "Kelola pengguna",
            subtitle = "Semua akun yang terdaftar di PILAHIN",
            modifier = Modifier.reveal(0),
            actions = {
                HeroIconButton(Icons.Rounded.Refresh, "Muat ulang") { viewModel.muat() }
            }
        ) {
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HeroStat(
                    value = "${state.totalUser}", label = "Pengguna",
                    selected = filter == "SEMUA", onClick = { filter = "SEMUA" },
                    modifier = Modifier.weight(1f)
                )
                HeroStat(
                    value = "${state.totalGoogle}", label = "Lewat Google",
                    selected = filter == "GOOGLE", onClick = { filter = "GOOGLE" },
                    modifier = Modifier.weight(1f)
                )
                HeroStat(
                    value = "${state.users.count { it.totalRequest > 0 }}", label = "Pernah request",
                    selected = filter == "REQUEST", onClick = { filter = "REQUEST" },
                    modifier = Modifier.weight(1f)
                )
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
                Text("Tambah pengguna", fontWeight = FontWeight.Bold)
            }
        }

        Spacer(Modifier.height(14.dp))

        // ===== Pengajuan nasabah Bank Sampah Pusat (bank sampah unit/sektoral ber-SK) =====
        AdminPengajuanSection(onChanged = { viewModel.muat(diam = true) })

        // ===== Pencarian =====
        OutlinedTextField(
            value = cari,
            onValueChange = { cari = it },
            placeholder = { Text("Cari nama, username, email, no HP", fontSize = 13.sp) },
            leadingIcon = { Icon(Icons.Rounded.Search, null, tint = GreenPrimary) },
            trailingIcon = {
                if (cari.isNotEmpty()) {
                    IconButton(onClick = { cari = "" }) { Icon(Icons.Rounded.Close, "Hapus pencarian") }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = userFieldColors(),
            modifier = Modifier.fillMaxWidth().reveal(1)
        )

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()).reveal(2),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AdminFilterChip("Semua", state.users.size, filter == "SEMUA", GreenDark, Lime) { filter = "SEMUA" }
            AdminFilterChip("Google", state.totalGoogle, filter == "GOOGLE", GoogleBlue, GoogleBg) { filter = "GOOGLE" }
            AdminFilterChip(
                "Pernah request", state.users.count { it.totalRequest > 0 },
                filter == "REQUEST", GreenPrimary, ChipBg
            ) { filter = "REQUEST" }
            AdminFilterChip(
                "Nasabah Pusat", state.users.count { it.isNasabah },
                filter == "NASABAH", NasabahFg, NasabahBg
            ) { filter = "NASABAH" }
        }

        Spacer(Modifier.height(14.dp))

        // ===== Daftar =====
        when {
            state.loading && state.users.isEmpty() -> Box(
                modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                contentAlignment = Alignment.Center
            ) { CircularProgressIndicator(color = GreenPrimary) }

            state.error != null && state.users.isEmpty() -> AdminEmptyState(
                icon = Icons.Rounded.WifiOff,
                title = "Gagal memuat pengguna",
                message = state.error ?: "",
                accent = UsrDanger,
                actionLabel = "Coba lagi",
                onAction = { viewModel.muat() }
            )

            tampil.isEmpty() -> AdminEmptyState(
                icon = Icons.Rounded.PersonSearch,
                title = "Pengguna tidak ditemukan",
                message = if (q.isNotEmpty()) "Tidak ada yang cocok dengan \"$cari\"."
                else "Belum ada pengguna di kategori ini."
            )

            else -> tampil.forEachIndexed { i, user ->
                UserCard(
                    user = user,
                    onEdit = { ubahTarget = user },
                    onDelete = { hapusTarget = user },
                    onToggleNasabah = { nasabahTarget = user },
                    modifier = Modifier.reveal(3 + minOf(i, 6))
                )
                Spacer(Modifier.height(10.dp))
            }
        }
        Spacer(Modifier.height(20.dp))
    }

    // ===== Dialog tambah / ubah =====
    if (formBaru || ubahTarget != null) {
        val awal = ubahTarget
        UserFormDialog(
            awal = awal,
            menyimpan = state.saving,
            onDismiss = { formBaru = false; ubahTarget = null },
            onSimpan = { input ->
                viewModel.simpan(awal?.id, input) { err ->
                    if (err == null) {
                        Toast.makeText(
                            context,
                            if (awal == null) "Pengguna ditambahkan" else "Perubahan disimpan",
                            Toast.LENGTH_SHORT
                        ).show()
                        formBaru = false
                        ubahTarget = null
                    } else {
                        Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                    }
                }
            }
        )
    }

    // ===== Tetapkan / cabut status nasabah Pusat =====
    nasabahTarget?.let { user ->
        val jadikan = !user.isNasabah
        AlertDialog(
            onDismissRequest = { nasabahTarget = null },
            containerColor = Color.White,
            title = {
                Text(
                    if (jadikan) "Jadikan nasabah Pusat?" else "Cabut status nasabah?",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    if (jadikan) "${user.fullName} akan bisa minta dijemput Bank Sampah Pusat. " +
                            "Pastikan bank sampahnya punya SK pembentukan pengurus dari kelurahan."
                    else "${user.fullName} tidak bisa lagi membuat request jemput.",
                    color = TextMuted
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.ubahNasabah(user.id, if (jadikan) "UNIT" else "BUKAN") { err ->
                        Toast.makeText(
                            context, err ?: if (jadikan) "Ditetapkan sebagai nasabah Pusat" else "Status nasabah dicabut",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    nasabahTarget = null
                }) {
                    Text(
                        if (jadikan) "Jadikan nasabah" else "Cabut",
                        color = if (jadikan) GreenPrimary else UsrDanger, fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { nasabahTarget = null }) { Text("Batal", color = TextMuted) }
            }
        )
    }

    // ===== Konfirmasi hapus =====
    hapusTarget?.let { user ->
        AlertDialog(
            onDismissRequest = { hapusTarget = null },
            containerColor = Color.White,
            title = { Text("Hapus ${user.fullName}?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Akun @${user.username} dan ${user.totalRequest} request jemputnya akan dihapus " +
                            "permanen. Tindakan ini tidak bisa dibatalkan.",
                    color = TextMuted
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.hapus(user.id) { err ->
                        Toast.makeText(context, err ?: "Pengguna dihapus", Toast.LENGTH_SHORT).show()
                    }
                    hapusTarget = null
                }) { Text("Hapus", color = UsrDanger, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { hapusTarget = null }) { Text("Batal", color = TextMuted) }
            }
        )
    }
}

@Composable
private fun UserCard(
    user: AdminUser,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onToggleNasabah: () -> Unit,
    modifier: Modifier = Modifier
) {
    InfoCard(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AdminAvatar(name = user.fullName, photoUrl = user.photoUrl, size = 46)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        user.fullName, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextDark,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (user.isAdmin) {
                        Spacer(Modifier.width(6.dp))
                        StatusPill("Admin", GreenDark, Lime)
                    }
                }
                Text("@${user.username}", fontSize = 12.sp, color = TextMuted, maxLines = 1)
            }
            if (!user.isAdmin) {
                IconButton(onClick = onEdit) { Icon(Icons.Rounded.Edit, "Ubah", tint = GreenPrimary) }
                IconButton(onClick = onDelete) { Icon(Icons.Rounded.Delete, "Hapus", tint = UsrDanger) }
            }
        }
        Spacer(Modifier.height(10.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFFF6FAF2))
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            UserInfoLine("Email", user.email)
            UserInfoLine("No HP", user.phone.ifBlank { "-" })
            UserInfoLine(
                "Terdaftar",
                if (user.createdMillis > 0) tanggalFormat.format(Date(user.createdMillis)) else "-"
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (user.viaGoogle) StatusPill("Google", GoogleBlue, GoogleBg)
            if (user.hasPassword) StatusPill("Punya sandi", GreenPrimary, ChipBg)
            else StatusPill("Tanpa sandi", UsrDanger, UsrDangerBg)
            StatusPill("${user.totalRequest} request", TextMuted, Color(0xFFEFF1EC))
            if (user.isNasabah) StatusPill("Nasabah Pusat", NasabahFg, NasabahBg)
        }
        if (!user.isAdmin) {
            TextButton(onClick = onToggleNasabah, contentPadding = PaddingValues(horizontal = 4.dp)) {
                Text(
                    if (user.isNasabah) "Cabut status nasabah Pusat" else "Jadikan nasabah Pusat (bank sampah ber-SK)",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (user.isNasabah) UsrDanger else NasabahFg
                )
            }
        }
    }
}

@Composable
private fun UserInfoLine(label: String, value: String) {
    Row(modifier = Modifier.padding(vertical = 2.dp)) {
        Text(label, fontSize = 12.sp, color = TextMuted, modifier = Modifier.width(72.dp))
        Text(
            value, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = TextDark,
            maxLines = 1, overflow = TextOverflow.Ellipsis
        )
    }
}

/** Foto profil bulat; kalau tidak ada foto, tampilkan huruf depan nama. */
@Composable
internal fun AdminAvatar(name: String, photoUrl: String?, size: Int) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(ChipBg),
        contentAlignment = Alignment.Center
    ) {
        Text(
            name.trim().firstOrNull()?.uppercase() ?: "?",
            fontSize = (size / 2.4f).sp, fontWeight = FontWeight.Bold, color = GreenDark
        )
        if (!photoUrl.isNullOrBlank()) {
            AsyncImage(
                model = photoUrl,
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(size.dp).clip(CircleShape)
            )
        }
    }
}

@Composable
private fun UserFormDialog(
    awal: AdminUser?,
    menyimpan: Boolean,
    onDismiss: () -> Unit,
    onSimpan: (AdminUserInput) -> Unit
) {
    var username by remember { mutableStateOf(awal?.username ?: "") }
    var nama by remember { mutableStateOf(awal?.fullName ?: "") }
    var email by remember { mutableStateOf(awal?.email ?: "") }
    var hp by remember { mutableStateOf(awal?.phone ?: "") }
    var sandi by remember { mutableStateOf("") }
    var lihatSandi by remember { mutableStateOf(false) }
    var pesan by remember { mutableStateOf<String?>(null) }

    fun cek(): String? = when {
        username.trim().replace(" ", "").length < 4 -> "Username minimal 4 karakter"
        nama.isBlank() -> "Nama lengkap tidak boleh kosong"
        !Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$").matches(email.trim()) -> "Format email tidak valid"
        awal == null && hp.isBlank() -> "No HP tidak boleh kosong"
        hp.isNotBlank() && !(hp.trim().all { it.isDigit() } && hp.trim().length in 9..15) ->
            "No HP harus 9-15 angka"
        awal == null && sandi.length < 6 -> "Sandi minimal 6 karakter"
        awal != null && sandi.isNotEmpty() && sandi.length < 6 -> "Sandi baru minimal 6 karakter"
        else -> null
    }

    AlertDialog(
        onDismissRequest = { if (!menyimpan) onDismiss() },
        containerColor = Color.White,
        title = {
            Text(if (awal == null) "Tambah pengguna" else "Ubah pengguna", fontWeight = FontWeight.Bold)
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                UserFormField(nama, { nama = it; pesan = null }, "Nama lengkap")
                UserFormField(username, { username = it; pesan = null }, "Username")
                UserFormField(email, { email = it; pesan = null }, "Email", KeyboardType.Email)
                UserFormField(hp, { hp = it; pesan = null }, "No HP", KeyboardType.Phone)
                OutlinedTextField(
                    value = sandi,
                    onValueChange = { sandi = it; pesan = null },
                    label = { Text(if (awal == null) "Sandi" else "Sandi baru (kosongkan jika tetap)") },
                    singleLine = true,
                    visualTransformation = if (lihatSandi) VisualTransformation.None
                    else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { lihatSandi = !lihatSandi }) {
                            Icon(
                                if (lihatSandi) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                if (lihatSandi) "Sembunyikan sandi" else "Tampilkan sandi"
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    shape = RoundedCornerShape(14.dp),
                    colors = userFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                if (awal != null && awal.viaGoogle && !awal.hasPassword) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Akun ini daftar lewat Google dan belum punya sandi. Isi sandi baru " +
                                "kalau pengguna ingin bisa masuk lewat email + sandi.",
                        fontSize = 12.sp, color = TextMuted
                    )
                }
                pesan?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it, fontSize = 12.sp, color = UsrDanger, fontWeight = FontWeight.Medium)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val err = cek()
                    if (err != null) {
                        pesan = err
                    } else {
                        onSimpan(
                            AdminUserInput(
                                username = username.trim().replace(" ", ""),
                                fullName = nama.trim(),
                                email = email.trim().lowercase(),
                                phone = hp.trim(),
                                password = sandi
                            )
                        )
                    }
                },
                enabled = !menyimpan,
                colors = ButtonDefaults.buttonColors(containerColor = Lime, contentColor = GreenDark),
                shape = RoundedCornerShape(50)
            ) {
                if (menyimpan) {
                    CircularProgressIndicator(Modifier.size(18.dp), color = GreenDark, strokeWidth = 2.dp)
                } else {
                    Text("Simpan", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !menyimpan) { Text("Batal", color = TextMuted) }
        }
    )
}

@Composable
private fun UserFormField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(14.dp),
        colors = userFieldColors(),
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
    )
}

@Composable
private fun userFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = GreenPrimary,
    unfocusedBorderColor = ChipBorder,
    focusedContainerColor = Color.White,
    unfocusedContainerColor = Color.White,
    focusedLabelColor = GreenPrimary,
    cursorColor = GreenPrimary,
    focusedTextColor = TextDark,
    unfocusedTextColor = TextDark
)
