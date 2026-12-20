package com.xtgxiso.autoledger.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.xtgxiso.autoledger.data.Transaction
import com.xtgxiso.autoledger.ui.theme.Accent
import com.xtgxiso.autoledger.ui.theme.HairLine
import com.xtgxiso.autoledger.ui.theme.TextMain
import com.xtgxiso.autoledger.ui.theme.TextSub
import com.xtgxiso.autoledger.util.Money
import com.xtgxiso.autoledger.util.openNotificationListenerSettings

/**
 * 主页：顶部大卡片（本月支出 / 收入 / 结余 三态可切），下面只放近三日账单。
 * 完整明细在「账单」页，这里刻意不做全量列表。
 */
@Composable
fun HomeScreen(
    vm: LedgerViewModel,
    onAdd: () -> Unit,
    onOpen: (Transaction) -> Unit,
    onOpenBills: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenOcr: () -> Unit,
) {
    val monthTx by vm.currentMonthTx.collectAsStateWithLifecycle()
    val recent by vm.recentTx.collectAsStateWithLifecycle()
    val pending by vm.pending.collectAsStateWithLifecycle()
    val granted = rememberNotificationAccess()
    val context = LocalContext.current

    val expense = remember(monthTx) { monthTx.filter { it.isExpense }.sumOf { it.amountCents } }
    val income = remember(monthTx) { monthTx.filterNot { it.isExpense }.sumOf { it.amountCents } }
    val days = remember(recent) { groupByDay(recent) }

    var page by rememberSaveable { mutableIntStateOf(0) }
    var hidden by rememberSaveable { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
    ) {
        PageHeader(bottomPadding = 6) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "本月账单",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextMain,
                    modifier = Modifier.weight(1f),
                )
                PillButton(
                    text = "识图",
                    icon = ScanIcon,
                    onClick = onOpenOcr,
                    background = Color.White.copy(alpha = 0.72f),
                    contentColor = TextMain,
                )
                Spacer(Modifier.width(8.dp))
                PillButton(
                    text = "设置",
                    icon = Icons.Default.Settings,
                    onClick = onOpenSettings,
                    background = Color.White.copy(alpha = 0.72f),
                    contentColor = TextMain,
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = listBottomPadding),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            item {
                HeroCard(
                    expense = expense,
                    income = income,
                    page = page,
                    onCyclePage = { page = (page + 1) % 3 },
                    hidden = hidden,
                    onToggleHidden = { hidden = !hidden },
                    onAdd = onAdd,
                )
                Spacer(Modifier.height(10.dp))
            }
            if (!granted) {
                item { PermissionBanner(onClick = { openNotificationListenerSettings(context) }) }
                item { Spacer(Modifier.height(8.dp)) }
            }

            if (pending.isNotEmpty()) {
                item {
                    Surface(
                        color = Color(0xFFFFF3E2),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "有 ${pending.size} 条等待确认",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF8A5300),
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                "去账单页处理",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFF8A5300),
                                modifier = Modifier.clickable { onOpenBills() },
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "近三日账单",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = TextMain,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onOpenBills) {
                        Text("全部明细 ›", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            if (days.isEmpty()) {
                item { EmptyState(granted = granted, title = "近三日还没有记录") }
            } else {
                days.forEach { (dayStart, items) ->
                    item(key = "h$dayStart") {
                        DayHeader(
                            dateMillis = dayStart,
                            dayExpense = items.filter { it.isExpense }.sumOf { it.amountCents },
                            dayIncome = items.filterNot { it.isExpense }.sumOf { it.amountCents },
                        )
                    }
                    item(key = "c$dayStart") {
                        GlassCard(padding = 0) {
                            items.forEachIndexed { index, item ->
                                BillRow(item = item, onClick = { onOpen(item) })
                                if (index != items.lastIndex) {
                                    Box(
                                        Modifier
                                            .fillMaxWidth()
                                            .padding(start = 64.dp)
                                            .height(1.dp)
                                            .background(HairLine)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** 顶部大卡片：三个状态（支出 / 收入 / 结余），点箭头循环切换 */
@Composable
private fun HeroCard(
    expense: Long,
    income: Long,
    page: Int,
    onCyclePage: () -> Unit,
    hidden: Boolean,
    onToggleHidden: () -> Unit,
    onAdd: () -> Unit,
) {
    val balance = income - expense

    // 三个口径「支出 / 收入 / 结余」轮流占据主位，其余两个固定排在下方两栏。
    val mainLabel: String
    val mainValue: Long
    val leftLabel: String
    val leftValue: Long
    val rightLabel: String
    val rightValue: Long
    when (page) {
        1 -> {
            mainLabel = "本月收入"; mainValue = income
            leftLabel = "月结余"; leftValue = balance
            rightLabel = "本月支出"; rightValue = expense
        }
        2 -> {
            mainLabel = "月结余"; mainValue = balance
            leftLabel = "本月支出"; leftValue = expense
            rightLabel = "本月收入"; rightValue = income
        }
        else -> {
            mainLabel = "本月支出"; mainValue = expense
            leftLabel = "本月收入"; leftValue = income
            rightLabel = "月结余"; rightValue = balance
        }
    }

    fun fmt(value: Long) = if (hidden) "••••" else Money.centsToYuan(value)

    Column(
        Modifier.fillMaxWidth().glass(RoundedCornerShape(28.dp),
            Brush.linearGradient(listOf(Color(0xF8FFFFFF), Color(0xBFEDF1FF), Color(0x82FDF4FF))))
            .drawWithCache {
                val center = androidx.compose.ui.geometry.Offset(size.width * 0.91f, size.height * 0.46f)
                val r = size.minDimension * 0.278f
                val glow = Brush.radialGradient(listOf(Color(0xCCFFF9FF), Color(0x959B9BFF),
                    Color(0x00CEC9FF)), center, r * 1.42f)
                val sheen = Brush.sweepGradient(listOf(Color.White, Color(0xBAA1B8FF),
                    Color(0xCAFFFFFF), Color(0x99FFCFDA), Color.White), center)
                onDrawBehind {
                    drawCircle(glow, r * 1.42f, center)
                    repeat(10) { i ->
                        val radius = r * (0.48f + 0.047f * i)
                        drawCircle(sheen, radius, center.copy(x = center.x - r * i * 0.023f),
                            style = Stroke((0.7f + i * 0.1f).dp.toPx()))
                    }
                }
            }.padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier.clip(CircleShape).liquidClick(onCyclePage).padding(vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(mainLabel, color = TextMain, style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.width(7.dp))
                Icon(Icons.Default.Refresh, "切换支出、收入和结余", Modifier.size(16.dp), Accent)
            }
            Spacer(Modifier.weight(1f))
            PillButton(
                text = if (hidden) "显示" else "隐藏",
                icon = if (hidden) HiddenIcon else EyeIcon,
                onClick = onToggleHidden, background = Color.White.copy(0.70f), contentColor = TextMain,
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("¥", color = TextMain, fontSize = 24.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.width(6.dp))
            AmountText(fmt(mainValue), 40.sp)
        }
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(end = 10.dp)) {
                Text(leftLabel, color = TextSub, style = MaterialTheme.typography.bodySmall)
                AmountText(fmt(leftValue), 19.sp)
            }
            Box(Modifier.width(1.dp).height(32.dp).background(Color(0x25615FB2)))
            Column(Modifier.weight(1f).padding(start = 20.dp)) {
                Text(rightLabel, color = TextSub, style = MaterialTheme.typography.bodySmall)
                AmountText(fmt(rightValue), 19.sp)
            }
        }
        Spacer(Modifier.height(18.dp))
        Button(
            onClick = onAdd, modifier = Modifier.fillMaxWidth().height(46.dp).glass(CircleShape,
                Brush.linearGradient(listOf(Color(0xFF4648BA), Color(0xFF7154D9), Color(0xFF8B5ACB)))),
            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, contentColor = Color.White),
        ) {
            Icon(Icons.Default.Add, null, Modifier.size(20.dp))
            Spacer(Modifier.width(5.dp))
            Text("记一笔", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun AmountText(value: String, preferred: TextUnit, color: Color = TextMain) {
    val measure = rememberTextMeasurer()
    BoxWithConstraints {
        val style = TextStyle(fontSize = preferred, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum")
        val width = measure.measure(value, style, softWrap = false).size.width
        val scale = (constraints.maxWidth.toFloat() / width).coerceAtMost(1f)
        Text(value, color = color, style = style, fontSize = preferred * scale, maxLines = 1)
    }
}
