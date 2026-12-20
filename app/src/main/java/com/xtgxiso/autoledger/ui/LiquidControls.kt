package com.xtgxiso.autoledger.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.xtgxiso.autoledger.ui.theme.*
import kotlin.math.abs

// 前后两端用不同的弹簧速度，位置差决定拉伸量，避免快速连点时指示器跳回起点。
@Composable
fun LiquidIndicator(index: Int, count: Int, color: Color) {
    val direction = androidx.compose.ui.platform.LocalLayoutDirection.current
    val front = animateFloatAsState(index.toFloat(), spring(0.75f, 520f), label = "前沿")
    val back = animateFloatAsState(index.toFloat(), spring(0.68f, 220f), label = "后沿")
    val fill by animateColorAsState(color, label = "指示器颜色")
    Box(
        Modifier.fillMaxWidth(1f / count).fillMaxHeight().graphicsLayer {
            val stretch = (abs(front.value - back.value) * 0.9f).coerceAtMost(0.44f)
            val center = (front.value + back.value) / 2f
            val position = center.coerceIn(stretch / 2f, count - 1f - stretch / 2f)
            translationX = position * size.width * if (direction == LayoutDirection.Rtl) -1 else 1
            scaleX = 1f + stretch
            scaleY = 1f - stretch * 0.31f
        }.clip(CircleShape).background(fill)
            .background(Brush.verticalGradient(listOf(Color.White.copy(0.10f), Color.Transparent)))
            .border(0.8.dp, Color.White.copy(0.32f), CircleShape)
    )
}

fun Modifier.liquidClick(onClick: () -> Unit): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale = animateFloatAsState(if (pressed) 0.91f else 1f, spring(0.46f, 640f), label = "按压回弹")
    graphicsLayer {
        scaleX = scale.value
        scaleY = 2f - scale.value
    }.clickable(source, indication = null, role = Role.Button, onClick = onClick)
}

@Composable
fun SegmentedTabs(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    onBand: Boolean = false,
    accent: Color = NavyPill,
) {
    val track = if (onBand) Color.White.copy(0.68f) else MaterialTheme.colorScheme.surfaceVariant
    Box(
        modifier.width((options.size * 78).dp).height(40.dp)
            .background(track, CircleShape).padding(3.dp)
    ) {
        LiquidIndicator(selected, options.size, accent)
        Row(Modifier.fillMaxSize().selectableGroup()) {
            options.forEachIndexed { index, label ->
                val active = index == selected
                val color by animateColorAsState(if (active) Color.White else TextSub, label = label)
                Box(
                    Modifier.weight(1f).fillMaxHeight().clip(CircleShape)
                        .selectable(active, role = Role.Tab) { onSelect(index) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(label, style = MaterialTheme.typography.labelLarge, color = color,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium, maxLines = 1)
                }
            }
        }
    }
}

@Composable
fun DirectionTabs(expense: Boolean, onChange: (Boolean) -> Unit) {
    SegmentedTabs(listOf("支出", "收入"), if (expense) 0 else 1, { onChange(it == 0) },
        accent = if (expense) ExpenseColor else IncomeColor)
}

@Composable
fun LiquidSwitch(checked: Boolean) {
    val track by animateColorAsState(if (checked) Accent else Color(0xFFD4D5E4), label = "开关")
    Box(Modifier.size(50.dp, 28.dp).background(track, CircleShape).padding(3.dp)) {
        LiquidIndicator(if (checked) 1 else 0, 2, Color.White)
    }
}
