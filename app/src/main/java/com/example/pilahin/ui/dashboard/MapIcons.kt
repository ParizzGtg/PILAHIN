package com.example.pilahin.ui.dashboard

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable

// Ikon peta buatan sendiri (tanpa file gambar).
// Pin hijau berbentuk tetes dengan simbol tempat sampah, ujung bawah = titik lokasi.

private const val PIN_HIJAU = 0xFF1B4D2E.toInt()   // GreenDark
private const val PIN_LIME = 0xFFB9F56B.toInt()    // Lime
private const val PUTIH = 0xFFFFFFFF.toInt()
private const val BAYANGAN = 0x66000000

/** Pin bank sampah. Pakai dengan setAnchor(ANCHOR_CENTER, ANCHOR_BOTTOM). */
internal fun bankPinDrawable(context: Context, lebarDp: Float = 40f): Drawable {
    val d = context.resources.displayMetrics.density
    val pad = 3f * d                          // ruang untuk bayangan
    val w = lebarDp * d
    val h = w * 1.35f
    val bmp = Bitmap.createBitmap((w + pad * 2).toInt(), (h + pad * 2).toInt(), Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)

    val cx = pad + w / 2f
    val r = w / 2f
    val cy = pad + r
    val ujungY = pad + h

    // Bentuk tetes: lingkaran atas + segitiga ke bawah
    val pin = Path().apply {
        addCircle(cx, cy, r, Path.Direction.CW)
        val segitiga = Path().apply {
            moveTo(cx - r * 0.82f, cy + r * 0.55f)
            lineTo(cx + r * 0.82f, cy + r * 0.55f)
            lineTo(cx, ujungY)
            close()
        }
        op(segitiga, Path.Op.UNION)
    }

    val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    // Garis tepi putih tebal + bayangan supaya kontras di atas peta
    paint.style = Paint.Style.FILL_AND_STROKE
    paint.strokeWidth = 3f * d
    paint.strokeJoin = Paint.Join.ROUND
    paint.color = PUTIH
    paint.setShadowLayer(3f * d, 0f, 1.5f * d, BAYANGAN)
    c.drawPath(pin, paint)
    paint.clearShadowLayer()

    // Isi hijau
    paint.style = Paint.Style.FILL
    paint.color = PIN_HIJAU
    c.drawPath(pin, paint)

    // Lingkaran dalam lime
    paint.color = PIN_LIME
    c.drawCircle(cx, cy, r * 0.62f, paint)

    // Simbol tempat sampah (hijau tua)
    paint.color = PIN_HIJAU
    val s = r * 0.62f
    // tutup
    c.drawRoundRect(RectF(cx - s * 0.55f, cy - s * 0.52f, cx + s * 0.55f, cy - s * 0.36f), s * 0.06f, s * 0.06f, paint)
    // pegangan tutup
    c.drawRect(RectF(cx - s * 0.16f, cy - s * 0.64f, cx + s * 0.16f, cy - s * 0.5f), paint)
    // badan (trapesium)
    val badan = Path().apply {
        moveTo(cx - s * 0.44f, cy - s * 0.28f)
        lineTo(cx + s * 0.44f, cy - s * 0.28f)
        lineTo(cx + s * 0.34f, cy + s * 0.58f)
        lineTo(cx - s * 0.34f, cy + s * 0.58f)
        close()
    }
    c.drawPath(badan, paint)
    // garis-garis badan (lime)
    paint.color = PIN_LIME
    paint.style = Paint.Style.STROKE
    paint.strokeWidth = s * 0.09f
    paint.strokeCap = Paint.Cap.ROUND
    for (dx in floatArrayOf(-0.17f, 0f, 0.17f)) {
        c.drawLine(cx + s * dx, cy - s * 0.12f, cx + s * dx * 0.85f, cy + s * 0.42f, paint)
    }

    return BitmapDrawable(context.resources, bmp)
}

/** Titik lokasi pengguna: biru dengan tepi putih dan lingkaran transparan. Anchor tengah. */
internal fun userDotDrawable(context: Context, ukuranDp: Float = 30f): Drawable {
    val d = context.resources.displayMetrics.density
    val size = (ukuranDp * d).toInt()
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    val cx = size / 2f
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    paint.color = 0x332F80ED              // halo biru transparan
    c.drawCircle(cx, cx, cx, paint)
    paint.color = PUTIH
    paint.setShadowLayer(2f * d, 0f, 1f * d, BAYANGAN)
    c.drawCircle(cx, cx, cx * 0.55f, paint)
    paint.clearShadowLayer()
    paint.color = 0xFF2F80ED.toInt()
    c.drawCircle(cx, cx, cx * 0.4f, paint)

    return BitmapDrawable(context.resources, bmp)
}
