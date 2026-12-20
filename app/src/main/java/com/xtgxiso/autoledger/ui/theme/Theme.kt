package com.xtgxiso.autoledger.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.xtgxiso.autoledger.util.Categories

val Accent = Color(0xFF5144BD)
val AccentSoft = Color(0xFFE9E8FC)
val ExpenseColor = Color(0xFFB63D61)
val IncomeColor = Color(0xFF245EB6)
val TextMain = Color(0xFF20213D)
val TextSub = Color(0xFF585C79)
val PageBg = Color(0xFFF4F4FF)
val HairLine = Color(0x19827BA6)
val NavyPill = Accent

private val LightColors = lightColorScheme(
    primary = Accent,
    onPrimary = Color.White,
    primaryContainer = AccentSoft,
    onPrimaryContainer = Color(0xFF211F4B),
    secondary = Color(0xFF706DAA),
    secondaryContainer = AccentSoft,
    onSecondaryContainer = Color(0xFF211F4B),
    background = PageBg,
    onBackground = TextMain,
    surface = Color.White,
    onSurface = TextMain,
    surfaceVariant = Color(0xFFECECF9),
    onSurfaceVariant = TextSub,
    outline = Color(0xFFB9B8D7),
    outlineVariant = HairLine,
    error = ExpenseColor,
)

/** 分类配色：与浅色光场搭配 */
val CategoryPalette = listOf(
    Color(0xFF6954C0),
    Color(0xFFC08038),
    Color(0xFF497DAE),
    Color(0xFFB36174),
    Color(0xFF8072AB),
    Color(0xFF3971BD),
    Color(0xFF8E803F),
    Color(0xFF657289),
)

fun colorForCategory(category: String): Color {
    val idx = Categories.expense.indexOf(category).takeIf { it >= 0 } ?: 0
    return CategoryPalette[idx % CategoryPalette.size]
}

@Composable
fun AutoLedgerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        typography = Typography(),
        content = content,
    )
}
