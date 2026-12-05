package com.example.pilahin.ui.main

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.pilahin.data.PickupStatus
import com.example.pilahin.ui.common.pressScale
import com.example.pilahin.ui.dashboard.DashboardScreen
import com.example.pilahin.ui.dashboard.DashboardViewModel
import com.example.pilahin.ui.dashboard.FullMapScreen
import com.example.pilahin.ui.menu.AboutScreen
import com.example.pilahin.ui.menu.EditProfileScreen
import com.example.pilahin.ui.menu.GuideScreen
import com.example.pilahin.ui.menu.HistoryScreen
import com.example.pilahin.ui.menu.OilScreen
import com.example.pilahin.ui.menu.ProfileScreen
import com.example.pilahin.ui.menu.ProfileViewModel
import com.example.pilahin.ui.menu.TutorialScreen
import com.example.pilahin.ui.pickup.NotificationsScreen
import com.example.pilahin.ui.pickup.PengajuanScreen
import com.example.pilahin.ui.pickup.PickupFormScreen
import com.example.pilahin.ui.pickup.PickupScreen
import com.example.pilahin.ui.pickup.PickupViewModel
import com.example.pilahin.ui.scan.ResultScreen
import com.example.pilahin.ui.scan.ScanScreen
import com.example.pilahin.ui.scan.ScanViewModel
import com.example.pilahin.ui.theme.GreenDark
import com.example.pilahin.ui.theme.Lime
import com.example.pilahin.ui.theme.SplashBackground
import com.example.pilahin.ui.theme.TextDark
import com.example.pilahin.ui.theme.TextMuted
import java.util.Calendar

object MainRoutes {
    const val HOME = "home"
    const val PICKUP = "pickup"
    const val PICKUP_FORM = "pickup_form"
    const val PENGAJUAN = "pengajuan_nasabah"
    const val MAP_UNIT = "map_unit"           // peta khusus bank sampah unit/sektoral
    const val NOTIFICATIONS = "notifications"
    const val SCAN = "scan"
    const val HISTORY = "history"
    const val PROFILE = "profile"
    const val EDIT_PROFILE = "edit_profile"
    const val GUIDE = "guide"
    const val OIL = "oil"
    const val RESULT = "result"
    const val ABOUT = "about"
    const val MAP = "map"
    const val TUTORIAL = "tutorial"
}

