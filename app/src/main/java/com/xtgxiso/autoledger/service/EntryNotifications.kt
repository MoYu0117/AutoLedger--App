package com.xtgxiso.autoledger.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import com.xtgxiso.autoledger.MainActivity
import com.xtgxiso.autoledger.R
import com.xtgxiso.autoledger.parse.ParseResult
import com.xtgxiso.autoledger.util.Money
import com.xtgxiso.autoledger.util.openAppDetailSettings
import com.xtgxiso.autoledger.util.sourceLabel

object EntryNotifications {
    private const val CHANNEL = "automatic_entries"
    private const val LATEST_ENTRY = 1001

    fun createChannel(context: Context) {
        val channel = NotificationChannel(CHANNEL, "自动记账成功", NotificationManager.IMPORTANCE_DEFAULT)
        channel.description = "显示最近一笔自动入账的金额和来源"
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    fun needsPermission(context: Context) = Build.VERSION.SDK_INT >= 33 &&
        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED

    fun enabled(context: Context): Boolean {
        val manager = context.getSystemService(NotificationManager::class.java)
        return !needsPermission(context) && manager.areNotificationsEnabled() &&
            (manager.getNotificationChannel(CHANNEL)?.importance ?: 0) > NotificationManager.IMPORTANCE_NONE
    }

    fun openSettings(context: Context) {
        val appEnabled = context.getSystemService(NotificationManager::class.java).areNotificationsEnabled()
        val intent = if (appEnabled) {
            Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_CHANNEL_ID, CHANNEL)
        } else {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        }
        intent.putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        runCatching { context.startActivity(intent) }.onFailure { openAppDetailSettings(context) }
    }

    fun show(context: Context, source: String, entry: ParseResult) {
        if (!enabled(context)) return
        val platform = sourceLabel(source).takeUnless { it == source } ?: runCatching {
            val pm = context.packageManager
            pm.getApplicationLabel(pm.getApplicationInfo(source, 0)).toString()
        }.getOrDefault(source)
        val direction = if (entry.isExpense) "支出" else "收入"
        val open = PendingIntent.getActivity(
            context, 2, Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = Notification.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_entry)
            .setColor(context.getColor(R.color.jade))
            .setContentTitle("自动记账成功")
            .setContentText("$platform · $direction ¥${Money.centsToYuan(entry.amountCents)}")
            .setVisibility(Notification.VISIBILITY_PRIVATE)
            .setAutoCancel(true)
            .setContentIntent(open)
            .build()
        // 固定 ID，通知栏只保留最新一笔。
        context.getSystemService(NotificationManager::class.java).notify(LATEST_ENTRY, notification)
    }
}
