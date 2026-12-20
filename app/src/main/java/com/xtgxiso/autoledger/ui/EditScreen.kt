package com.xtgxiso.autoledger.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xtgxiso.autoledger.data.Transaction
import com.xtgxiso.autoledger.ui.theme.Accent
import com.xtgxiso.autoledger.ui.theme.AccentSoft
import com.xtgxiso.autoledger.ui.theme.ExpenseColor
import com.xtgxiso.autoledger.ui.theme.IncomeColor
import com.xtgxiso.autoledger.ui.theme.TextMain
import com.xtgxiso.autoledger.ui.theme.TextSub
import com.xtgxiso.autoledger.util.Categories
import com.xtgxiso.autoledger.util.Dates
import com.xtgxiso.autoledger.util.Money
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

/**
 * 记一笔 / 编辑一条。
 *
 * 布局照着常用记账 App 来：上方分类图标网格，底部自绘数字键盘（不弹系统输入法）。
 * 键盘上的「-」「+」是切换支出/收入。
 *
 * 编辑模式（initial != null）正确回显：金额、分类、收支方向、商户/备注、日期时间。
 * 保存时所有字段写回，账单列表实时刷新（Room Flow 自动推送）。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditScreen(
    initial: Transaction?,
    initialDate: LocalDate?,
    onDismiss: () -> Unit,
    onSave: (Transaction) -> Unit,
    onDelete: (Transaction) -> Unit,
) {
    val editing = initial != null

    // 金额：编辑时回显原金额
    var amount by remember {
        mutableStateOf(initial?.let { Money.centsToYuan(it.amountCents) }?.takeIf { it != "0.00" } ?: "")
    }
    var isExpense by remember { mutableStateOf(initial?.isExpense ?: true) }
    // 商户/备注：编辑时优先回显「备注」，没有备注才回显商户名，便于用户直接改
    var payee by remember {
        mutableStateOf(
            when {
                !initial?.note.isNullOrBlank() -> initial!!.note
                else -> initial?.payee.orEmpty()
            }
        )
    }
    var category by remember {
        mutableStateOf(initial?.category ?: Categories.expense.first())
    }
    var timeMillis by remember {
        val dateTime = initialDate?.atTime(LocalTime.now())?.atZone(Dates.zone())
        mutableStateOf(initial?.time ?: dateTime?.toInstant()?.toEpochMilli() ?: System.currentTimeMillis())
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    BackHandler(onBack = onDismiss)

    val cents = Money.yuanToCents(amount) ?: 0L
    val valid = cents > 0L
    val categories = if (isExpense) Categories.expense else Categories.income
    val accent = if (isExpense) ExpenseColor else IncomeColor

    fun pressKey(key: String) {
        when (key) {
            "⌫" -> if (amount.isNotEmpty()) amount = amount.dropLast(1)
            "." -> if (!amount.contains('.')) amount = if (amount.isEmpty()) "0." else "$amount."
            "-" -> {
                isExpense = true
                if (category !in Categories.expense) category = Categories.expense.first()
            }
            "+" -> {
                isExpense = false
                if (category !in Categories.income) category = Categories.income.first()
            }
            else -> {
                if (amount.contains('.')) {
                    if (amount.substringAfter('.').length < 2) amount += key
                } else if (amount == "0") {
                    amount = key
                } else if (amount.length < 8) {
                    amount += key
                }
            }
        }
    }

    fun doSave(keepOpen: Boolean) {
        if (!valid) return
        // 不允许记未来账：时间超出当前时刻就压回到现在
        val safeTime = minOf(timeMillis, System.currentTimeMillis())
        // 商户名 = 用户填的内容（空则回退分类名）；note 单独存用户备注
        val payeeFinal = payee.trim().ifBlank { category }
        onSave(
            Transaction(
                id = initial?.id ?: 0L,
                amountCents = cents,
                isExpense = isExpense,
                payee = payeeFinal,
                category = category,
                time = safeTime,
                source = initial?.source ?: Transaction.SOURCE_MANUAL,
                rawText = initial?.rawText.orEmpty(),
                note = if (editing) payee.trim() else "", // 编辑时把商户名也当备注展示在第二行
                status = Transaction.CONFIRMED,
            )
        )
        if (keepOpen) {
            amount = ""
            payee = ""
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .lightField()
    ) {
        // ——— 顶部：返回 + 支出/收入切换 + 删除 ———
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onDismiss) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回", tint = TextMain)
            }
            Text(
                if (editing) "编辑账单" else "记一笔",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = TextMain,
                modifier = Modifier.weight(1f),
            )
            if (editing) {
                IconButton(onClick = { showDeleteConfirm = true }) {
                    Icon(Icons.Default.Delete, contentDescription = "删除", tint = TextSub)
                }
            }
        }

        // ——— 收支方向 + 金额（大标题区） ———
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (isExpense) "支出" else "收入",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = accent,
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    "¥ " + if (amount.isEmpty()) "0.00" else amount,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                )
            }
            Spacer(Modifier.height(8.dp))

            DirectionTabs(isExpense) { pressKey(if (it) "-" else "+") }
            Spacer(Modifier.height(12.dp))
        }

        // ——— 分类网格 ———
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp),
        ) {
            Text(
                "分类",
                style = MaterialTheme.typography.labelMedium,
                color = TextSub,
            )
            Spacer(Modifier.height(6.dp))
            categories.chunked(5).forEach { rowItems ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    rowItems.forEach { cat ->
                        CategoryCell(
                            category = cat,
                            selected = category == cat,
                            onClick = { category = cat },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(5 - rowItems.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        // ——— 商户/备注 + 日期 + 时间 ———
        Surface(
            color = Color.Transparent,
            modifier = Modifier.fillMaxWidth().glass(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)),
        ) {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                // 商户/备注输入
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "备注",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSub,
                    )
                    Spacer(Modifier.width(10.dp))
                    Box(
                        Modifier
                            .weight(1f)
                            .height(40.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (payee.isEmpty()) {
                            Text(
                                "商户 / 备注",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSub,
                            )
                        }
                        BasicTextField(
                            value = payee,
                            onValueChange = { if (it.length <= 50) payee = it },
                            textStyle = TextStyle(
                                color = TextMain,
                                fontSize = 15.sp,
                            ),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))

                // 日期 + 时间
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "日期",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSub,
                    )
                    Spacer(Modifier.width(10.dp))
                    Surface(
                        color = AccentSoft,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.liquidClick { showDatePicker = true },
                    ) {
                        Text(
                            Dates.toLocalDate(timeMillis).let { if (it.year == LocalDate.now().year) Dates.monthDay(timeMillis) else it.toString() },
                            style = MaterialTheme.typography.labelLarge,
                            color = Accent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Text(
                        "时间",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSub,
                    )
                    Spacer(Modifier.width(10.dp))
                    Surface(
                        color = AccentSoft,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.liquidClick { showTimePicker = true },
                    ) {
                        Text(
                            Dates.hm(timeMillis),
                            style = MaterialTheme.typography.labelLarge,
                            color = Accent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }

        // ——— 数字键盘 ———
        Surface(
            color = Color.Transparent,
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding().glass(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)),
        ) {
            Column(
                Modifier.padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                KeyRow {
                    Key("1", Modifier.weight(1f)) { pressKey("1") }
                    Key("2", Modifier.weight(1f)) { pressKey("2") }
                    Key("3", Modifier.weight(1f)) { pressKey("3") }
                    Key("⌫", Modifier.weight(1f), soft = true) { pressKey("⌫") }
                }
                KeyRow {
                    Key("4", Modifier.weight(1f)) { pressKey("4") }
                    Key("5", Modifier.weight(1f)) { pressKey("5") }
                    Key("6", Modifier.weight(1f)) { pressKey("6") }
                    Key("−", Modifier.weight(1f), soft = true) { pressKey("-") }
                }
                KeyRow {
                    Key("7", Modifier.weight(1f)) { pressKey("7") }
                    Key("8", Modifier.weight(1f)) { pressKey("8") }
                    Key("9", Modifier.weight(1f)) { pressKey("9") }
                    Key("+", Modifier.weight(1f), soft = true) { pressKey("+") }
                }
                KeyRow {
                    Key("再记", Modifier.weight(1f), small = true) { doSave(keepOpen = true) }
                    Key("0", Modifier.weight(1f)) { pressKey("0") }
                    Key(".", Modifier.weight(1f)) { pressKey(".") }
                    Key(
                        if (editing) "保存" else "保存",
                        Modifier.weight(1f),
                        primary = true,
                        enabled = valid,
                    ) { doSave(keepOpen = false) }
                }
            }
        }
    }

    val current = Instant.ofEpochMilli(timeMillis).atZone(Dates.zone())
    if (showDatePicker) {
        DatePanel(current.toLocalDate(), { showDatePicker = false }) {
            timeMillis = it.atTime(current.toLocalTime()).atZone(Dates.zone()).toInstant().toEpochMilli()
            showDatePicker = false
        }
    }
    if (showTimePicker) {
        TimePanel(current.toLocalTime(), { showTimePicker = false }) {
            timeMillis = current.toLocalDate().atTime(it).atZone(Dates.zone()).toInstant().toEpochMilli()
            showTimePicker = false
        }
    }

    if (showDeleteConfirm && editing) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("删除这条记录？") },
            text = { Text("删除后不可恢复。") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDelete(initial!!)
                }) { Text("删除", color = ExpenseColor) }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("取消") } },
        )
    }
}

@Composable
private fun CategoryCell(
    category: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(50.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(if (selected) Accent else Color.White.copy(0.65f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(categoryIcon(category), null, Modifier.size(25.dp), tint = if (selected) Color.White else TextSub)
        }
        Spacer(Modifier.height(5.dp))
        Text(
            category,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) Accent else TextMain,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun KeyRow(content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        content = content,
    )
}

@Composable
private fun Key(
    label: String,
    modifier: Modifier,
    soft: Boolean = false,
    primary: Boolean = false,
    small: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val bg = when {
        primary -> if (enabled) Accent else Accent.copy(alpha = 0.35f)
        soft -> Color.White.copy(alpha = 0.38f)
        else -> Color.White.copy(alpha = 0.72f)
    }
    val fg = if (primary) Color.White else TextMain
    Surface(
        color = bg,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                label,
                fontSize = if (small) 15.sp else 22.sp,
                fontWeight = if (primary || small) FontWeight.Medium else FontWeight.Normal,
                color = fg,
            )
        }
    }
}
