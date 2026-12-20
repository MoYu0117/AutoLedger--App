package com.xtgxiso.autoledger.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.xtgxiso.autoledger.ui.theme.*
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlinx.coroutines.launch

private val rowHeight = 42.dp

@Composable
private fun Wheel(
    column: Int,
    items: IntRange,
    value: Int,
    unit: String,
    busy: MutableMap<Int, Boolean>,
    onChange: (Int) -> Unit,
) = key(items) {
    val scope = rememberCoroutineScope()
    val onUpdate by rememberUpdatedState(onChange)
    val state = rememberLazyListState((value - items.first).coerceIn(0, items.last - items.first))
    // 两端各留两个空行，第一项和最后一项都能准确停在中线。
    val center by remember(state) {
        derivedStateOf {
            val info = state.layoutInfo
            val mid = info.viewportSize.height / 2f
            val index = info.visibleItemsInfo.minByOrNull { abs(it.offset + it.size / 2f - mid) }?.index
            ((index ?: (state.firstVisibleItemIndex + 2)) - 2).coerceIn(0, items.last - items.first)
        }
    }
    DisposableEffect(state) { onDispose { busy.remove(column) } }
    LaunchedEffect(state) {
        snapshotFlow { state.isScrollInProgress }.collect { moving ->
            busy[column] = moving
            if (!moving) {
                val index = center
                if (state.firstVisibleItemIndex != index || state.firstVisibleItemScrollOffset > 0) {
                    state.scrollToItem(index)
                }
                onUpdate(items.first + index)
            }
        }
    }
    LazyColumn(
        state = state, flingBehavior = rememberSnapFlingBehavior(state),
        modifier = Modifier.fillMaxWidth().height(rowHeight * 5),
    ) {
        items(items.last - items.first + 5) { index ->
            val number = items.first + index - 2
            val distance = abs(index - 2 - center)
            val scale by animateFloatAsState(if (distance == 0) 1f else 0.79f, spring(0.64f, 520f), label = "滚轮")
            Box(
                Modifier.fillMaxWidth().height(rowHeight).clickable(enabled = number in items) {
                    scope.launch { state.animateScrollToItem(index - 2) }
                }, contentAlignment = Alignment.Center,
            ) {
                if (number in items) {
                    Text(number.toString().padStart(if (unit == "个月前") 1 else 2, '0') + unit,
                        modifier = Modifier.graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            alpha = if (distance > 1) 0.38f else 1f
                        },
                        fontSize = 19.sp, maxLines = 1,
                        fontWeight = if (distance == 0) FontWeight.Bold else FontWeight.Medium,
                        color = if (distance == 0) Accent else TextSub)
                }
            }
        }
    }
}

private data class WheelColumn(val range: IntRange, val value: Int, val unit: String, val change: (Int) -> Unit)

