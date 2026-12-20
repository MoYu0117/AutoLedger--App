package com.xtgxiso.autoledger.update

import com.xtgxiso.autoledger.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** 云端发布信息，对应 Gitee 仓库根目录的 version.json */
data class ReleaseInfo(
    val versionCode: Int,
    val versionName: String,
    val downloadUrl: String,
    val note: String,
)

/**
 * 联网检查更新：读 Gitee 仓库 main 分支根目录 version.json，和本地 BuildConfig.VERSION_CODE 对比。
 * 只做「只读检查」，不做下载与安装；拿到云端最新版本后由 UI 决定是否弹窗。
 */
object UpdateChecker {

    // Gitee raw 文件直链：https://gitee.com/{owner}/{repo}/raw/{branch}/{path}
    private const val VERSION_URL =
        "https://gitee.com/mouyu-gitee/zidongjizhanganzhuoapp/raw/main/version.json"

    /** 仓库首页兜底（version.json 里没填下载地址时跳这里） */
    const val REPO_URL = "https://gitee.com/mouyu-gitee/zidongjizhanganzhuoapp"

    /**
     * 返回云端最新版本信息。
     * 网络异常 / 超时 / 解析失败 / 404 一律返回 null，静默失败，绝不打扰记账主流程。
     */
    suspend fun fetchLatest(): ReleaseInfo? = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            conn = URL(VERSION_URL).openConnection() as HttpURLConnection
            conn.connectTimeout = 8_000
            conn.readTimeout = 8_000
            conn.useCaches = false
            conn.requestMethod = "GET"
            // Gitee raw 会 302 跳转到 raw.giteeusercontent.com，必须显式跟随，否则读到的是跳转页 HTML
            conn.instanceFollowRedirects = true
            conn.setRequestProperty("User-Agent", "AutoLedger/${BuildConfig.VERSION_NAME}")
            if (conn.responseCode != HttpURLConnection.HTTP_OK) return@withContext null
            val text = conn.inputStream.bufferedReader().use { it.readText() }
            parse(text)
        } catch (e: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun parse(json: String): ReleaseInfo? = try {
        val o = JSONObject(json)
        ReleaseInfo(
            versionCode = o.getInt("versionCode").also { require(it > 0) },
            versionName = o.getString("versionName").also { require(it.isNotBlank()) },
            downloadUrl = o.optString("downloadUrl", ""),
            note = o.optString("note", ""),
        )
    } catch (e: Exception) {
        null
    }
}
