package com.example.pilahin.ui.admin

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.pilahin.data.PickupStatus
import com.example.pilahin.ui.theme.GreenDark
import com.example.pilahin.ui.theme.Lime
import com.example.pilahin.ui.theme.SplashBackground
import com.example.pilahin.ui.theme.TextMuted

/**
 * Halaman utama admin dengan 4 tab di bawah:
 *   Request (kelola jemput), Harga (daftar harga sampah),
 *   Pengguna (kelola akun), Pengaturan (akun admin + notifikasi).
 */
@Composable
fun AdminHomeScreen(onLogout: () -> Unit) {
    var tab by rememberSaveable { mutableIntStateOf(0) }

    // ViewModel yang sama dengan AdminScreen, dipakai untuk angka di tab Request
    val adminViewModel: AdminViewModel = viewModel()
    val requests by adminViewModel.requests.collectAsState()
    val menunggu = requests.count { it.status == PickupStatus.MENUNGGU }

    // ViewModel yang sama dengan AdminSettingsScreen, dipakai untuk angka notifikasi baru
    val settingsViewModel: AdminSettingsViewModel = viewModel()
    val settings by settingsViewModel.state.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SplashBackground)
    ) {
        Box(modifier = Modifier.weight(1f)) {
            when (tab) {
                0 -> AdminScreen(onLogout = onLogout, viewModel = adminViewModel, showPriceTab = false)
                1 -> HargaSampahScreen()
                2 -> AdminUsersScreen()
                else -> AdminSettingsScreen(onLogout = onLogout, viewModel = settingsViewModel)
            }
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = Color.White,
            shadowElevation = 12.dp
        ) {
            Row(
                modifier = Modifier
                    .navigationBarsPadding()
                    .height(72.dp)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AdminTab("Request", Icons.Rounded.LocalShipping, tab == 0, badge = menunggu, modifier = Modifier.weight(1f)) { tab = 0 }
                AdminTab("Harga", Icons.Rounded.Payments, tab == 1, badge = 0, modifier = Modifier.weight(1f)) { tab = 1 }
                AdminTab("Pengguna", Icons.Rounded.Group, tab == 2, badge = 0, modifier = Modifier.weight(1f)) { tab = 2 }
                AdminTab("Pengaturan", Icons.Rounded.Settings, tab == 3, badge = settings.unread, modifier = Modifier.weight(1f)) {
                    tab = 3
                    settingsViewModel.muat()
                }
            }
        }
    }
}

@Composable
private fun AdminTab(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    badge: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bg by animateColorAsState(if (selected) Lime else Color.Transparent, tween(250), label = "tabBg")
    val fg by animateColorAsState(if (selected) GreenDark else TextMuted, tween(250), label = "tabFg")

    Column(
        modifier = modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onClick
        ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(bg)
                    .padding(horizontal = 16.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, label, tint = fg, modifier = Modifier.size(24.dp))
            }
            if (badge > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 4.dp, y = (-4).dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFC62828)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        if (badge > 9) "9+" else "$badge",
                        fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White
                    )
                }
            }
        }
        Spacer(Modifier.height(3.dp))
        Text(
            label,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = fg
        )
    }
}
