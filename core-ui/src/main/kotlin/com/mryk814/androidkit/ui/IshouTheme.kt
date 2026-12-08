package com.mryk814.androidkit.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver

/**
 * `kotoba/ishou/tokens.css` に定義された「道具の一色」パレット。
 * 各アプリが自分の道具色として [IshouTheme] の `toolColor` スロットへ渡す。
 */
object IshouToolColors {
    val Fukamidori = Color(0xFF2F5D50) // 深緑
    val Kaki = Color(0xFFC56A3D) // 柿色（印・大きな面向け）
    val KakiStrong = Color(0xFF9C4F26) // 柿色（文字・白字の面向け）
    val Enji = Color(0xFF8A2F3B) // えんじ
    val YamabukiCha = Color(0xFF7D6312) // 山吹茶
    val Nando = Color(0xFF26758F) // 納戸色
}

/**
 * 「紙と墨と印」（`kotoba/ishou/tokens.css` 準拠）の色トークン一式。
 */
@Immutable
data class IshouColors(
    val paper: Color,
    val paperRaised: Color,
    val paperSunken: Color,
    val ink: Color,
    val inkSecondary: Color,
    val inkFaint: Color,
    val rule: Color,
    val ai: Color,
    val aiStrong: Color,
    val aiBg: Color,
    val aiBd: Color,
    val seal: Color,
    val sealStrong: Color,
    val sealBg: Color,
    val sealBd: Color,
    val tool: Color = IshouToolColors.Fukamidori,
    val toolStrong: Color = tool,
    val isDark: Boolean,
) {
    val hairline: Color get() = ink.copy(alpha = if (isDark) 0.16f else 0.14f)
    val hairlineStrong: Color get() = ink.copy(alpha = if (isDark) 0.28f else 0.24f)

    fun withTool(toolColor: Color, toolStrongColor: Color = toolColor): IshouColors =
        copy(tool = toolColor, toolStrong = toolStrongColor)

    fun toMaterialColorScheme(): ColorScheme {
        val tint = ink.copy(alpha = 0.10f).compositeOver(paper)
        return if (isDark) {
            darkColorScheme(
                primary = toolStrong,
                onPrimary = paper,
                primaryContainer = tint,
                onPrimaryContainer = ink,
                secondary = ai,
                onSecondary = paper,
                secondaryContainer = aiBg,
                onSecondaryContainer = aiStrong,
                tertiary = seal,
                onTertiary = paper,
                tertiaryContainer = sealBg,
                onTertiaryContainer = sealStrong,
                background = paper,
                onBackground = ink,
                surface = paperRaised,
                onSurface = ink,
                surfaceVariant = paperSunken,
                onSurfaceVariant = inkSecondary,
                outline = inkFaint,
                outlineVariant = rule,
                error = seal,
                onError = paper,
                errorContainer = sealBg,
                onErrorContainer = sealStrong,
            )
        } else {
            lightColorScheme(
                primary = toolStrong,
                onPrimary = paperRaised,
                primaryContainer = tint,
                onPrimaryContainer = ink,
                secondary = ai,
                onSecondary = paperRaised,
                secondaryContainer = aiBg,
                onSecondaryContainer = aiStrong,
                tertiary = seal,
                onTertiary = paperRaised,
                tertiaryContainer = sealBg,
                onTertiaryContainer = sealStrong,
                background = paper,
                onBackground = ink,
                surface = paperRaised,
                onSurface = ink,
                surfaceVariant = paperSunken,
                onSurfaceVariant = inkSecondary,
                outline = inkFaint,
                outlineVariant = rule,
                error = sealStrong,
                onError = paperRaised,
                errorContainer = sealBg,
                onErrorContainer = sealStrong,
            )
        }
    }
}

