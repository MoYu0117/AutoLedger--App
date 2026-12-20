package com.xtgxiso.autoledger.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.xtgxiso.autoledger.ui.theme.PageBg

// 光斑随窗口大小定位，滚动时背景不跟着列表走。
fun Modifier.lightField() = drawWithCache {
    fun light(x: Float, y: Float, radius: Float, color: Color) =
        Brush.radialGradient(listOf(color, color.copy(alpha = 0f)),
            Offset(size.width * x, size.height * y), size.minDimension * radius)
    val lights = listOf(
        light(0.06f, 0.06f, 0.88f, Color(0xABB4CCFF)),
        light(0.94f, 0.18f, 0.82f, Color(0xAACBB5FF)),
        light(0.95f, 0.52f, 0.70f, Color(0x95FFD9DA)),
        light(0.12f, 0.74f, 0.72f, Color(0x999DCCFF)),
        light(0.77f, 1.03f, 0.74f, Color(0x9CCAB8FF)),
    )
    onDrawBehind {
        drawRect(PageBg)
        lights.forEach { drawRect(it) }
    }
}

private val rim = Brush.linearGradient(listOf(Color.White, Color(0x66FFFFFF), Color(0xF5FFFFFF)))
private val face = Brush.linearGradient(listOf(Color(0xE6FFFFFF), Color(0xA6FFFFFF), Color(0xC8FFFFFF)))

fun Modifier.glass(
    shape: Shape = RoundedCornerShape(24.dp),
    tint: Brush = face,
    elevated: Boolean = true,
): Modifier {
    val base = if (elevated) outerGlow(shape) else this
    return base.clip(shape).background(tint).border(1.1.dp, rim, shape)
}

// 系统投影会透过半透明表面，在卡片里留下深色矩形。只绘制轮廓外的渐消光晕。
fun Modifier.outerGlow(shape: Shape) = drawWithCache {
    val boundary = Path().apply { addOutline(shape.createOutline(size, layoutDirection, this@drawWithCache)) }
    val glow = Brush.horizontalGradient(listOf(Color(0x065580EA), Color(0x069667DC)))
    val radius = minOf(24.dp.toPx(), size.height / 2)
    onDrawBehind {
        clipPath(boundary, ClipOp.Difference) {
            for (step in 1..10) {
                val spread = step.dp.toPx()
                drawRoundRect(glow, Offset(-spread, 4.dp.toPx() - spread * 0.6f),
                    Size(size.width + spread * 2, size.height + spread * 1.5f),
                    CornerRadius(radius + spread))
            }
        }
    }
}