@Composable
fun MainShell(
    onLogout: () -> Unit
) {
    val nav = rememberNavController()
    val scanViewModel: ScanViewModel = viewModel()
    val dashboardViewModel: DashboardViewModel = viewModel()
    val pickupViewModel: PickupViewModel = viewModel()
    val profileViewModel: ProfileViewModel = viewModel()

    val profile by profileViewModel.profile.collectAsState()
    val notifications by pickupViewModel.notifications.collectAsState()
    val requests by pickupViewModel.requests.collectAsState()

    // Request aktif terdekat milik pengguna (null kalau tidak ada)
    val nextPickup = remember(requests) {
        val startOfToday = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        requests
            .filter {
                (it.status == PickupStatus.MENUNGGU || it.status == PickupStatus.DITERIMA ||
                        it.status == PickupStatus.DIJEMPUT) &&
                        it.dayMillis >= startOfToday
            }
            .minByOrNull { it.dayMillis }
    }

    val backEntry by nav.currentBackStackEntryAsState()
    val route = backEntry?.destination?.route

    // Sub-halaman ikut menyalakan tab induknya
    val activeTab = when (route) {
        MainRoutes.GUIDE, MainRoutes.OIL, MainRoutes.MAP, MainRoutes.NOTIFICATIONS -> MainRoutes.HOME
        MainRoutes.PICKUP_FORM, MainRoutes.PENGAJUAN, MainRoutes.MAP_UNIT -> MainRoutes.PICKUP
        MainRoutes.ABOUT, MainRoutes.EDIT_PROFILE, MainRoutes.TUTORIAL -> MainRoutes.PROFILE
        else -> route
    }

    fun openTab(target: String) {
        if (route == target) return // sudah di halaman ini, abaikan (mencegah kamera hitam)
        nav.navigate(target) {
            popUpTo(MainRoutes.HOME)
            launchSingleTop = true
        }
    }

    val hideBottomBar = route == MainRoutes.RESULT ||
            route == MainRoutes.MAP ||
            route == MainRoutes.PICKUP_FORM ||
            route == MainRoutes.PENGAJUAN ||
            route == MainRoutes.MAP_UNIT ||
            route == MainRoutes.EDIT_PROFILE

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SplashBackground)
    ) {
        NavHost(
            navController = nav,
            startDestination = MainRoutes.HOME,
            modifier = Modifier.weight(1f),
            enterTransition = { fadeIn(tween(200)) },
            exitTransition = { fadeOut(tween(120)) },
            popEnterTransition = { fadeIn(tween(200)) },
            popExitTransition = { fadeOut(tween(120)) }
        ) {
            composable(MainRoutes.HOME) {
                DashboardScreen(
                    userName = profile.name,
                    hasUnread = notifications.any { !it.read },
                    nextPickup = nextPickup,
                    onNotifications = { nav.navigate(MainRoutes.NOTIFICATIONS) },
                    onScan = { openTab(MainRoutes.SCAN) },
                    onSchedule = { openTab(MainRoutes.PICKUP) },
                    onGuide = { nav.navigate(MainRoutes.GUIDE) },
                    onHistory = { openTab(MainRoutes.HISTORY) },
                    onOil = { nav.navigate(MainRoutes.OIL) },
                    onOpenMap = { nav.navigate(MainRoutes.MAP) },
                    viewModel = dashboardViewModel
                )
            }
            composable(MainRoutes.MAP) {
                FullMapScreen(
                    viewModel = dashboardViewModel,
                    onBack = { nav.popBackStack() }
                )
            }
            composable(MainRoutes.PICKUP) {
                PickupScreen(
                    viewModel = pickupViewModel,
                    onNewRequest = { nav.navigate(MainRoutes.PICKUP_FORM) },
                    onApply = { nav.navigate(MainRoutes.PENGAJUAN) },
                    onFindUnit = { nav.navigate(MainRoutes.MAP_UNIT) }
                )
            }
            composable(MainRoutes.PENGAJUAN) {
                PengajuanScreen(
                    viewModel = pickupViewModel,
                    onBack = { nav.popBackStack() },
                    onSubmitted = { nav.popBackStack() }
                )
            }
            composable(MainRoutes.MAP_UNIT) {
                FullMapScreen(
                    viewModel = dashboardViewModel,
                    onBack = { nav.popBackStack() },
                    unitOnly = true
                )
            }
            composable(MainRoutes.PICKUP_FORM) {
                PickupFormScreen(
                    viewModel = pickupViewModel,
                    onBack = { nav.popBackStack() },
                    onSubmitted = { nav.popBackStack() }
                )
            }
            composable(MainRoutes.NOTIFICATIONS) {
                NotificationsScreen(
                    viewModel = pickupViewModel,
                    onBack = { nav.popBackStack() }
                )
            }
            composable(MainRoutes.SCAN) {
                ScanScreen(
                    viewModel = scanViewModel,
                    onResult = { nav.navigate(MainRoutes.RESULT) }
                )
            }
            composable(MainRoutes.RESULT) {
                ResultScreen(
                    viewModel = scanViewModel,
                    onBack = { nav.popBackStack() },
                    onRescan = { openTab(MainRoutes.SCAN) },
                    onGuide = { nav.navigate(MainRoutes.GUIDE) }
                )
            }
            composable(MainRoutes.HISTORY) {
                HistoryScreen(
                    viewModel = scanViewModel,
                    onOpen = {
                        scanViewModel.openFromHistory(it)
                        nav.navigate(MainRoutes.RESULT)
                    },
                    onBack = { openTab(MainRoutes.HOME) }
                )
            }
            composable(MainRoutes.PROFILE) {
                ProfileScreen(
                    name = profile.name,
                    username = profile.username,
                    photoPath = profile.photoPath,
                    onEditProfile = { nav.navigate(MainRoutes.EDIT_PROFILE) },
                    onNotifications = { nav.navigate(MainRoutes.NOTIFICATIONS) },
                    onHistory = { openTab(MainRoutes.HISTORY) },
                    onTutorial = { nav.navigate(MainRoutes.TUTORIAL) },
                    onAbout = { nav.navigate(MainRoutes.ABOUT) },
                    onLogout = onLogout
                )
            }
            composable(MainRoutes.TUTORIAL) {
                TutorialScreen(onBack = { nav.popBackStack() })
            }
            composable(MainRoutes.EDIT_PROFILE) {
                EditProfileScreen(
                    viewModel = profileViewModel,
                    onBack = { nav.popBackStack() },
                    onSaved = { nav.popBackStack() },
                    onDeleteAccount = { profileViewModel.deleteAccount { onLogout() } }
                )
            }
            composable(MainRoutes.GUIDE) {
                GuideScreen(
                    onBack = { nav.popBackStack() },
                    onScan = { openTab(MainRoutes.SCAN) }
                )
            }
            composable(MainRoutes.OIL) {
                OilScreen(onBack = { nav.popBackStack() })
            }
            composable(MainRoutes.ABOUT) {
                AboutScreen(onBack = { nav.popBackStack() })
            }
        }

        if (!hideBottomBar) {
            MainBottomBar(
                selected = activeTab,
                onSelect = { openTab(it) }
            )
        }
    }
}