/**
 * 標準プリセット:
 * - [Washi]: 昼＝和紙（`kotoba/ishou/tokens.css` 既定）
 * - [Sumi]: 夜＝墨（`kotoba/ishou/tokens.css` dark）
 * - [Aizome]: 夜＝藍染紙（`teqtek` 系の夜の紙）
 */
object IshouPresets {
    val Washi = IshouColors(
        paper = Color(0xFFF6F1E7),
        paperRaised = Color(0xFFFFFDF8),
        paperSunken = Color(0xFFECE6DA),
        ink = Color(0xFF26221F),
        inkSecondary = Color(0xFF6B645C),
        inkFaint = Color(0xFF9A948A),
        rule = Color(0xFFE2DCCF),
        ai = Color(0xFF2F4B8A),
        aiStrong = Color(0xFF243C72),
        aiBg = Color(0xFFE3E8F3),
        aiBd = Color(0xFFB9C6E0),
        seal = Color(0xFFB4472F),
        sealStrong = Color(0xFFA03D27),
        sealBg = Color(0xFFF8E6E0),
        sealBd = Color(0xFFE6B7A9),
        isDark = false,
    )

    val Sumi = IshouColors(
        paper = Color(0xFF171513),
        paperRaised = Color(0xFF201E1B),
        paperSunken = Color(0xFF2A2723),
        ink = Color(0xFFECE6DC),
        inkSecondary = Color(0xFFA8A196),
        inkFaint = Color(0xFF6D675F),
        rule = Color(0xFF34302B),
        ai = Color(0xFF8FA6DC),
        aiStrong = Color(0xFFB3C3E8),
        aiBg = Color(0xFF1D2638),
        aiBd = Color(0xFF34446A),
        seal = Color(0xFFE08A72),
        sealStrong = Color(0xFFEBA48F),
        sealBg = Color(0xFF33201A),
        sealBd = Color(0xFF5A3529),
        isDark = true,
    )

    val Aizome = IshouColors(
        paper = Color(0xFF101C30),
        paperRaised = Color(0xFF182844),
        paperSunken = Color(0xFF0B1424),
        ink = Color(0xFFF2EEE4), // 胡粉
        inkSecondary = Color(0xFFC2C9D6),
        inkFaint = Color(0xFF7B8AA2),
        rule = Color(0xFF243450),
        ai = Color(0xFF7FC7CF), // 浅葱
        aiStrong = Color(0xFFA4DCE2),
        aiBg = Color(0xFF162A36),
        aiBd = Color(0xFF2C5162),
        seal = Color(0xFFE8563A), // 銀朱
        sealStrong = Color(0xFFF27D66),
        sealBg = Color(0xFF341C1B),
        sealBd = Color(0xFF64312C),
        isDark = true,
    )
}

enum class IshouDarkPreset {
    SUMI,
    AIZOME,
}

enum class ThemeMode {
    SYSTEM,
    DAY,
    NIGHT,
    ;

    fun isDark(systemDark: Boolean): Boolean = when (this) {
        SYSTEM -> systemDark
        DAY -> false
        NIGHT -> true
    }
}

val LocalIshouColors = staticCompositionLocalOf { IshouPresets.Washi }

@Composable
fun IshouTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    darkPreset: IshouDarkPreset = IshouDarkPreset.SUMI,
    toolColor: Color = IshouToolColors.Fukamidori,
    toolStrongColor: Color = toolColor,
    content: @Composable () -> Unit,
) {
    val colors = remember(darkTheme, darkPreset, toolColor, toolStrongColor) {
        val base = when {
            !darkTheme -> IshouPresets.Washi
            darkPreset == IshouDarkPreset.AIZOME -> IshouPresets.Aizome
            else -> IshouPresets.Sumi
        }
        base.withTool(toolColor = toolColor, toolStrongColor = toolStrongColor)
    }
    val colorScheme = remember(colors) { colors.toMaterialColorScheme() }

    CompositionLocalProvider(LocalIshouColors provides colors) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content,
        )
    }
}
