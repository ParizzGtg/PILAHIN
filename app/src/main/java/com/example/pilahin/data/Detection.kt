package com.example.pilahin.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import java.io.File
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class Detection(
    val label: String,
    val category: WasteCategory,
    val confidence: Float,
    val left: Float,   // semua koordinat 0..1 terhadap frame yang dikirim
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    val centerX: Float get() = (left + right) / 2f
    val centerY: Float get() = (top + bottom) / 2f
    val area: Float get() = (right - left).coerceAtLeast(0f) * (bottom - top).coerceAtLeast(0f)
}

data class DetectionFrame(val items: List<Detection>, val width: Int, val height: Int)

/** Pilih objek yang paling layak dianalisis: yakin, besar, dan dekat tengah bingkai. */
fun autoTarget(items: List<Detection>): Detection? =
    items.maxByOrNull { d ->
        val dist = abs(d.centerX - 0.5f) + abs(d.centerY - 0.5f) // 0..1
        d.confidence * 0.5f + d.area.coerceAtMost(0.5f) * 0.5f + (1f - dist) * 0.25f
    }

/** Cari objek di frame baru yang paling dekat dengan objek yang dipilih pengguna. */
fun matchPinned(items: List<Detection>, pinned: Detection): Detection? =
    items
        .map { it to (abs(it.centerX - pinned.centerX) + abs(it.centerY - pinned.centerY)) }
        .filter { it.second < 0.30f }
        .minByOrNull { it.second }
        ?.first

/**
 * Potong foto sesuai kotak objek (ditambah margin). Kalau gagal atau hasilnya
 * terlalu kecil, kembalikan foto asli supaya aplikasi tidak macet.
 */
suspend fun cropToDetection(
    context: Context,
    source: File,
    d: Detection,
    margin: Float = 0.12f
): File = withContext(Dispatchers.IO) {
    try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(source.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext source

        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= 2048) sample *= 2
        val decoded = BitmapFactory.decodeFile(
            source.absolutePath,
            BitmapFactory.Options().apply { inSampleSize = sample }
        ) ?: return@withContext source

        val rotation = runCatching {
            when (ExifInterface(source.absolutePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL
            )) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        }.getOrDefault(0f)

        val upright = if (rotation != 0f) {
            Bitmap.createBitmap(
                decoded, 0, 0, decoded.width, decoded.height,
                Matrix().apply { postRotate(rotation) }, true
            ).also { decoded.recycle() }
        } else decoded

        val bw = d.right - d.left
        val bh = d.bottom - d.top
        val l = ((d.left - bw * margin).coerceAtLeast(0f) * upright.width).toInt()
        val t = ((d.top - bh * margin).coerceAtLeast(0f) * upright.height).toInt()
        val r = ((d.right + bw * margin).coerceAtMost(1f) * upright.width).toInt()
        val b = ((d.bottom + bh * margin).coerceAtMost(1f) * upright.height).toInt()
        val w = r - l
        val h = b - t
        if (w < 64 || h < 64) {
            upright.recycle()
            return@withContext source
        }

        val cropped = Bitmap.createBitmap(upright, l, t, w, h)
        val out = File(context.cacheDir, "crop_${System.currentTimeMillis()}.jpg")
        out.outputStream().use { cropped.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        cropped.recycle()
        if (upright !== cropped) upright.recycle()
        out
    } catch (e: Exception) {
        source
    }
}

class DetectionRepository(context: Context) {

    private val session = SessionManager(context.applicationContext)

    suspend fun detect(jpeg: ByteArray, width: Int, height: Int): Result<List<Detection>> {
        val token = session.token ?: return Result.failure(ApiException("Sesi berakhir", 401))
        val res = ApiClient.uploadImage("/api/detect", "image", "frame.jpg", jpeg, token)
        if (!res.isSuccess) return Result.failure(ApiException(res.message, res.code))
        val arr = res.body.optJSONArray("detections")
            ?: res.body.optJSONArray("objects")
            ?: res.body.optJSONObject("result")?.optJSONArray("detections")
        return Result.success(parse(arr, width, height))
    }

    private fun parse(arr: JSONArray?, w: Int, h: Int): List<Detection> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            runCatching { one(arr.getJSONObject(i), w, h) }.getOrNull()
        }
    }

    private fun one(o: JSONObject, w: Int, h: Int): Detection? {
        val box = o.optJSONArray("box") ?: o.optJSONArray("bbox") ?: return null
        if (box.length() < 4) return null
        var v = (0 until 4).map { box.optDouble(it).toFloat() }
        // Kalau server mengirim piksel, ubah jadi 0..1
        if (v.any { it > 1.5f }) v = listOf(v[0] / w, v[1] / h, v[2] / w, v[3] / h)
        val category = runCatching { WasteCategory.valueOf(o.getString("category").uppercase()) }
            .getOrDefault(WasteCategory.RESIDU)
        val d = Detection(
            label = o.optString("label").ifBlank { o.optString("name", category.label) },
            category = category,
            confidence = o.optDouble("confidence", 0.0).toFloat(),
            left = v[0].coerceIn(0f, 1f),
            top = v[1].coerceIn(0f, 1f),
            right = v[2].coerceIn(0f, 1f),
            bottom = v[3].coerceIn(0f, 1f)
        )
        // Kotak yang hampir menutupi seluruh frame bukan objek tunggal (kotak cadangan server)
        if (d.area > MAX_AREA) return null
        return d
    }

    private companion object {
        const val MAX_AREA = 0.85f
    }
}