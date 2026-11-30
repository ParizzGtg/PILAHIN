package com.example.pilahin.ui.scan

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pilahin.data.Detection
import com.example.pilahin.data.DetectionFrame
import com.example.pilahin.ui.common.color
import kotlin.math.max

/**
 * Menggambar kotak + label di atas preview kamera (mode FILL_CENTER).
 * Objek yang sedang dianalisis (target) digambar tebal; yang lain tipis dan redup.
 * Ketuk sebuah kotak untuk menjadikannya target.
 */
@Composable
fun DetectionOverlay(
    frame: DetectionFrame?,
    target: Detection?,
    onSelect: (Detection) -> Unit,
    modifier: Modifier = Modifier
) {
    val measurer = rememberTextMeasurer()
    val colors = frame?.items?.map { it.category.color() } ?: emptyList()

    Canvas(
        modifier.pointerInput(frame) {
            detectTapGestures { tap ->
                val f = frame ?: return@detectTapGestures
                if (f.width <= 0 || f.height <= 0) return@detectTapGestures
                val scale = max(size.width.toFloat() / f.width, size.height.toFloat() / f.height)
                val dx = (f.width * scale - size.width) / 2f
                val dy = (f.height * scale - size.height) / 2f
                val nx = (tap.x + dx) / (f.width * scale)
                val ny = (tap.y + dy) / (f.height * scale)
                // Kalau kotak saling menumpuk, pilih yang paling kecil (objek di depan)
                f.items
                    .filter { nx in it.left..it.right && ny in it.top..it.bottom }
                    .minByOrNull { it.area }
                    ?.let(onSelect)
            }
        }
    ) {
        if (frame == null || frame.width <= 0 || frame.height <= 0) return@Canvas
        val scale = max(size.width / frame.width, size.height / frame.height)
        val dx = (frame.width * scale - size.width) / 2f
        val dy = (frame.height * scale - size.height) / 2f

        // Gambar target paling akhir supaya berada di lapisan atas
        val order = frame.items.indices.sortedBy { if (frame.items[it] == target) 1 else 0 }

        order.forEach { i ->
            val d = frame.items[i]
            val isTarget = d == target
            val base = colors.getOrElse(i) { Color.White }
            val color = if (isTarget) base else base.copy(alpha = 0.55f)

            val l = d.left * frame.width * scale - dx
            val t = d.top * frame.height * scale - dy
            val r = d.right * frame.width * scale - dx
            val b = d.bottom * frame.height * scale - dy
            if (r <= l || b <= t) return@forEach

            drawRoundRect(
                color = color,
                topLeft = Offset(l, t),
                size = Size(r - l, b - t),
                cornerRadius = CornerRadius(8.dp.toPx()),
                style = Stroke(width = (if (isTarget) 5.dp else 2.dp).toPx())
            )

            val percent = (d.confidence * 100).toInt()
            val text = if (isTarget) "Dianalisis • ${d.label} $percent% • ${d.category.label}"
            else "${d.label} $percent%"
            val layout = measurer.measure(
                text,
                TextStyle(
                    color = Color.White,
                    fontSize = if (isTarget) 12.sp else 10.sp,
                    fontWeight = FontWeight.Bold
                )
            )
            val padX = 6.dp.toPx()
            val padY = 3.dp.toPx()
            val boxW = layout.size.width + padX * 2
            val boxH = layout.size.height + padY * 2
            val top = (t - boxH).coerceAtLeast(0f)
            val left = l.coerceIn(0f, (size.width - boxW).coerceAtLeast(0f))
            drawRoundRect(
                color = color,
                topLeft = Offset(left, top),
                size = Size(boxW, boxH),
                cornerRadius = CornerRadius(6.dp.toPx())
            )
            drawText(layout, topLeft = Offset(left + padX, top + padY))
        }
    }
}