@Composable
private fun MainBottomBar(selected: String?, onSelect: (String) -> Unit) {
    val scanSelected = selected == MainRoutes.SCAN

    val ringWidth by animateDpAsState(
        targetValue = if (scanSelected) 3.dp else 0.dp,
        animationSpec = tween(250),
        label = "scanRing"
    )
    val scanScale by animateFloatAsState(
        targetValue = if (scanSelected) 1.08f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "scanScale"
    )
    val scanLabelColor by animateColorAsState(
        targetValue = if (scanSelected) GreenDark else TextMuted,
        animationSpec = tween(250),
        label = "scanLabel"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .height(92.dp)
    ) {
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(70.dp)
                .background(Color.White, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BarItem("Beranda", Icons.Rounded.Home, selected == MainRoutes.HOME, { onSelect(MainRoutes.HOME) }, Modifier.weight(1f))
            BarItem("Jemput", Icons.Rounded.LocalShipping, selected == MainRoutes.PICKUP, { onSelect(MainRoutes.PICKUP) }, Modifier.weight(1f))
            Spacer(Modifier.weight(1f))
            BarItem("Riwayat", Icons.Rounded.History, selected == MainRoutes.HISTORY, { onSelect(MainRoutes.HISTORY) }, Modifier.weight(1f))
            BarItem("Profil", Icons.Rounded.Person, selected == MainRoutes.PROFILE, { onSelect(MainRoutes.PROFILE) }, Modifier.weight(1f))
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .size(60.dp)
                .graphicsLayer {
                    scaleX = scanScale
                    scaleY = scanScale
                }
                .pressScale { onSelect(MainRoutes.SCAN) }
                .border(ringWidth, GreenDark, CircleShape)
                .clip(CircleShape)
                .background(Lime),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.DocumentScanner,
                contentDescription = "Scan sampah",
                tint = TextDark,
                modifier = Modifier.size(30.dp)
            )
        }
        Text(
            text = "Scan",
            fontSize = 11.sp,
            fontWeight = if (scanSelected) FontWeight.Bold else FontWeight.Medium,
            color = scanLabelColor,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 8.dp)
        )
    }
}

@Composable
private fun BarItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val background by animateColorAsState(
        targetValue = if (selected) Lime.copy(alpha = 0.55f) else Color.Transparent,
        animationSpec = tween(250),
        label = "itemBg"
    )
    val tint by animateColorAsState(
        targetValue = if (selected) GreenDark else TextMuted,
        animationSpec = tween(250),
        label = "itemTint"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.15f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "itemScale"
    )

    Column(
        modifier = modifier
            .padding(horizontal = 2.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(background)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier
                .size(24.dp)
                .graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                }
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = tint
        )
    }
}