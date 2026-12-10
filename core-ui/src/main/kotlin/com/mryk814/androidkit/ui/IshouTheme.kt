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

// 色値の正本は kotoba の ishou/tokens.css。写しは core-ui/ishou/tokens.json にあり、
// IshouTokensSyncTest が下の値との食い違いを落とす。値を直す時は先に正本を直して写し直す。

/**
 * `kotoba/ishou/tokens.css` に定義された「道具の一色」パレット。
 * 各アプリが自分の道具色として [IshouTheme] の `toolColor` スロットへ渡す。
 */
object IshouToolColors {
    val Fukamidori = Color(0xFF2F5D50) // 深緑
    val Kaki = Color(0xFFC56A3D) // 柿色（印・大きな面向け）
    val KakiStrong = Color(0xFF9C4F26) // 柿色（文字・白字の面向け）
    val Enji = Color(0xFF8A2F3B) // えんじ
    val YamabukiCha = Color(0xFFA6720E) // 山吹茶（紙の上で 3.6。文字には使えない）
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
    /** 意味の印：望む（`--color-wish`）。 */
    val wish: Color,
    /** 意味の印：聞いた（`--color-heard`）。 */
    val heard: Color,
    /** 意味の印：好き（`--color-like`）。 */
    val like: Color,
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
 * - [Aizome]: 夜＝藍染紙（`kotoba/ishou/tokens.css` dark。正本の夜は藍染紙）
 * - [Sumi]: 夜＝墨（正本が藍染紙へ移る前の dark。今は正本の外にあり、写しの検査も受けない）
 */
object IshouPresets {
    val Washi = IshouColors(
        paper = Color(0xFFF5EFE4),
        paperRaised = Color(0xFFFFFDF9),
        paperSunken = Color(0xFFECE6DA),
        ink = Color(0xFF1F1C19),
        inkSecondary = Color(0xFF5A544D),
        inkFaint = Color(0xFF8C857B),
        rule = Color(0xFFE2DCCF),
        ai = Color(0xFF2B4785),
        aiStrong = Color(0xFF243C72),
        aiBg = Color(0xFFE3E8F3),
        aiBd = Color(0xFFB9C6E0),
        seal = Color(0xFFB83F28),
        sealStrong = Color(0xFFA03D27),
        sealBg = Color(0xFFF8E6E0),
        sealBd = Color(0xFFE6B7A9),
        wish = Color(0xFF4A7A37), // 若竹
        heard = Color(0xFF6B4C8C), // 江戸紫
        like = Color(0xFFA6720E), // 山吹茶
        isDark = false,
    )

    // 正本の dark のうち paperSunken / rule / ai・seal の strong・bg・bd は、
    // 藍染紙へ移った時に写されず墨の頃の暖色のまま残っている。ここは藍染紙向けの値を持ち続け、
    // 食い違いは IshouTokensSyncTest の既知の差として数える（正本が直れば検査が知らせる）。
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
        wish = Color(0xFF93C46F), // 萌黄
        heard = Color(0xFFB7A0DA), // 藤
        like = Color(0xFFF0B429), // 山吹
        isDark = true,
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
        wish = Color(0xFF93C46F),
        heard = Color(0xFFB7A0DA),
        like = Color(0xFFF0B429),
        isDark = true,
    )
}

enum class IshouDarkPreset {
    AIZOME,
    SUMI,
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
    darkPreset: IshouDarkPreset = IshouDarkPreset.AIZOME,
    toolColor: Color = IshouToolColors.Fukamidori,
    toolStrongColor: Color = toolColor,
    content: @Composable () -> Unit,
) {
    val colors = remember(darkTheme, darkPreset, toolColor, toolStrongColor) {
        val base = when {
            !darkTheme -> IshouPresets.Washi
            darkPreset == IshouDarkPreset.SUMI -> IshouPresets.Sumi
            else -> IshouPresets.Aizome
        }
        base.withTool(toolColor = toolColor, toolStrongColor = toolStrongColor)
    }
    IshouTheme(colors = colors, content = content)
}

/**
 * 組み上がった色の組をそのまま当てる入口。
 * 季節で紙を移すなど、プリセットを `copy` で変えた組を使うアプリ向け。
 */
@Composable
fun IshouTheme(
    colors: IshouColors,
    content: @Composable () -> Unit,
) {
    val colorScheme = remember(colors) { colors.toMaterialColorScheme() }

    CompositionLocalProvider(LocalIshouColors provides colors) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content,
        )
    }
}