@Composable
private fun PickerPanel(
    title: String, preview: String, columns: List<WheelColumn>,
    onDismiss: () -> Unit, onConfirm: () -> Unit,
    shortcut: String = "", reset: () -> Unit = {}, confirmText: String = "确定",
) {
    var generation by remember { mutableIntStateOf(0) }
    val busy = remember { mutableStateMapOf<Int, Boolean>() }
    val rolling = busy.values.any { it }
    val scale by animateFloatAsState(if (rolling) 1.07f else 1f, spring(0.46f, 520f), label = "吸附")
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier.padding(18.dp).widthIn(max = 410.dp).fillMaxWidth()
                .glass(RoundedCornerShape(30.dp), Brush.linearGradient(listOf(
                    Color(0xFFFDFDFF), Color(0xFFF0EFFF), Color(0xFFF8F4FF))))
                .verticalScroll(rememberScrollState()).padding(20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleLarge, color = TextMain, fontWeight = FontWeight.Bold)
                    Text(preview, style = MaterialTheme.typography.bodyMedium, color = Accent)
                }
                if (shortcut.isNotEmpty()) PillButton(shortcut, { reset(); generation++ }, Color.White, Accent)
            }
            Spacer(Modifier.height(16.dp))
            Box(Modifier.fillMaxWidth().glass(RoundedCornerShape(22.dp), elevated = false).padding(6.dp),
                contentAlignment = Alignment.Center) {
                Box(Modifier.fillMaxWidth().height(rowHeight).graphicsLayer { scaleY = scale }
                    .background(Brush.horizontalGradient(listOf(Color(0xFFDCE7FF), Color(0xFFE9DFFF))), CircleShape))
                Row(Modifier.fillMaxWidth()) {
                    key(generation) {
                        columns.forEachIndexed { index, spec ->
                            Box(Modifier.weight(if (spec.unit == "年") 1.38f else 1f)) {
                                Wheel(index, spec.range, spec.value, spec.unit, busy, spec.change)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                listOf("取消", confirmText).forEachIndexed { i, label ->
                    val fill = if (i == 0) Color.White else if (rolling) Accent.copy(0.45f) else Accent
                    Box(Modifier.weight(1f).height(46.dp).background(fill, CircleShape)
                        .liquidClick { if (i == 0) onDismiss() else if (!rolling) onConfirm() },
                        contentAlignment = Alignment.Center) {
                        Text(label, color = if (i == 0) TextSub else Color.White, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
fun MonthPickerDialog(
    initial: YearMonth, minYear: Int = YearMonth.now().minusMonths(MAX_MONTHS - 1L).year,
    onDismiss: () -> Unit, onConfirm: (YearMonth) -> Unit,
) {
    val max = YearMonth.now()
    val min = max.minusMonths(MAX_MONTHS - 1L).coerceAtLeast(YearMonth.of(minYear, 1))
    var date by remember { mutableStateOf(initial.coerceIn(min, max)) }
    val first = if (date.year == min.year) min.monthValue else 1
    val last = if (date.year == max.year) max.monthValue else 12
    PickerPanel("选择月份", "${date.year} 年 ${date.monthValue} 月", listOf(
        WheelColumn(min.year..max.year, date.year, "年") { date = date.withYear(it).coerceIn(min, max) },
        WheelColumn(first..last, date.monthValue, "月") { date = date.withMonth(it) },
    ), onDismiss, { onConfirm(date) }, "本月", { date = max })
}

@Composable
fun DatePanel(initial: LocalDate, onDismiss: () -> Unit, onConfirm: (LocalDate) -> Unit) {
    val today = LocalDate.now()
    var date by remember { mutableStateOf(initial.coerceAtMost(today)) }
    val lastMonth = if (date.year == today.year) today.monthValue else 12
    val lastDay = if (YearMonth.from(date) == YearMonth.from(today)) today.dayOfMonth else date.lengthOfMonth()
    val format = remember { DateTimeFormatter.ofPattern("yyyy年M月d日  EEEE", Locale.CHINA) }
    PickerPanel("选择日期", date.format(format), listOf(
        WheelColumn(1900..today.year, date.year, "年") { date = date.withYear(it).coerceAtMost(today) },
        WheelColumn(1..lastMonth, date.monthValue, "月") { date = date.withMonth(it).coerceAtMost(today) },
        WheelColumn(1..lastDay, date.dayOfMonth, "日") { date = date.withDayOfMonth(it.coerceAtMost(date.lengthOfMonth())).coerceAtMost(today) },
    ), onDismiss, { onConfirm(date) }, "今天", { date = today })
}

@Composable
fun TimePanel(initial: LocalTime, onDismiss: () -> Unit, onConfirm: (LocalTime) -> Unit) {
    var time by remember { mutableStateOf(initial.withSecond(0).withNano(0)) }
    PickerPanel("选择时间", time.toString(), listOf(
        WheelColumn(0..23, time.hour, "时") { time = time.withHour(it) },
        WheelColumn(0..59, time.minute, "分") { time = time.withMinute(it) },
    ), onDismiss, { onConfirm(time) }, "现在", { time = LocalTime.now().withSecond(0).withNano(0) })
}

@Composable
fun MonthRangePanel(months: Int, onDismiss: () -> Unit, onConfirm: (Int) -> Unit) {
    var value by remember { mutableIntStateOf(months) }
    val cutoff = YearMonth.now().minusMonths(value.toLong())
    PickerPanel("选择清理范围", "清理${cutoff.year}年${cutoff.monthValue}月之前的账单",
        listOf(WheelColumn(1..36, value, "个月前") { value = it }), onDismiss, { onConfirm(value) },
        confirmText = "下一步")
}
