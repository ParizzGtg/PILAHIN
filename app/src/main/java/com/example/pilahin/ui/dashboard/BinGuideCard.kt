package com.example.pilahin.ui.dashboard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dangerous
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Recycling
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pilahin.data.WasteCategory
import com.example.pilahin.ui.common.InfoCard
import com.example.pilahin.ui.theme.TextDark
import com.example.pilahin.ui.theme.TextMuted

private fun WasteCategory.binColor(): Color = when (this) {
    WasteCategory.ORGANIK -> Color(0xFF43A047)
    WasteCategory.ANORGANIK -> Color(0xFFFBC02D)
    WasteCategory.B3 -> Color(0xFFE53935)
    WasteCategory.RESIDU -> Color(0xFF78909C)
}

private fun WasteCategory.binWord(): String = when (this) {
    WasteCategory.ORGANIK -> "Hijau"
    WasteCategory.ANORGANIK -> "Kuning"
    WasteCategory.B3 -> "Merah"
    WasteCategory.RESIDU -> "Abu-abu"
}

private fun WasteCategory.binIcon(): ImageVector = when (this) {
    WasteCategory.ORGANIK -> Icons.Rounded.Eco
    WasteCategory.ANORGANIK -> Icons.Rounded.Recycling
    WasteCategory.B3 -> Icons.Rounded.Dangerous
    WasteCategory.RESIDU -> Icons.Rounded.DeleteOutline
}

private fun WasteCategory.onBin(): Color =
    if (this == WasteCategory.ANORGANIK) Color(0xFF3A2F00) else Color.White

@Composable
fun BinGuideCard(modifier: Modifier = Modifier) {
    var selected by remember { mutableStateOf(WasteCategory.ANORGANIK) }

    InfoCard(modifier = modifier) {
        Text("Panduan warna tong", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextDark)
        Text("Ketuk tong untuk melihat contohnya.", fontSize = 12.sp, color = TextMuted)
        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            WasteCategory.entries.forEach { c ->
                BinItem(c, c == selected) { selected = c }
            }
        }

        Spacer(Modifier.height(12.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(selected.binColor().copy(alpha = 0.16f))
                .padding(12.dp)
        ) {
            Text(
                text = "Tong ${selected.binWord()} • ${selected.label}",
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                color = TextDark
            )
            Text(selected.description, fontSize = 12.sp, color = TextDark, lineHeight = 17.sp)
            Spacer(Modifier.height(2.dp))
            Text("Contoh: ${selected.example}", fontSize = 12.sp, color = TextMuted, lineHeight = 17.sp)
        }
    }
}

@Composable
private fun BinItem(category: WasteCategory, selected: Boolean, onClick: () -> Unit) {
    val color = category.binColor()
    val dark = lerp(color, Color.Black, 0.22f)

    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) color.copy(alpha = 0.16f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(modifier = Modifier.size(width = 58.dp, height = 66.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(width = 58.dp, height = 66.dp)) {
                val w = size.width
                val h = size.height
                // badan tong
                val body = Path().apply {
                    moveTo(w * 0.10f, h * 0.26f)
                    lineTo(w * 0.90f, h * 0.26f)
                    lineTo(w * 0.80f, h)
                    lineTo(w * 0.20f, h)
                    close()
                }
                drawPath(body, color)
                // alur vertikal
                listOf(0.38f, 0.5f, 0.62f).forEach { x ->
                    drawLine(
                        Color.White.copy(alpha = 0.3f),
                        Offset(w * x, h * 0.34f),
                        Offset(w * (0.5f + (x - 0.5f) * 0.8f), h * 0.92f),
                        strokeWidth = 2.dp.toPx()
                    )
                }
                // tutup dan gagang
                drawRoundRect(
                    dark, Offset(w * 0.04f, h * 0.10f), Size(w * 0.92f, h * 0.16f),
                    CornerRadius(5.dp.toPx())
                )
                drawRoundRect(
                    dark, Offset(w * 0.34f, 0f), Size(w * 0.32f, h * 0.12f),
                    CornerRadius(4.dp.toPx())
                )
            }
            Icon(
                imageVector = category.binIcon(),
                contentDescription = null,
                tint = category.onBin(),
                modifier = Modifier.padding(top = 18.dp).size(24.dp)
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = category.label,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
            color = TextDark,
            textAlign = TextAlign.Center
        )
        Text(category.binWord(), fontSize = 10.sp, color = TextMuted)
    }
}