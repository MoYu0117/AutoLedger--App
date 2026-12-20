package com.xtgxiso.autoledger.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.xtgxiso.autoledger.data.Transaction
import com.xtgxiso.autoledger.ui.theme.Accent
import com.xtgxiso.autoledger.ui.theme.AccentSoft
import com.xtgxiso.autoledger.ui.theme.HairLine
import com.xtgxiso.autoledger.ui.theme.TextMain
import com.xtgxiso.autoledger.ui.theme.TextSub
import com.xtgxiso.autoledger.util.Categories
import com.xtgxiso.autoledger.util.Dates
import java.time.YearMonth
import kotlinx.coroutines.launch

/**
 * 账单页：月度汇总（含按日柱状图）+ 按日期分组的明细。
 * 月份切换：点击顶部月份弹窗选，或左右滑动整页切换；两处联动、顶部文字同步。
 */
@Composable
fun BillsScreen(
    vm: LedgerViewModel,
    onOpen: (Transaction) -> Unit,
) {
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { MAX_MONTHS })
    val scope = rememberCoroutineScope()
    val currentMonth = remember(pagerState.currentPage) {
        YearMonth.now().minusMonths(pagerState.currentPage.toLong())
    }

    var metric by rememberSaveable { mutableStateOf(Metric.Expense) }
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var filterOpen by rememberSaveable { mutableStateOf(false) }
    var picked by remember { mutableStateOf(emptySet<String>()) }
    var showMonthPicker by rememberSaveable { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
    ) {
        PageHeader(bottomPadding = 16) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "账单",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextMain,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = {
                    searchOpen = !searchOpen
                    if (!searchOpen) query = ""
                }) {
                    Icon(
                        if (searchOpen) Icons.Default.Clear else Icons.Default.Search,
                        contentDescription = "搜索",
                        tint = TextMain,
                    )
                }
            }
            MonthSelector(
                month = currentMonth,
                onClick = { showMonthPicker = true },
                trailing = {
                    PillButton(
                        text = if (picked.isEmpty()) "筛选" else "筛选 ${picked.size}",
                        onClick = { filterOpen = !filterOpen },
                        background = if (picked.isEmpty()) Color.White.copy(alpha = 0.5f) else Accent,
                        contentColor = if (picked.isEmpty()) TextMain else Color.White,
                    )
                },
            )
            if (searchOpen) {
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("搜商户 / 分类 / 备注") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        if (filterOpen) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FilterChip(
                    selected = picked.isEmpty(),
                    onClick = { picked = emptySet() },
                    label = { Text("全部") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AccentSoft,
                        selectedLabelColor = Accent,
                    ),
                )
                Categories.expense.forEach { cat ->
                    FilterChip(
                        selected = picked.contains(cat),
                        onClick = {
                            picked = if (picked.contains(cat)) picked - cat else picked + cat
                        },
                        label = { Text(cat) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AccentSoft,
                            selectedLabelColor = Accent,
                        ),
                    )
                }
            }
        }

        HorizontalPager(
            state = pagerState,
            reverseLayout = true,
            modifier = Modifier.weight(1f),
        ) { page ->
            val month = remember(page) { YearMonth.now().minusMonths(page.toLong()) }
            BillsMonthPage(
                vm = vm,
                month = month,
                query = query,
                picked = picked,
                metric = metric,
                selectMetric = { metric = it },
                onOpen = onOpen,
            )
        }
    }

    if (showMonthPicker) {
        MonthPickerDialog(
            initial = currentMonth,
            onDismiss = { showMonthPicker = false },
            onConfirm = { ym ->
                val target = Dates.monthsBetween(ym, YearMonth.now()).toInt()
                    .coerceIn(0, MAX_MONTHS - 1)
                scope.launch { pagerState.scrollToPage(target) }
                showMonthPicker = false
            },
        )
    }
}

@Composable
private fun BillsMonthPage(
    vm: LedgerViewModel,
    month: YearMonth,
    query: String,
    picked: Set<String>,
    metric: Metric,
    selectMetric: (Metric) -> Unit,
    onOpen: (Transaction) -> Unit,
) {
    val list by remember(month) { vm.observeMonthOf(month) }
        .collectAsStateWithLifecycle(emptyList())
    val pending by remember(month) { vm.observeMonthOf(month, Transaction.PENDING) }
        .collectAsStateWithLifecycle(emptyList())

    var selectedDay by rememberSaveable(month) { mutableStateOf<Int?>(null) }
    val totals = remember(month, list) { MonthTotals(month, list) }

    val filtered = remember(list, query, picked, selectedDay) {
        list.filter { item ->
            val okCat = picked.isEmpty() || picked.contains(item.category)
            val okQuery = query.isBlank() ||
                item.payee.contains(query, true) ||
                item.category.contains(query, true) ||
                item.note.contains(query, true)
            okCat && okQuery && (selectedDay == null || Dates.toLocalDate(item.time).dayOfMonth == selectedDay)
        }
    }
    val days = remember(filtered) { groupByDay(filtered) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = listBottomPadding),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        item {
            MonthlyOverview(totals, metric, selectMetric, selectedDay) { selectedDay = it }
        }

        if (pending.isNotEmpty()) {
            item {
                Column(Modifier.padding(top = 12.dp)) {
                    Text(
                        "待确认 · ${pending.size} 条",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = TextMain,
                        modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
                    )
                    GlassCard(padding = 0) {
                        pending.forEachIndexed { index, item ->
                            BillRow(
                                item = item,
                                onClick = { onOpen(item) },
                                trailing = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.clickable { vm.confirm(item) },
                                    ) {
                                        Icon(
                                            Icons.Default.Check,
                                            contentDescription = null,
                                            tint = Accent,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            " 入账",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Accent,
                                        )
                                    }
                                },
                            )
                            if (index != pending.lastIndex) {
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

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    selectedDay?.let { "${month.monthValue}月${it}日明细" } ?: "账单明细",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = TextMain,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        if (days.isEmpty()) {
            item {
                Text(
                    when {
                        query.isNotBlank() || picked.isNotEmpty() -> "没有符合条件的记录"
                        selectedDay != null -> "这天没有记录"
                        else -> "这个月还没有记录"
                    },
                    color = TextSub, modifier = Modifier.padding(vertical = 18.dp),
                )
            }
        } else {
            days.forEach { (dayStart, items) ->
                if (selectedDay == null) item(key = "bh$dayStart") {
                    DayHeader(
                        dateMillis = dayStart,
                        dayExpense = items.filter { it.isExpense }.sumOf { it.amountCents },
                        dayIncome = items.filterNot { it.isExpense }.sumOf { it.amountCents },
                    )
                }
                item(key = "bc$dayStart") {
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
