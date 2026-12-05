package com.example.pilahin.data

import android.content.Context
import org.json.JSONObject

/**
 * Nasabah Bank Sampah Pusat.
 *
 * Syarat dari mitra: yang boleh menjadi nasabah Pusat (dan minta dijemput) hanya bank sampah
 * unit/sektoral yang punya SK keputusan pembentukan pengurus dari kelurahan. Warga biasa
 * menyetor ke bank sampah unit/sektoral terdekat.
 *
 * Server: GET /api/nasabah, POST /api/nasabah/pengajuan,
 *         GET/POST /api/admin/pengajuan, PUT /api/admin/users/{id}/nasabah
 */
data class Pengajuan(
    val id: String,
    val namaBankSampah: String,
    val jenis: String,             // UNIT / SEKTORAL
    val namaKetua: String,
    val alamat: String,
    val kelurahan: String,
    val kecamatan: String,
    val noSk: String,
    val tanggalSk: String,         // YYYY-MM-DD atau kosong
    val status: String,            // MENUNGGU / DISETUJUI / DITOLAK
    val catatanAdmin: String,
    val dibuatMillis: Long,
    // Hanya terisi di daftar admin
    val pemohon: String = "",
    val emailPemohon: String = "",
    val hpPemohon: String = "",
    val skUrl: String = ""
) {
    val jenisLabel: String get() = if (jenis == "SEKTORAL") "Bank sampah sektoral" else "Bank sampah unit"
}

data class NasabahInfo(
    val jenisNasabah: String = "BUKAN",   // BUKAN / UNIT
    val pengajuan: Pengajuan? = null,
    val loaded: Boolean = false            // false = belum pernah berhasil dicek ke server
) {
    /** Hanya bank sampah unit/sektoral yang terverifikasi yang boleh minta dijemput. */
    val bolehJemput: Boolean get() = jenisNasabah == "UNIT"
    val menungguVerifikasi: Boolean get() = pengajuan?.status == "MENUNGGU"
}

/** Isian form pengajuan bank sampah sebagai nasabah Pusat. */
data class PengajuanInput(
    val namaBankSampah: String,
    val jenis: String,
    val namaKetua: String,
    val alamat: String,
    val kelurahan: String,
    val kecamatan: String,
    val noSk: String,
    val tanggalSk: String
)

class NasabahRepository(context: Context) {

    private val session = SessionManager(context)
    private val prefs = context.applicationContext
        .getSharedPreferences("pilahin_nasabah", Context.MODE_PRIVATE)

    /** Status terakhir yang tersimpan di HP (untuk tampilan awal sebelum server menjawab). */
    fun cached(): NasabahInfo {
        val jenis = prefs.getString(key(), null) ?: return NasabahInfo()
        return NasabahInfo(jenisNasabah = jenis, loaded = true)
    }

    private fun key() = "jenis_" + session.username

    // ------------------------------------------------------------ pengguna
    suspend fun status(): Result<NasabahInfo> {
        val token = session.token ?: return belumLogin()
        val res = ApiClient.request("GET", "/api/nasabah", token = token)
        if (!res.isSuccess) return gagal(res)
        val jenis = res.body.optString("jenis_nasabah", "BUKAN").ifBlank { "BUKAN" }
        prefs.edit().putString(key(), jenis).apply()
        val p = res.body.optJSONObject("pengajuan")
        return Result.success(NasabahInfo(jenis, p?.let { parsePengajuan(it) }, loaded = true))
    }

    suspend fun ajukan(input: PengajuanInput, fotoSkJpeg: ByteArray): Result<Pengajuan> {
        val token = session.token ?: return belumLogin()
        val fields = mapOf(
            "nama_bank_sampah" to input.namaBankSampah,
            "jenis" to input.jenis,
            "nama_ketua" to input.namaKetua,
            "alamat" to input.alamat,
            "kelurahan" to input.kelurahan,
            "kecamatan" to input.kecamatan,
            "no_sk" to input.noSk,
            "tanggal_sk" to input.tanggalSk
        )
        val res = ApiClient.uploadForm("/api/nasabah/pengajuan", fields, "sk", "sk.jpg", fotoSkJpeg, token)
        if (!res.isSuccess) return gagal(res)
        return Result.success(parsePengajuan(res.body.getJSONObject("pengajuan")))
    }

    // --------------------------------------------------------------- admin
    suspend fun daftarPengajuan(): Result<List<Pengajuan>> {
        val token = session.token ?: return belumLogin()
        val res = ApiClient.request("GET", "/api/admin/pengajuan", token = token)
        if (!res.isSuccess) return gagal(res)
        val arr = res.body.optJSONArray("pengajuan")
        val list = if (arr == null) emptyList()
        else (0 until arr.length()).map { parsePengajuan(arr.getJSONObject(it)) }
        return Result.success(list)
    }

    /** aksi = "SETUJUI" atau "TOLAK" (catatan wajib saat menolak). */
    suspend fun proses(id: String, aksi: String, catatan: String): Result<Unit> {
        val token = session.token ?: return belumLogin()
        val body = JSONObject().put("aksi", aksi).put("catatan", catatan)
        val res = ApiClient.request("POST", "/api/admin/pengajuan/$id", body, token)
        return if (res.isSuccess) Result.success(Unit) else gagal(res)
    }

    /** Ubah status nasabah satu akun secara manual: "UNIT" atau "BUKAN". */
    suspend fun ubahJenis(userId: Long, jenis: String): Result<Unit> {
        val token = session.token ?: return belumLogin()
        val body = JSONObject().put("jenis_nasabah", jenis)
        val res = ApiClient.request("PUT", "/api/admin/users/$userId/nasabah", body, token)
        return if (res.isSuccess) Result.success(Unit) else gagal(res)
    }

    /** Token login, untuk memuat foto SK (hanya admin yang boleh). */
    val token: String? get() = session.token

    // ------------------------------------------------------------ bantuan
    private fun parsePengajuan(o: JSONObject) = Pengajuan(
        id = o.optString("id"),
        namaBankSampah = o.optString("nama_bank_sampah"),
        jenis = o.optString("jenis", "UNIT"),
        namaKetua = o.optString("nama_ketua"),
        alamat = o.optString("alamat"),
        kelurahan = o.optString("kelurahan"),
        kecamatan = o.optString("kecamatan"),
        noSk = o.optString("no_sk"),
        tanggalSk = o.optString("tanggal_sk"),
        status = o.optString("status", "MENUNGGU"),
        catatanAdmin = o.optString("catatan_admin"),
        dibuatMillis = o.optLong("dibuat", 0L),
        pemohon = o.optString("pemohon"),
        emailPemohon = o.optString("email_pemohon"),
        hpPemohon = o.optString("hp_pemohon"),
        skUrl = o.optString("sk_url")
    )

    private fun <T> gagal(res: ApiClient.Response): Result<T> =
        Result.failure(ApiException(res.message, res.code))

    private fun <T> belumLogin(): Result<T> =
        Result.failure(ApiException("Sesi tidak valid, silakan login ulang", 401))
}
