package com.example.pilahin.data

import android.content.Context
import java.text.NumberFormat
import java.util.Locale
import org.json.JSONObject

/** Kelompok di daftar harga bank sampah. Nama enum sama dengan kolom `kelompok` di database. */
enum class KelompokSampah(val label: String, val satuanBawaan: String) {
    PLASTIK("Plastik", "kg"),
    LOGAM("Logam", "kg"),
    KERTAS("Kertas", "kg"),
    BOTOL_KACA("Botol Kaca", "pcs"),
    MINYAK_JELANTAH("Minyak Jelantah", "kg");

    companion object {
        fun dari(kode: String): KelompokSampah =
            entries.firstOrNull { it.name.equals(kode, ignoreCase = true) } ?: PLASTIK
    }
}

/** Satu baris tabel `harga_sampah`. Harga dalam rupiah per [satuan]. [no] = nomor urut 1, 2, 3, ... */
data class HargaSampah(
    val id: Long,
    val no: Int,
    val nama: String,
    val kelompok: KelompokSampah,
    val contoh: String,
    val harga: Long,
    val satuan: String,
    val diubahPada: String?
)

/** Isian form tambah / ubah harga. */
data class HargaInput(
    val nama: String,
    val kelompok: KelompokSampah,
    val contoh: String,
    val harga: Long,
    val satuan: String
)

private val rupiahFormat: NumberFormat = NumberFormat.getIntegerInstance(Locale("id", "ID"))

/** 4000 -> "Rp 4.000" */
fun formatRupiah(nilai: Long): String = "Rp " + rupiahFormat.format(nilai)

/** Ambil, tambah, ubah, dan hapus daftar harga sampah lewat server. */
class HargaSampahRepository(context: Context) {

    private val session = SessionManager(context.applicationContext)

    /** Hasil: daftar harga dan waktu terakhir diperbarui (bisa null). */
    suspend fun daftar(): Result<Pair<List<HargaSampah>, String?>> {
        val res = ApiClient.request("GET", "/api/harga-sampah", token = session.token)
        if (!res.isSuccess) return gagal(res)
        val arr = res.body.optJSONArray("items")
        val items = if (arr == null) emptyList() else (0 until arr.length()).map { parse(arr.getJSONObject(it)) }
        val diperbarui = if (res.body.isNull("diperbarui")) null else res.body.optString("diperbarui")
        return Result.success(items to diperbarui)
    }

    suspend fun tambah(input: HargaInput): Result<HargaSampah> {
        val token = session.token ?: return belumLogin()
        val res = ApiClient.request("POST", "/api/admin/harga-sampah", toJson(input), token)
        return if (res.isSuccess) Result.success(parse(res.body.getJSONObject("item"))) else gagal(res)
    }

    suspend fun ubah(id: Long, input: HargaInput): Result<HargaSampah> {
        val token = session.token ?: return belumLogin()
        val res = ApiClient.request("PUT", "/api/admin/harga-sampah/$id", toJson(input), token)
        return if (res.isSuccess) Result.success(parse(res.body.getJSONObject("item"))) else gagal(res)
    }

    suspend fun hapus(id: Long): Result<Unit> {
        val token = session.token ?: return belumLogin()
        val res = ApiClient.request("DELETE", "/api/admin/harga-sampah/$id", token = token)
        return if (res.isSuccess) Result.success(Unit) else gagal(res)
    }

    private fun toJson(input: HargaInput) = JSONObject()
        .put("nama", input.nama)
        .put("kelompok", input.kelompok.name)
        .put("contoh", input.contoh)
        .put("harga", input.harga)
        .put("satuan", input.satuan)

    private fun parse(o: JSONObject) = HargaSampah(
        id = o.getLong("id"),
        no = o.optInt("no", 0),
        nama = o.getString("nama"),
        kelompok = KelompokSampah.dari(o.getString("kelompok")),
        contoh = if (o.isNull("contoh")) "" else o.optString("contoh"),
        harga = o.getLong("harga"),
        satuan = o.optString("satuan", "kg"),
        diubahPada = if (o.isNull("diubah_pada")) null else o.optString("diubah_pada")
    )

    private fun <T> gagal(res: ApiClient.Response): Result<T> =
        Result.failure(ApiException(res.message, res.code))

    private fun <T> belumLogin(): Result<T> =
        Result.failure(ApiException("Sesi tidak valid, silakan login ulang", 401))
}
