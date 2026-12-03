package com.example.pilahin.ui.dashboard

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import com.example.pilahin.R

private val logoCache = HashMap<Int, Bitmap?>()

private fun loadLogo(context: Context, targetPx: Int): Bitmap? =
    logoCache.getOrPut(targetPx) {
        runCatching {
            val res = context.resources
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeResource(res, R.drawable.logo_pilahin, bounds)
            var sample = 1
            while (bounds.outWidth / (sample * 2) >= targetPx &&
                bounds.outHeight / (sample * 2) >= targetPx
            ) sample *= 2
            BitmapFactory.decodeResource(
                res, R.drawable.logo_pilahin,
                BitmapFactory.Options().apply { inSampleSize = sample }
            )
        }.getOrNull()
    }

/** Pin bank sampah dengan logo PILAHIN di tengah. */
fun pilahinPinDrawable(context: Context, widthDp: Float = 34f): Drawable {
    val density = context.resources.displayMetrics.density
    val w = (widthDp * density).toInt().coerceAtLeast(24)
    val h = (w * 1.3f).toInt()
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    val p = Paint(Paint.ANTI_ALIAS_FLAG)
    val r = w / 2f

    // Badan pin: lingkaran + ujung runcing
    p.color = 0xFF1B5E20.toInt()
    c.drawCircle(r, r, r, p)
    val tip = Path().apply {
        moveTo(r - r * 0.78f, r + r * 0.55f)
        lineTo(r, h.toFloat())
        lineTo(r + r * 0.78f, r + r * 0.55f)
        close()
    }
    c.drawPath(tip, p)

    // Cakram putih
    p.color = 0xFFFFFFFF.toInt()
    c.drawCircle(r, r, r * 0.74f, p)

    // Logo PILAHIN di dalam lingkaran
    val inner = r * 0.62f
    val logo = loadLogo(context, (inner * 2).toInt())
    if (logo != null) {
        val scale = minOf(inner * 2 / logo.width, inner * 2 / logo.height)
        val lw = logo.width * scale
        val lh = logo.height * scale
        val dest = RectF(r - lw / 2, r - lh / 2, r + lw / 2, r + lh / 2)
        val clip = Path().apply { addCircle(r, r, inner, Path.Direction.CW) }
        c.save()
        c.clipPath(clip)
        c.drawBitmap(logo, null, dest, Paint(Paint.FILTER_BITMAP_FLAG))
        c.restore()
    } else {
        p.color = 0xFFB8F56B.toInt()
        c.drawCircle(r, r, inner, p)
    }
    return BitmapDrawable(context.resources, bmp)
}

/** Titik lokasi pengguna ala Google Maps: titik biru, cincin putih, lingkaran halus. */
fun googleUserDotDrawable(context: Context, sizeDp: Float = 32f): Drawable {
    val density = context.resources.displayMetrics.density
    val s = (sizeDp * density).toInt().coerceAtLeast(20)
    val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    val p = Paint(Paint.ANTI_ALIAS_FLAG)
    val r = s / 2f
    p.color = 0x332F80ED
    c.drawCircle(r, r, r, p)
    p.color = 0xFFFFFFFF.toInt()
    c.drawCircle(r, r, r * 0.55f, p)
    p.color = 0xFF2F80ED.toInt()
    c.drawCircle(r, r, r * 0.42f, p)
    return BitmapDrawable(context.resources, bmp)
}