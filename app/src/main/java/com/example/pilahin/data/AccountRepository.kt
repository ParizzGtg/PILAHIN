package com.example.pilahin.data

import android.content.Context
import org.json.JSONObject

/** Data akun yang dikirim server (tanpa password). */
data class ApiUser(
    val id: Long,
    val username: String,
    val fullName: String,
    val email: String,
    val phone: String,
    val photoUrl: String?,
    val role: String = "user"          // "user" atau "admin" (dari kolom role di database)
)

/** Error dari server, membawa pesan yang siap ditampilkan ke pengguna. */
class ApiException(message: String, val code: Int) : Exception(message)

/**
 * Daftar dengan Google untuk akun BARU: server minta pengguna membuat sandi PILAHIN dulu
 * (bukan sandi Google). Aplikasi lalu menampilkan dialog sandi dan mengirim ulang.
 */
class GooglePasswordNeededException(val email: String, val fullName: String) :
    Exception("Buat sandi untuk akun PILAHIN kamu")

/**
 * Register, login, update profil, dan hapus akun lewat backend Flask.
 * Token dan data akun disimpan otomatis ke SessionManager.
 */
class AccountRepository(context: Context) {

    private val session = SessionManager(context)

    suspend fun register(
        username: String,
        fullName: String,
        email: String,
        phone: String,
        password: String
    ): Result<Unit> {
        val body = JSONObject()
            .put("username", username)
            .put("full_name", fullName)
            .put("email", email)
            .put("phone", phone)
            .put("password", password)
        val res = ApiClient.request("POST", "/api/register", body)
        return if (res.isSuccess) Result.success(Unit) else fail(res)
    }

    suspend fun login(identifier: String, password: String): Result<ApiUser> {
        val body = JSONObject()
            .put("identifier", identifier)
            .put("password", password)
        val res = ApiClient.request("POST", "/api/login", body)
        if (!res.isSuccess) return fail(res)

        val user = parseUser(res.body.getJSONObject("user"))
        session.saveLogin(res.body.getString("token"), user, viaGoogle = false)
        return Result.success(user)
    }

    /** phone = null berarti nomor HP tidak diubah. */
    suspend fun updateProfile(
        fullName: String,
        username: String,
        email: String,
        newPassword: String?,
        phone: String? = null
    ): Result<ApiUser> {
        val token = session.token ?: return notLoggedIn()
        val body = JSONObject()
            .put("full_name", fullName)
            .put("username", username)
            .put("email", email)
        if (!newPassword.isNullOrEmpty()) body.put("new_password", newPassword)
        if (phone != null) body.put("phone", phone)

        val res = ApiClient.request("PUT", "/api/me", body, token)
        if (!res.isSuccess) return fail(res)

        val user = parseUser(res.body.getJSONObject("user"))
        session.saveUser(user)
        return Result.success(user)
    }

    /**
     * Simpan nomor HP ke akun (dipakai pop up "Isi nomor HP" saat request jemput).
     * Gagal kalau server tidak mengembalikan nomor yang tersimpan.
     */
    suspend fun updatePhone(phone: String): Result<ApiUser> {
        val result = updateProfile(session.name, session.username, session.email, null, phone)
        val user = result.getOrElse { return Result.failure(it) }
        if (user.phone.isBlank()) {
            return Result.failure(ApiException("Nomor belum tersimpan di server. Coba lagi nanti.", 500))
        }
        return Result.success(user)
    }

    /**
     * Login / daftar dengan Google. mode = "login" atau "register".
     * Kalau mode "login" dan akun belum ada, hasilnya ApiException dengan code 404.
     * Kalau daftar akun baru tanpa password, hasilnya GooglePasswordNeededException.
     * password = sandi PILAHIN yang dibuat pengguna (hanya saat daftar akun baru).
     * Sesi hanya dibuat saat login; daftar tidak langsung masuk.
     */
    suspend fun googleAuth(idToken: String, mode: String, password: String? = null): Result<ApiUser> {
        val body = JSONObject()
            .put("id_token", idToken)
            .put("mode", mode)
        if (password != null) body.put("password", password)
        val res = ApiClient.request("POST", "/api/google", body)
        if (res.code == 428 && res.body.optBoolean("need_password")) {
            return Result.failure(
                GooglePasswordNeededException(
                    email = res.body.optString("email"),
                    fullName = res.body.optString("full_name")
                )
            )
        }
        if (!res.isSuccess) return fail(res)

        val user = parseUser(res.body.getJSONObject("user"))
        if (mode == "login") {
            session.saveLogin(res.body.getString("token"), user, viaGoogle = true)
        }
        return Result.success(user)
    }

    /** Upload foto profil (sudah dikompres jadi JPEG). Foto lama otomatis dihapus server. */
    suspend fun uploadPhoto(jpegBytes: ByteArray): Result<ApiUser> {
        val token = session.token ?: return notLoggedIn()
        val res = ApiClient.uploadImage("/api/me/photo", "photo", "profile.jpg", jpegBytes, token)
        if (!res.isSuccess) return fail(res)

        val user = parseUser(res.body.getJSONObject("user"))
        session.saveUser(user)
        return Result.success(user)
    }

    suspend fun deleteAccount(): Result<Unit> {
        val token = session.token ?: return notLoggedIn()
        val res = ApiClient.request("DELETE", "/api/me?confirm=HAPUS", token = token)
        return if (res.isSuccess) Result.success(Unit) else fail(res)
    }

    private fun <T> fail(res: ApiClient.Response): Result<T> =
        Result.failure(ApiException(res.message, res.code))

    private fun <T> notLoggedIn(): Result<T> =
        Result.failure(ApiException("Sesi tidak valid, silakan login ulang", 401))

    private fun parseUser(o: JSONObject) = ApiUser(
        id = o.getLong("id"),
        username = o.getString("username"),
        fullName = o.getString("full_name"),
        email = o.getString("email"),
        phone = if (o.isNull("phone")) "" else o.getString("phone"),
        photoUrl = if (o.isNull("photo_url")) null else o.getString("photo_url"),
        role = o.optString("role", "user").ifBlank { "user" }
    )
}