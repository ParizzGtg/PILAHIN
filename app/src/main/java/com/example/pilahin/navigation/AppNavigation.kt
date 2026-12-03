package com.example.pilahin.navigation

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.pilahin.data.PushNotifications
import com.example.pilahin.data.SessionManager
import com.example.pilahin.ui.admin.AdminHomeScreen
import com.example.pilahin.ui.auth.AuthResult
import com.example.pilahin.ui.auth.AuthViewModel
import com.example.pilahin.ui.auth.GoogleMode
import com.example.pilahin.ui.auth.GooglePasswordDialog
import com.example.pilahin.ui.auth.LoginScreen
import com.example.pilahin.ui.auth.RegisterScreen
import com.example.pilahin.ui.common.AlertData
import com.example.pilahin.ui.common.AlertType
import com.example.pilahin.ui.common.AppAlert
import com.example.pilahin.ui.main.MainShell
import com.example.pilahin.ui.onboarding.OnboardingScreen
import com.example.pilahin.ui.splash.SplashScreen
import com.example.pilahin.ui.theme.SplashBackground

object Routes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val HOME = "home"
    const val ADMIN = "admin"
}

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val context = LocalContext.current
    val authViewModel: AuthViewModel = viewModel()
    val session = remember { SessionManager(context) }

    var alert by remember { mutableStateOf<AlertData?>(null) }
    // Daftar Google akun baru: menunggu pengguna membuat sandi PILAHIN
    var googlePassword by remember { mutableStateOf<AuthResult.NeedGooglePassword?>(null) }

    // Android 13+: minta izin notifikasi. Ditolak pun aplikasi tetap jalan.
    val notifPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    /** Setelah login: daftarkan HP ini untuk notifikasi (request jemput, pengingat H-2 jam). */
    fun setupNotifications() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !PushNotifications.hasPermission(context)) {
            notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        PushNotifications.registerToken(context)
    }

    fun goTo(route: String, from: String) {
        navController.navigate(route) {
            popUpTo(from) { inclusive = true }
        }
    }

    /** Masuk ke tampilan sesuai peran: admin atau pengguna biasa. */
    fun enter(from: String) {
        setupNotifications()
        goTo(if (session.isAdmin) Routes.ADMIN else Routes.HOME, from)
    }

    /** Popup setelah login berhasil, lalu masuk ke Beranda atau Panel Admin. */
    fun showWelcome(from: String) {
        val admin = session.isAdmin
        alert = AlertData(
            type = AlertType.SUCCESS,
            title = "Berhasil masuk",
            message = if (admin) "Selamat datang, Admin. Panel pengelolaan siap dipakai."
            else "Selamat datang, ${session.name}! Yuk mulai memilah sampah.",
            primaryText = if (admin) "Buka panel admin" else "Mulai",
            onPrimary = { enter(from) },
            cancelable = false
        )
    }

    /** Popup setelah daftar berhasil: wajib ke halaman login. */
    fun showRegistered() {
        alert = AlertData(
            type = AlertType.SUCCESS,
            title = "Pendaftaran berhasil",
            message = "Akunmu sudah dibuat. Silakan login untuk mulai memakai PILAHIN.",
            primaryText = "Masuk sekarang",
            onPrimary = { goTo(Routes.LOGIN, Routes.REGISTER) },
            cancelable = false
        )
    }

    /** Popup untuk semua kegagalan login / daftar. */
    fun showFailure(result: AuthResult, from: String) {
        alert = when (result) {
            is AuthResult.NotRegistered -> AlertData(
                type = AlertType.WARNING,
                icon = Icons.Rounded.PersonAdd,
                title = "Akun belum terdaftar",
                message = "Akun ini belum terdaftar. Silakan daftar terlebih dahulu sebelum login.",
                primaryText = "Daftar sekarang",
                onPrimary = { if (from == Routes.LOGIN) goTo(Routes.REGISTER, Routes.LOGIN) },
                secondaryText = "Coba lagi"
            )

            is AuthResult.AlreadyRegistered -> AlertData(
                type = AlertType.INFO,
                title = "Akun sudah terdaftar",
                message = "Akun ini sudah pernah didaftarkan. Silakan login untuk masuk.",
                primaryText = "Ke halaman login",
                onPrimary = { if (from == Routes.REGISTER) goTo(Routes.LOGIN, Routes.REGISTER) },
                secondaryText = "Tutup"
            )

            is AuthResult.Error -> AlertData(
                type = AlertType.ERROR,
                title = if (from == Routes.LOGIN) "Gagal masuk" else "Gagal mendaftar",
                message = result.message,
                primaryText = "Coba lagi"
            )

            else -> null
        }
    }

    /** Pilih akun Google, lalu login atau daftar ke server. */
    fun google(mode: GoogleMode, from: String) {
        authViewModel.google(context, mode) { result ->
            when (result) {
                AuthResult.Success ->
                    if (mode == GoogleMode.REGISTER) showRegistered()
                    else showWelcome(from)
                AuthResult.Cancelled -> Unit // pengguna menutup pemilih akun
                is AuthResult.NeedGooglePassword -> { googlePassword = result }
                else -> showFailure(result, from)
            }
        }
    }

    fun logout() {
        PushNotifications.unregisterToken(context, session.token) // sebelum sesi dihapus
        session.logout()
        authViewModel.clearGoogleState()
        navController.navigate(Routes.LOGIN) {
            popUpTo(navController.graph.id) { inclusive = true }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SplashBackground)
    ) {
        NavHost(
            navController = navController,
            startDestination = Routes.SPLASH,
            enterTransition = { fadeIn(tween(350)) },
            exitTransition = { fadeOut(tween(200)) },
            popEnterTransition = { fadeIn(tween(350)) },
            popExitTransition = { fadeOut(tween(200)) }
        ) {
            composable(Routes.SPLASH) {
                SplashScreen(
                    onSplashFinished = {
                        if (session.isLoggedIn) session.markOnboardingSeen()
                        when {
                            session.isLoggedIn -> enter(Routes.SPLASH)
                            session.onboardingSeen -> goTo(Routes.LOGIN, Routes.SPLASH)
                            else -> goTo(Routes.ONBOARDING, Routes.SPLASH)
                        }
                    }
                )
            }

            composable(Routes.ONBOARDING) {
                OnboardingScreen(
                    onFinished = {
                        session.markOnboardingSeen()
                        goTo(Routes.LOGIN, Routes.ONBOARDING)
                    }
                )
            }

            composable(
                route = Routes.LOGIN,
                enterTransition = {
                    slideInHorizontally(tween(400)) { -it / 4 } + fadeIn(tween(400))
                },
                exitTransition = {
                    slideOutHorizontally(tween(300)) { -it / 4 } + fadeOut(tween(250))
                }
            ) {
                LoginScreen(
                    onLogin = { identifier, password ->
                        authViewModel.login(identifier, password) { result ->
                            if (result == AuthResult.Success) showWelcome(Routes.LOGIN)
                            else showFailure(result, Routes.LOGIN)
                        }
                    },
                    onGoogleLogin = { google(GoogleMode.LOGIN, Routes.LOGIN) },
                    onNavigateToRegister = { goTo(Routes.REGISTER, Routes.LOGIN) },
                    isLoading = authViewModel.isLoading
                )
            }

            composable(
                route = Routes.REGISTER,
                enterTransition = {
                    slideInHorizontally(tween(400)) { it / 4 } + fadeIn(tween(400))
                },
                exitTransition = {
                    slideOutHorizontally(tween(300)) { it / 4 } + fadeOut(tween(250))
                }
            ) {
                RegisterScreen(
                    onRegister = { username, fullName, email, phone, password ->
                        authViewModel.register(username, fullName, email, phone, password) { result ->
                            if (result == AuthResult.Success) showRegistered()
                            else showFailure(result, Routes.REGISTER)
                        }
                    },
                    onGoogleRegister = { google(GoogleMode.REGISTER, Routes.REGISTER) },
                    onNavigateToLogin = { goTo(Routes.LOGIN, Routes.REGISTER) },
                    isLoading = authViewModel.isLoading
                )
            }

            composable(Routes.HOME) {
                MainShell(onLogout = { logout() })
            }

            composable(Routes.ADMIN) {
                AdminHomeScreen(onLogout = { logout() })
            }
        }

        googlePassword?.let { req ->
            GooglePasswordDialog(
                email = req.email,
                loading = authViewModel.isLoading,
                onSubmit = { password ->
                    authViewModel.googleRegisterWithPassword(req.idToken, password) { result ->
                        googlePassword = null
                        if (result == AuthResult.Success) showRegistered()
                        else showFailure(result, Routes.REGISTER)
                    }
                },
                onDismiss = { if (!authViewModel.isLoading) googlePassword = null }
            )
        }

        alert?.let { data ->
            AppAlert(data = data, onDismiss = { alert = null })
        }
    }
}