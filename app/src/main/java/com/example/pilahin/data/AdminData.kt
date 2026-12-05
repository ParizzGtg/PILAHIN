package com.example.pilahin.data

import android.content.Context
import org.json.JSONObject

/** Satu akun di halaman Pengguna (admin). */
data class AdminUser(
    val id: Long,
    val username: String,
    val fullName: String,
    val email: String,
    val phone: String,
    val photoUrl: String?,
    val role: String,              // "user" atau "admin"
    val viaGoogle: Boolean,        // akun terhubung ke Google
    val hasPassword: Boolean,      // punya sandi PILAHIN
    val createdMillis: Long,
    val totalRequest: Int,         // jumlah request jemput milik pengguna ini
    val jenisNasabah: String = "BUKAN"   // BUKAN / UNIT (bank sampah unit/sektoral nasabah Pusat)
) {
    val isAdmin: Boolean get() = role == "admin"
    val isNasabah: Boolean get() = jenisNasabah == "UNIT"
}

/** Isian form tambah / ubah pengguna. password kosong saat ubah = sandi tidak diganti. */
data class AdminUserInput(
    val username: String,
    val fullName: String,
    val email: String,
    val phone: String,
    val password: String
)

/** Notifikasi untuk admin: request baru, request dibatalkan, pengguna baru. */
data class AdminNotification(
    val id: String,
    val type: String,              // REQUEST_BARU / REQUEST_DIBATALKAN / USER_BARU
    val title: String,
    val message: String,
    val timeMillis: Long
)

/** Ringkasan daftar pengguna dari server. */
data class AdminUserList(
    val users: List<AdminUser>,
    val totalUser: Int,
    val totalGoogle: Int
)

/**
 * Data khusus admin lewat backend:
 *   GET/POST/PUT/DELETE /api/admin/users, GET /api/admin/notifications, GET /api/me
 */
class AdminRepository(context: Context) {

    private val session = SessionManager(context)
    private val prefs = context.applicationContext
        .getSharedPreferences("admin_prefs", Context.MODE_PRIVATE)

    // ------------------------------------------------------------ pengguna
    suspend fun users(): Result<AdminUserList> {
        val token = session.token ?: return belumLogin()
        val res = ApiClient.request("GET", "/api/admin/users", token = token)
        if (!res.isSuccess) return gagal(res)
        val arr = res.body.optJSONArray("users")
        val list = if (arr == null) emptyList()
        else (0 until arr.length()).map { parseUser(arr.getJSONObject(it)) }
        return Result.success(
            AdminUserList(
                users = list,
                totalUser = res.body.optInt("total_user", list.count { !it.isAdmin }),
                totalGoogle = res.body.optInt("total_google", list.count { it.viaGoogle })
            )
        )
    }

    suspend fun addUser(input: AdminUserInput): Result<AdminUser> {
        val token = session.token ?: return belumLogin()
        val body = toJson(input).put("password", input.password)
        val res = ApiClient.request("POST", "/api/admin/users", body, token)
        return if (res.isSuccess) Result.success(parseUser(res.body.getJSONObject("user"))) else gagal(res)
    }

    suspend fun updateUser(id: Long, input: AdminUserInput): Result<AdminUser> {
        val token = session.token ?: return belumLogin()
        val body = toJson(input)
        if (input.password.isNotEmpty()) body.put("new_password", input.password)
        val res = ApiClient.request("PUT", "/api/admin/users/$id", body, token)
        return if (res.isSuccess) Result.success(parseUser(res.body.getJSONObject("user"))) else gagal(res)
    }

    suspend fun deleteUser(id: Long): Result<Unit> {
        val token = session.token ?: return belumLogin()
        val res = ApiClient.request("DELETE", "/api/admin/users/$id", token = token)
        return if (res.isSuccess) Result.success(Unit) else gagal(res)
    }

    // ------------------------------------------------------------ notifikasi
    suspend fun notifications(): Result<List<AdminNotification>> {
        val token = session.token ?: return belumLogin()
        val res = ApiClient.request("GET", "/api/admin/notifications?limit=40", token = token)
        if (!res.isSuccess) return gagal(res)
        val arr = res.body.optJSONArray("notifications")
        val list = if (arr == null) emptyList() else (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            AdminNotification(
                id = o.optString("id"),
                type = o.optString("type"),
                title = o.optString("title"),
                message = o.optString("message"),
                timeMillis = o.optLong("time", 0L)
            )
        }
        return Result.success(list)
    }

    /** Waktu notifikasi terakhir yang sudah dilihat admin (disimpan di HP). */
    var lastSeenMillis: Long
        get() = prefs.getLong("notif_seen", 0L)
        set(value) {
            prefs.edit().putLong("notif_seen", value).apply()
        }

    // ------------------------------------------------------------ akun sendiri
    /** Ambil ulang data akun admin dari server lalu simpan ke sesi. */
    suspend fun me(): Result<ApiUser> {
        val token = session.token ?: return belumLogin()
        val res = ApiClient.request("GET", "/api/me", token = token)
        if (!res.isSuccess) return gagal(res)
        val o = res.body.getJSONObject("user")
        val user = ApiUser(
            id = o.getLong("id"),
            username = o.optString("username"),
            fullName = o.optString("full_name"),
            email = o.optString("email"),
            phone = if (o.isNull("phone")) "" else o.optString("phone"),
            photoUrl = if (o.isNull("photo_url")) null else o.optString("photo_url"),
            role = o.optString("role", "user")
        )
        session.saveUser(user)
        return Result.success(user)
    }

    // ------------------------------------------------------------ bantuan
    private fun toJson(input: AdminUserInput) = JSONObject()
        .put("username", input.username)
        .put("full_name", input.fullName)
        .put("email", input.email)
        .put("phone", input.phone)

    private fun parseUser(o: JSONObject) = AdminUser(
        id = o.getLong("id"),
        username = o.optString("username"),
        fullName = o.optString("full_name"),
        email = o.optString("email"),
        phone = if (o.isNull("phone")) "" else o.optString("phone"),
        photoUrl = if (o.isNull("photo_url")) null else o.optString("photo_url"),
        role = o.optString("role", "user"),
        viaGoogle = o.optBoolean("via_google", false),
        hasPassword = o.optBoolean("has_password", false),
        createdMillis = o.optLong("created", 0L),
        totalRequest = o.optInt("total_request", 0),
        jenisNasabah = o.optString("jenis_nasabah", "BUKAN").ifBlank { "BUKAN" }
    )

    private fun <T> gagal(res: ApiClient.Response): Result<T> =
        Result.failure(ApiException(res.message, res.code))

    private fun <T> belumLogin(): Result<T> =
        Result.failure(ApiException("Sesi tidak valid, silakan login ulang", 401))
}
