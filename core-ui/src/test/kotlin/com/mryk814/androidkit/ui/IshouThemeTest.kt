package com.mryk814.androidkit.ui

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IshouThemeTest {

    @Test
    fun matchesKotobaGlossaryLabels() {
        assertEquals("未送信", IshouLabels.UNSENT)
        assertEquals("届いた", IshouLabels.DELIVERED)
        assertEquals("受け取られなかった", IshouLabels.REJECTED)
        assertEquals("送り直す", IshouLabels.RESEND)
        assertEquals("つながる", IshouLabels.CONNECTED)
        assertEquals("つながらない", IshouLabels.DISCONNECTED)
        assertEquals("写し", IshouLabels.SNAPSHOT)
        assertEquals("持ち出す", IshouLabels.TAKE_OFFLINE)
    }

    @Test
    fun resolvesThemeModeDarkFlag() {
        assertTrue(ThemeMode.SYSTEM.isDark(systemDark = true))
        assertFalse(ThemeMode.SYSTEM.isDark(systemDark = false))
        assertFalse(ThemeMode.DAY.isDark(systemDark = true))
        assertTrue(ThemeMode.NIGHT.isDark(systemDark = false))
    }

    @Test
    fun preservesKotobaTokensAndCustomToolColor() {
        assertEquals(Color(0xFFF6F1E7), IshouPresets.Washi.paper)
        assertEquals(Color(0xFF26221F), IshouPresets.Washi.ink)
        assertEquals(Color(0xFF171513), IshouPresets.Sumi.paper)
        assertEquals(Color(0xFFECE6DC), IshouPresets.Sumi.ink)
        assertEquals(Color(0xFF101C30), IshouPresets.Aizome.paper)
        assertFalse(IshouPresets.Washi.isDark)
        assertTrue(IshouPresets.Sumi.isDark)
        assertTrue(IshouPresets.Aizome.isDark)

        val customized = IshouPresets.Washi.withTool(IshouToolColors.Enji)
        assertEquals(IshouToolColors.Enji, customized.tool)
        assertEquals(IshouToolColors.Enji, customized.toolStrong)

        val scheme = customized.toMaterialColorScheme()
        assertEquals(IshouToolColors.Enji, scheme.primary)
        assertEquals(IshouPresets.Washi.paper, scheme.background)
        assertEquals(IshouPresets.Washi.paperRaised, scheme.surface)
    }
}
