package com.example.pilahin.ui.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.pilahin.data.AdminNotification
import com.example.pilahin.ui.common.InfoCard
import com.example.pilahin.ui.common.ScreenColumn
import com.example.pilahin.ui.common.reveal
import com.example.pilahin.ui.theme.ChipBg
import com.example.pilahin.ui.theme.GreenDark
import com.example.pilahin.ui.theme.GreenPrimary
import com.example.pilahin.ui.theme.Lime
import com.example.pilahin.ui.theme.TextDark
import com.example.pilahin.ui.theme.TextMuted
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val SetDanger = Color(0xFFC62828)
private val waktuFormat = SimpleDateFormat("d MMM yyyy, HH.mm", Locale("id", "ID"))

/** Halaman Pengaturan admin: akun sendiri, notifikasi, dan keluar. */
@Composable
fun AdminSettingsScreen(
    onLogout: () -> Unit,
    viewModel: AdminSettingsViewModel = viewModel()
) {
    val state by viewModel.state.collectAsState()
    val akun = state.account
    var konfirmasiKeluar by remember { mutableStateOf(false) }

    ScreenColumn(title = "Pengaturan", onBack = null) {
        // ===== Kartu akun admin =====
        AdminHero(
            icon = Icons.Rounded.Settings,
            title = "Pengaturan admin",
            subtitle = "Akun dan notifikasi",
            modifier = Modifier.reveal(0),
            actions = {
                HeroIconButton(Icons.Rounded.Refresh, "Muat ulang") { viewModel.muat() }
            }
        ) {
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.White.copy(alpha = 0.12f))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AdminAvatar(name = akun.name, photoUrl = akun.photoUrl, size = 52)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        akun.name, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        akun.email, fontSize = 12.sp, color = Color.White.copy(alpha = 0.8f),
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
                StatusPill("Admin", GreenDark, Lime)
            }
        }

        Spacer(Modifier.height(18.dp))

        // ===== Akun saya =====
        SectionTitle("Akun saya", Modifier.reveal(1))
        Spacer(Modifier.height(8.dp))
        InfoCard(modifier = Modifier.reveal(1)) {
            AccountRow(Icons.Rounded.Person, "Nama", akun.name)
            AccountRow(Icons.Rounded.AlternateEmail, "Username", akun.username.ifBlank { "-" })
            AccountRow(Icons.Rounded.Email, "Email", akun.email)
            AccountRow(Icons.Rounded.Phone, "No HP", akun.phone.ifBlank { "-" })
            AccountRow(Icons.Rounded.Badge, "Peran", "Admin")
            AccountRow(
                Icons.Rounded.VerifiedUser, "Masuk dengan",
                if (akun.viaGoogle) "Akun Google" else "Username / email"
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "Akun admin hanya bisa masuk lewat Google, dan hanya untuk email " +
                        "adminpilahin@gmail.com.",
                fontSize = 11.sp, color = TextMuted
            )
        }

        Spacer(Modifier.height(18.dp))

        // ===== Notifikasi =====
        Row(
            modifier = Modifier.fillMaxWidth().reveal(2),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionTitle("Notifikasi", Modifier.weight(1f, fill = false))
            if (state.unread > 0) {
                Spacer(Modifier.width(8.dp))
                StatusPill("${state.unread} baru", Color.White, SetDanger)
            }
            Spacer(Modifier.weight(1f))
            if (state.unread > 0) {
                TextButton(onClick = { viewModel.tandaiDibaca() }) {
                    Icon(Icons.Rounded.DoneAll, null, tint = GreenPrimary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Tandai dibaca", color = GreenPrimary, fontSize = 13.sp)
                }
            }
        }
        Spacer(Modifier.height(8.dp))

        when {
            state.loading && state.notifications.isEmpty() -> Box(
                modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                contentAlignment = Alignment.Center
            ) { CircularProgressIndicator(color = GreenPrimary) }

            state.error != null && state.notifications.isEmpty() -> AdminEmptyState(
                icon = Icons.Rounded.NotificationsNone,
                title = "Gagal memuat notifikasi",
                message = state.error ?: "",
                accent = SetDanger,
                actionLabel = "Coba lagi",
                onAction = { viewModel.muat() }
            )

            state.notifications.isEmpty() -> AdminEmptyState(
                icon = Icons.Rounded.NotificationsNone,
                title = "Belum ada notifikasi",
                message = "Request baru, request yang dibatalkan, dan pengguna baru akan muncul di sini."
            )

            else -> InfoCard(modifier = Modifier.reveal(3)) {
                state.notifications.forEachIndexed { i, n ->
                    NotificationRow(n, baru = n.timeMillis > state.lastSeenMillis)
                    if (i < state.notifications.lastIndex) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                                .height(1.dp)
                                .background(Color(0xFFEFF3EA))
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        // ===== Keluar =====
        OutlinedButton(
            onClick = { konfirmasiKeluar = true },
            shape = RoundedCornerShape(50),
            border = BorderStroke(1.dp, SetDanger),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = SetDanger),
            modifier = Modifier.fillMaxWidth().reveal(4)
        ) {
            Icon(Icons.AutoMirrored.Rounded.Logout, null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(6.dp))
            Text("Keluar dari akun admin", fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(24.dp))
    }

    if (konfirmasiKeluar) {
        AlertDialog(
            onDismissRequest = { konfirmasiKeluar = false },
            containerColor = Color.White,
            title = { Text("Keluar dari akun admin?", fontWeight = FontWeight.Bold) },
            text = { Text("Kamu perlu login lagi dengan Google untuk membuka panel admin.", color = TextMuted) },
            confirmButton = {
                TextButton(onClick = {
                    konfirmasiKeluar = false
                    onLogout()
                }) { Text("Keluar", color = SetDanger, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { konfirmasiKeluar = false }) { Text("Batal", color = TextMuted) }
            }
        )
    }
}

@Composable
private fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextDark, modifier = modifier)
}

@Composable
private fun AccountRow(icon: ImageVector, label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(34.dp).clip(CircleShape).background(ChipBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = GreenDark, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(label, fontSize = 11.sp, color = TextMuted)
            Text(
                value, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextDark,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun NotificationRow(n: AdminNotification, baru: Boolean) {
    val (icon, fg, bg) = when (n.type) {
        "REQUEST_BARU" -> Triple(Icons.Rounded.LocalShipping, GreenDark, Lime)
        "REQUEST_DIBATALKAN" -> Triple(Icons.Rounded.Cancel, SetDanger, Color(0xFFFDECEA))
        "USER_BARU" -> Triple(Icons.Rounded.PersonAdd, Color(0xFF1A73E8), Color(0xFFE8F0FE))
        else -> Triple(Icons.Rounded.Notifications, GreenDark, ChipBg)
    }
    Row(verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier.size(38.dp).clip(CircleShape).background(bg),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = fg, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    n.title, fontSize = 14.sp, color = TextDark,
                    fontWeight = if (baru) FontWeight.Bold else FontWeight.SemiBold,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (baru) {
                    Spacer(Modifier.width(6.dp))
                    Box(Modifier.size(8.dp).clip(CircleShape).background(SetDanger))
                }
            }
            Text(n.message, fontSize = 12.sp, color = TextMuted)
            if (n.timeMillis > 0) {
                Spacer(Modifier.height(2.dp))
                Text(waktuFormat.format(Date(n.timeMillis)), fontSize = 11.sp, color = GreenPrimary)
            }
        }
    }
}
