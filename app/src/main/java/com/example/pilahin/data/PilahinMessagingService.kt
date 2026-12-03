package com.example.pilahin.data

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

/** Menerima notifikasi dari Firebase Cloud Messaging. Didaftarkan di AndroidManifest.xml. */
class PilahinMessagingService : FirebaseMessagingService() {

    /** Token HP bisa berganti sewaktu-waktu (mis. data aplikasi dihapus); kirim ulang ke server. */
    override fun onNewToken(token: String) {
        PushNotifications.sendToken(applicationContext, token)
    }

    /** Dipanggil saat aplikasi sedang dibuka. */
    override fun onMessageReceived(message: RemoteMessage) {
        val title = message.notification?.title ?: message.data["title"] ?: "PILAHIN"
        val body = message.notification?.body ?: message.data["body"] ?: return
        val channel = message.data["channel"]
            ?: message.notification?.channelId
            ?: PushNotifications.CHANNEL_JEMPUT
        PushNotifications.show(applicationContext, title, body, channel)
    }
}
