package com.xtgxiso.autoledger.ui

import android.Manifest
import android.widget.Toast
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.xtgxiso.autoledger.BuildConfig
import com.xtgxiso.autoledger.data.Transaction
import com.xtgxiso.autoledger.service.EntryNotifications
import com.xtgxiso.autoledger.ui.theme.Accent
import com.xtgxiso.autoledger.ui.theme.PageBg
import com.xtgxiso.autoledger.ui.theme.TextSub
import com.xtgxiso.autoledger.update.ReleaseInfo
import com.xtgxiso.autoledger.update.UpdateChecker

/**
 * 应用骨架：底部 4 个 Tab（主页 / 账单 / 报表 / 我的）。
 * 编辑页以「整页盖上来」的方式显示，页面少，不引入 Navigation 组件。
 */
@Composable
fun AppRoot(openAddOnLaunch: Boolean = false) {
    val vm: LedgerViewModel = viewModel(factory = LedgerViewModel.Factory)
    val screens = androidx.compose.runtime.saveable.rememberSaveableStateHolder()
    var dateForNewEntry by remember { mutableStateOf<java.time.LocalDate?>(null) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var editing by remember { mutableStateOf<Transaction?>(null) }
    var creating by remember { mutableStateOf(openAddOnLaunch) }
    var ocrOpen by remember { mutableStateOf(false) }
    var updateInfo by remember { mutableStateOf<ReleaseInfo?>(null) }

    val context = LocalContext.current
    var manualCheck by remember { mutableStateOf(false) }
    var checking by remember { mutableStateOf(true) }
    // 启动时静默检查，手动检查才提示结果。
    LaunchedEffect(manualCheck) {
        if (!checking) return@LaunchedEffect
        val latest = UpdateChecker.fetchLatest()
        if (latest != null && latest.versionCode > BuildConfig.VERSION_CODE) {
            updateInfo = latest
        } else if (manualCheck) {
            val result = when {
                latest == null -> "检查更新失败，请检查网络后重试"
                latest.versionCode < BuildConfig.VERSION_CODE -> "当前未发现更新"
                else -> "已是最新版本"
            }
            Toast.makeText(context, result, Toast.LENGTH_SHORT).show()
        }
        checking = false
        manualCheck = false
    }

    val update = updateInfo
    if (update != null) {
        UpdateDialog(
            info = update,
            onUpdate = { updateInfo = null },
            onLater = { updateInfo = null },
        )
    }

    if (ocrOpen) {
        OcrImportScreen(
            onDismiss = { ocrOpen = false },
            onSave = { txs ->
                vm.saveAll(txs)
                ocrOpen = false
            },
        )
        return
    }

    if (creating || editing != null) {
        EditScreen(
            initial = editing,
            initialDate = dateForNewEntry,
            onDismiss = {
                dateForNewEntry = null
                creating = false
                editing = null
            },
            onSave = { item ->
                vm.save(item)
                dateForNewEntry = null
                creating = false
                editing = null
            },
            onDelete = { item ->
                vm.delete(item)
                dateForNewEntry = null
                creating = false
                editing = null
            },
        )
        return
    }

    val hasAccess = rememberNotificationAccess()
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    LaunchedEffect(hasAccess) {
        // 读取支付通知和发送入账提醒是两项独立授权。只在已启用监听后主动询问一次。
        val prefs = context.getSharedPreferences("notification_prompt", 0)
        if (hasAccess && EntryNotifications.needsPermission(context) && !prefs.getBoolean("asked", false)) {
            prefs.edit().putBoolean("asked", true).apply()
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val page = if (Build.VERSION.SDK_INT >= 31) rememberGraphicsLayer() else null
    Box(Modifier.fillMaxSize().background(PageBg).navigationBarsPadding()) {
        // 页面只记录一次绘制指令。底栏复用同一图层，模糊范围限制在胶囊内。
        val capture = if (page == null) Modifier else Modifier.drawWithContent {
            page.record { this@drawWithContent.drawContent() }
            drawLayer(page)
        }
        Box(Modifier.fillMaxSize().then(capture).lightField()) {
            screens.SaveableStateProvider(tab) {
                when (tab) {
                    0 -> HomeScreen(
                        vm = vm,
                        onAdd = { creating = true },
                        onOpen = { editing = it },
                        onOpenBills = { tab = 1 },
                        onOpenSettings = { tab = 3 },
                        onOpenOcr = { ocrOpen = true },
                    )
                    1 -> BillsScreen(vm = vm, onOpen = { editing = it })
                    2 -> StatsScreen(vm = vm, onAdd = { dateForNewEntry = it; creating = true }, onOpen = { editing = it })
                    else -> SettingsScreen(vm, checking) {
                        if (!checking) {
                            checking = true
                            manualCheck = true
                        }
                    }
                }
            }
        }
        Box(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(navHeight + navMargin)
                .background(Brush.verticalGradient(listOf(PageBg.copy(alpha = 0f), PageBg.copy(alpha = 0.80f))))
        )
        BottomNav(tab, { tab = it }, page, Modifier.align(Alignment.BottomCenter))
    }
}

private val navHeight = 68.dp
private val navMargin = 12.dp
val listBottomPadding = navHeight + navMargin + 14.dp

@Composable
private fun BottomNav(
    selected: Int,
    onSelect: (Int) -> Unit,
    page: GraphicsLayer?,
    modifier: Modifier,
) {
    val tabs = listOf(
        "主页" to HomeIcon, "账单" to ReceiptIcon,
        "报表" to BarChartIcon, "我的" to ProfileIcon,
    )
    Box(
        modifier.padding(horizontal = 22.dp).padding(bottom = navMargin)
            .widthIn(max = 420.dp).fillMaxWidth().height(navHeight)
            .outerGlow(CircleShape)
            .clip(CircleShape)
            .border(1.dp, Color.White.copy(alpha = 0.9f), CircleShape),
    ) {
        if (page != null) {
            Canvas(Modifier.matchParentSize().blur(10.dp)) {
                translate((size.width - page.size.width) / 2f, size.height + navMargin.toPx() - page.size.height) {
                    drawLayer(page)
                }
            }
        }
        val glass = Brush.verticalGradient(
            if (page != null) listOf(Color(0xADFFFFFF), Color(0x77FAF9FF))
            else listOf(Color(0xE8FFFFFF), Color(0xD7FAFAFF))
        )
        Box(Modifier.fillMaxSize().background(glass).padding(6.dp)) {
            LiquidIndicator(selected, tabs.size, Color(0xB9D7D9E7))
            Row(Modifier.fillMaxSize().selectableGroup()) {
                tabs.forEachIndexed { index, (label, icon) ->
                    val active = selected == index
                    val tint by animateColorAsState(if (active) Accent else TextSub, label = label)
                    Column(
                        Modifier.weight(1f).fillMaxHeight().clip(CircleShape)
                            .selectable(active, role = Role.Tab) { onSelect(index) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                    ) {
                        Icon(icon, null, Modifier.size(22.dp), tint)
                        Text(label, color = tint, fontSize = 11.sp, lineHeight = 14.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium, maxLines = 1)
                    }
                }
            }
        }
    }
}

/** 发现新版本弹窗：去更新（跳浏览器下载）/ 暂不 */
@Composable
private fun UpdateDialog(
    info: ReleaseInfo,
    onUpdate: () -> Unit,
    onLater: () -> Unit,
) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onLater,
        title = { Text("发现新版本 v${info.versionName}") },
        text = {
            Text(
                buildString {
                    append("当前版本 v${BuildConfig.VERSION_NAME}\n\n")
                    if (info.note.isNotBlank()) append(info.note)
                },
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val url = info.downloadUrl.ifBlank { UpdateChecker.REPO_URL }
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                    }
                    onUpdate()
                },
            ) { Text("去更新", color = Accent) }
        },
        dismissButton = {
            TextButton(onClick = onLater) { Text("暂不") }
        },
    )
}
