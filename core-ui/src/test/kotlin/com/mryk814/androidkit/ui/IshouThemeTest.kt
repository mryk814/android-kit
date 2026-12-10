package com.mryk814.androidkit.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IshouThemeTest {

    @Test
    fun resolvesThemeModeDarkFlag() {
        assertTrue(ThemeMode.SYSTEM.isDark(systemDark = true))
        assertFalse(ThemeMode.SYSTEM.isDark(systemDark = false))
        assertFalse(ThemeMode.DAY.isDark(systemDark = true))
        assertTrue(ThemeMode.NIGHT.isDark(systemDark = false))
    }

    @Test
    fun appliesCustomToolColor() {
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
