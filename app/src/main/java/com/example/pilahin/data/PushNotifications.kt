package com.example.pilahin.data

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.pilahin.MainActivity
import com.example.pilahin.R
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.json.JSONObject

/**
 * Notifikasi push PILAHIN (Firebase Cloud Messaging).
 *
 * - Setelah login, token HP dikirim ke server (POST /api/device-token).
 * - Saat logout, token HP dihapus dari akun (POST /api/device-token/remove).
 * - Server yang memutuskan kapan notifikasi dikirim (request baru untuk admin,
 *   status request dan pengingat H-2 jam untuk warga).
 *
 * Firebase hanya aktif kalau file app/google-services.json sudah ada.
 * Tanpa file itu aplikasi tetap jalan normal, hanya tanpa notifikasi.
 */
object PushNotifications {

    // Harus sama dengan CHANNEL_* di notifikasi.py (server)
    const val CHANNEL_JEMPUT = "pilahin_jemput"
    const val CHANNEL_ADMIN = "pilahin_admin"

    private const val TAG = "PilahinPush"
    private const val PREFS = "pilahin_push"
    private const val KEY_FCM_TOKEN = "fcm_token"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** true kalau google-services.json sudah dipasang dan Firebase berhasil disiapkan. */
    fun isReady(context: Context): Boolean = FirebaseApp.getApps(context).isNotEmpty()

    /** Buat channel notifikasi (wajib sejak Android 8). Aman dipanggil berkali-kali. */
    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val jemput = NotificationChannel(
            CHANNEL_JEMPUT, "Penjemputan sampah", NotificationManager.IMPORTANCE_HIGH
        ).apply { description = "Status request dan pengingat 2 jam sebelum sampah dijemput" }
        val admin = NotificationChannel(
            CHANNEL_ADMIN, "Request masuk (admin)", NotificationManager.IMPORTANCE_HIGH
        ).apply { description = "Request penjemputan baru dan yang dibatalkan warga" }
        manager.createNotificationChannels(listOf(jemput, admin))
    }

    /** Android 13 ke atas wajib minta izin notifikasi ke pengguna. */
    fun hasPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED

    /** Ambil token FCM HP ini lalu simpan ke server. Dipanggil setiap selesai login / buka aplikasi. */
    fun registerToken(context: Context) {
        val app = context.applicationContext
        if (!isReady(app)) {
            Log.w(TAG, "Firebase belum aktif: taruh google-services.json di folder app lalu build ulang")
            return
        }
        try {
            FirebaseMessaging.getInstance().token
                .addOnSuccessListener { token -> sendToken(app, token) }
                .addOnFailureListener { Log.w(TAG, "Gagal mengambil token notifikasi", it) }
        } catch (e: IllegalStateException) {
            Log.w(TAG, "Firebase belum siap", e)
        }
    }

    /** Kirim token ke server. Diam saja kalau belum login. */
    internal fun sendToken(context: Context, fcmToken: String) {
        val app = context.applicationContext
        val session = SessionManager(app)
        val loginToken = session.token
        if (!session.isLoggedIn || loginToken == null) return
        scope.launch {
            val body = JSONObject().put("token", fcmToken).put("platform", "android")
            val res = ApiClient.request("POST", "/api/device-token", body, loginToken)
            if (res.isSuccess) {
                app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                    .putString(KEY_FCM_TOKEN, fcmToken).apply()
            } else {
                Log.w(TAG, "Token notifikasi gagal disimpan: ${res.message}")
            }
        }
    }

    /** Panggil SEBELUM sesi dihapus saat logout, supaya HP ini berhenti menerima notifikasi akun itu. */
    fun unregisterToken(context: Context, loginToken: String?) {
        val app = context.applicationContext
        val fcmToken = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_FCM_TOKEN, null)
        if (loginToken == null || fcmToken == null) return
        scope.launch {
            ApiClient.request("POST", "/api/device-token/remove", JSONObject().put("token", fcmToken), loginToken)
        }
    }

    /** Tampilkan notifikasi saat aplikasi sedang dibuka (saat tertutup, Android menampilkannya sendiri). */
    @SuppressLint("MissingPermission") // izin sudah dicek lewat hasPermission()
    fun show(context: Context, title: String, body: String, channel: String) {
        if (!hasPermission(context)) return
        createChannels(context)
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = PendingIntent.getActivity(
            context, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_stat_pilahin)
            .setColor(0xFF1B4D2E.toInt())
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pending)
            .build()
        NotificationManagerCompat.from(context).notify((System.currentTimeMillis() % Int.MAX_VALUE).toInt(), notification)
    }
}
