package com.xtgxiso.autoledger.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

private fun outline(name: String, data: String) =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
        addPath(
            pathData = PathParser().parsePathString(data).toNodes(),
            stroke = SolidColor(Color.Black), strokeLineWidth = 1.85f,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
        )
    }.build()

val HomeIcon = outline("Home", "M3 10L10.5 3.6Q12 2.4 13.5 3.6L21 10V19Q21 21 19 21H5Q3 21 3 19ZM9 16H15")
val ReceiptIcon = outline("Receipt", "M5 3H19V21L15.5 19L12 21L8.5 19L5 21ZM9 8H15M9 12H13")
val BarChartIcon = outline("Report", "M3 19V12Q3 11 4 11H6Q7 11 7 12V19Q7 20 6 20H4Q3 20 3 19ZM10 19V5Q10 4 11 4H13Q14 4 14 5V19Q14 20 13 20H11Q10 20 10 19ZM17 19V9Q17 8 18 8H20Q21 8 21 9V19Q21 20 20 20H18Q17 20 17 19Z")
val ProfileIcon = outline("Profile", "M8 7A4 4 0 1 0 16 7A4 4 0 1 0 8 7ZM4 21C4 12 20 12 20 21Z")
val ScanIcon = outline("Scan", "M3 8V5Q3 3 5 3H8M16 3H19Q21 3 21 5V8M3 16V19Q3 21 5 21H8M16 21H19Q21 21 21 19V16M3 12H21")
val EyeIcon = outline("Eye", "M2 12Q12 -2 22 12Q12 26 2 12ZM9 12A3 3 0 1 0 15 12A3 3 0 1 0 9 12Z")
val HiddenIcon = outline("Hidden", "M3 3L21 21M6 6.5Q4 8 2 12Q9 22 16 17M10 5.3Q17 4 22 12L19 15M10 10Q8 15 14 14")

private val categoryIcons by lazy {
    mapOf(
        "餐饮" to "M4 3V8Q4 11 7 11Q10 11 10 8V3M7 3V21M19 21V3Q14 5 14 14H19",
        "购物" to "M4 8H20L21 21H3ZM8 10V7A4 4 0 0 1 16 7V10",
        "交通" to "M3 16V12L6 5H18L21 12V18H3ZM4 11H20M6 18V20M18 18V20M7 14H8M16 14H17",
        "住宿" to "M3 5V20M21 20V13H3M7 13V9H11V13M13 13V8H18Q21 8 21 13",
        "日常" to "M3 5H8L12 8L16 5H21L23 11L19 13L18 11V21H6V11L5 13L1 11Z",
        "学习" to "M12 6Q8 3 2 5V19Q8 17 12 20Q16 17 22 19V5Q16 3 12 6V20",
        "人情" to "M12 21L4 13C-3 5 7 0 12 7C17 0 27 5 20 13Z",
        "娱乐" to "M8 6H16Q20 6 21 12L22 18Q21 22 16 16H8Q3 22 2 18L3 12Q4 6 8 6ZM6 11H10M8 9V13M15 12H15.1M18 10H18.1",
        "美妆" to "M8 21V12H16V21ZM9 12V6L15 3V12",
        "旅游" to "M3 7H21V20H3ZM9 7V4H15V7M7 7V20M17 7V20",
        "医疗" to "M9 3H15V9H21V15H15V21H9V15H3V9H9Z",
        "通讯" to "M7 3H17Q19 3 19 5V19Q19 21 17 21H7Q5 21 5 19V5Q5 3 7 3ZM11 17H13",
        "基金" to "M3 9L12 3L21 9ZM6 12V17M12 12V17M18 12V17M3 21H21",
        "工资" to "M3 5H21V19H3ZM9 12A3 3 0 1 0 15 12A3 3 0 1 0 9 12Z",
        "奖金" to "M3 8H21V12H3ZM5 12V21H19V12M12 8V21M12 8C0 8 8 -4 12 8C16 -4 24 8 12 8",
        "理财" to "M3 18L10 11L14 15L21 6M14 6H21V13",
        "红包" to "M5 3H19V21H5ZM5 8Q12 14 19 8M11 14H13",
        "退款" to "M9 4L3 10L9 16M3 10H15A5 5 0 1 1 15 20H12",
        "其他收入" to "M4 12H20M12 4V20",
        "其他" to "M3 3H10V10H3ZM14 3H21V10H14ZM3 14H10V21H3ZM14 14H21V21H14Z",
    ).mapValues { (category, path) -> outline(category, path) }
}

fun categoryIcon(category: String) = categoryIcons[category] ?: categoryIcons.getValue("其他")
