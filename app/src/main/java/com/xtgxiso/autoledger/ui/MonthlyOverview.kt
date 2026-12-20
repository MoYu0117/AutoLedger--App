package com.xtgxiso.autoledger.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xtgxiso.autoledger.data.Transaction
import com.xtgxiso.autoledger.ui.theme.*
import com.xtgxiso.autoledger.util.Dates
import com.xtgxiso.autoledger.util.Money
import java.time.YearMonth
import kotlin.math.abs

enum class Metric(val label: String, val accent: Color, val wash: Color) {
    Expense("支出", ExpenseColor, Color(0xFFFDE9F0)),
    Income("收入", IncomeColor, Color(0xFFE4EFFF)),
    Balance("结余", Accent, AccentSoft),
}

data class Totals(val expense: Long = 0L, val income: Long = 0L) {
    operator fun get(metric: Metric) = when (metric) {
        Metric.Expense -> expense
        Metric.Income -> income
        Metric.Balance -> income - expense
    }

    fun has(metric: Metric) = get(metric) != 0L || (metric == Metric.Balance && income > 0L)
}

class MonthTotals(val month: YearMonth, bills: List<Transaction>) {
    val days: List<Totals>
    val total: Totals
    init {
        val daily = MutableList(month.lengthOfMonth()) { Totals() }
        for (bill in bills) {
            val date = Dates.toLocalDate(bill.time)
            if (YearMonth.from(date) != month) continue
            val index = date.dayOfMonth - 1
            val old = daily[index]
            daily[index] = if (bill.isExpense) old.copy(expense = old.expense + bill.amountCents)
                else old.copy(income = old.income + bill.amountCents)
        }
        days = daily
        total = Totals(days.sumOf { it.expense }, days.sumOf { it.income })
    }
}

fun yuan(amount: Long) = (if (amount < 0) "−¥" else "¥") + Money.centsToYuan(abs(amount))

@Composable
fun MetricTabs(metric: Metric, onSelect: (Metric) -> Unit) {
    SegmentedTabs(Metric.entries.map { it.label }, metric.ordinal, { onSelect(Metric.entries[it]) },
        modifier = Modifier.fillMaxWidth(), accent = metric.accent)
}

@Composable
fun MonthlyOverview(
    data: MonthTotals,
    metric: Metric,
    selectMetric: (Metric) -> Unit,
    day: Int?,
    selectDay: (Int?) -> Unit,
) {
    val total = data.total[metric]
    val average = total / Dates.dayCountForAverage(data.month)
    GlassCard {
        MetricTabs(metric, selectMetric)
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1.6f).liquidClick {
                selectMetric(Metric.entries[(metric.ordinal + 1) % Metric.entries.size])
            }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("月" + metric.label, style = MaterialTheme.typography.bodyMedium, color = TextSub)
                    Spacer(Modifier.width(5.dp))
                    Icon(Icons.Default.Refresh, "轮换收支和结余", Modifier.size(15.dp), tint = TextSub)
                }
                AmountText(yuan(total), 28.sp, metric.accent)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                Text("日均" + metric.label, style = MaterialTheme.typography.bodySmall, color = TextSub)
                AmountText(yuan(average), 17.sp, TextMain)
            }
        }
        Spacer(Modifier.height(16.dp))
        DailyBars(data, metric, day) { selectDay(if (day == it) null else it) }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth().height(32.dp), verticalAlignment = Alignment.CenterVertically) {
            if (day != null) {
                Text("${data.month.monthValue}月${day}日", color = metric.accent,
                    style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                PillButton("查看全月", { selectDay(null) }, metric.wash, metric.accent)
            } else {
                Text(if (data.days.none { it.has(metric) }) "本月暂无${metric.label}记录" else "轻点柱形查看当日账单",
                    color = TextSub, style = MaterialTheme.typography.bodySmall)
            }
        }
        Spacer(Modifier.height(6.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(HairLine))
        Spacer(Modifier.height(12.dp))
        val totals = if (day == null) data.total else data.days[day - 1]
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Metric.entries.forEach { item ->
                Column(Modifier.weight(1f)) {
                    Text((if (day == null) "月" else "当日") + item.label,
                        style = MaterialTheme.typography.bodySmall, color = TextSub)
                    AmountText(yuan(totals[item]), 15.sp, if (metric == item) item.accent else TextMain)
                }
            }
        }
    }
}

@Composable
private fun DailyBars(data: MonthTotals, metric: Metric, selected: Int?, onDay: (Int) -> Unit) {
    val values = data.days.map { it[metric] }
    val high = values.max().coerceAtLeast(0L)
    val low = values.min().coerceAtMost(0L)
    val span = (high.toFloat() - low).coerceAtLeast(1f)
    val axis by animateFloatAsState(if (low == 0L) 1f else high / span, spring(0.9f, 340f), label = "零线")
    val count = values.size
    Box(Modifier.fillMaxWidth().height(112.dp)) {
        Canvas(Modifier.matchParentSize()) {
            for (step in 0..2) {
                val gridY = 5.dp.toPx() + (size.height - 10.dp.toPx()) * step / 2f
                drawLine(Color(0x229497CB), Offset(0f, gridY), Offset(size.width, gridY), 0.8.dp.toPx())
            }
            val y = 5.dp.toPx() + axis * (size.height - 10.dp.toPx())
            drawLine(Color(0xFFD9D8F2), Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
        }
        Row(Modifier.fillMaxSize()) {
            values.forEachIndexed { index, value ->
                val d = index + 1
                val active = d == selected
                val fraction by animateFloatAsState(value / span, spring(0.9f, 340f), label = "每日金额")
                val ink = if (value < 0) Metric.Expense.accent else metric.accent
                // 整列均可点，包括很矮的柱子和没有交易的日期。
                Canvas(Modifier.weight(1f).fillMaxHeight()
                    .semantics { contentDescription = "${d}日${metric.label} ${yuan(value)}" }
                    .selectable(active) { onDay(d) }
                ) {
                    val w = size.width * if (active) 0.88f else 0.65f
                    val radius = CornerRadius(w / 2)
                    val x = (size.width - w) / 2
                    val height = size.height - 10.dp.toPx()
                    val zero = 5.dp.toPx() + axis * height
                    drawRoundRect(if (active) ink.copy(0.17f) else Color(0x126C78C6),
                        Offset(x, 0f), Size(w, size.height), radius)
                    if (abs(fraction) > 0.00001f || value != 0L) {
                        val h = (abs(fraction) * height).coerceAtLeast(3.dp.toPx())
                        val top = if (fraction < 0) zero else zero - h
                        drawRoundRect(ink.copy(if (active || selected == null) 1f else 0.48f),
                            Offset(x, top), Size(w, h), radius)
                    } else if (active) drawCircle(ink, w * 0.4f, Offset(size.width / 2, zero))
                }
            }
        }
    }
    Spacer(Modifier.height(6.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        for (d in listOf(1, 1 + count / 4, (count + 1) / 2, count - count / 4, count)) {
            Text("${d}日", color = TextSub, style = MaterialTheme.typography.labelSmall)
        }
    }
}
