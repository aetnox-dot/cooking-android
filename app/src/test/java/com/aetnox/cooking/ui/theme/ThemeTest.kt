package com.aetnox.cooking.ui.theme

import com.aetnox.cooking.ui.util.AppIconVariant
import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeTest {

    @Test
    fun testNothingThemePaletteColors() {
        val dark = NothingDarkPalette
        val light = NothingLightPalette

        // OLED Pitch Black Background #000000
        assertEquals(Color(0xFF000000), dark.surface)
        assertEquals(Color(0xFF141414), dark.surfaceContainerLow)

        // Surface Cards #141414
        assertEquals(Color(0xFF141414), dark.surfaceVariant)
        assertEquals(Color(0xFF242424), dark.surfaceContainerHigh)

        // Accent Nothing Red #D71921
        assertEquals(Color(0xFFD71921), dark.primary)

        // Light mode background #F4F4F4 and cards #FFFFFF
        assertEquals(Color(0xFFF4F4F4), light.surface)
        assertEquals(Color(0xFFFFFFFF), light.surfaceVariant)
        assertEquals(Color(0xFFD71921), light.primary)
    }

    @Test
    fun testAppThemeNothingProperties() {
        val theme = AppTheme.NOTHING
        assertTrue(theme.alwaysDark)
        assertEquals(NothingDarkPalette, theme.darkPalette())
        assertEquals(NothingLightPalette, theme.lightPalette())
    }

    @Test
    fun testAppIconVariantAliases() {
        assertEquals("com.aetnox.cooking.MainActivityAliasDefault", AppIconVariant.DEFAULT.aliasName)
        assertEquals("com.aetnox.cooking.MainActivityAliasMochi", AppIconVariant.MOCHI.aliasName)
        assertEquals("com.aetnox.cooking.MainActivityAliasNeon", AppIconVariant.NEON.aliasName)
        assertEquals("com.aetnox.cooking.MainActivityAliasNightChef", AppIconVariant.NIGHT_CHEF.aliasName)
        assertEquals("com.aetnox.cooking.MainActivityAliasNothing", AppIconVariant.NOTHING.aliasName)
        assertEquals(5, AppIconVariant.entries.size)
    }

    @Test
    fun testThemeVersionGroupingAndMochiPalette() {
        val core = AppTheme.byVersionGroup(ThemeVersionGroup.CORE)
        val v2 = AppTheme.byVersionGroup(ThemeVersionGroup.V2_0_0)
        val v1 = AppTheme.byVersionGroup(ThemeVersionGroup.V1_0_0)

        assertEquals(listOf(AppTheme.SYSTEM, AppTheme.NOTHING), core)
        assertEquals(listOf(AppTheme.MOCHI), v2)
        assertTrue(AppTheme.HERBAL in v1 && AppTheme.CUSTOM in v1)
        assertEquals(MochiLightPalette, AppTheme.MOCHI.lightPalette())
        assertEquals(MochiDarkPalette, AppTheme.MOCHI.darkPalette())
    }

    @Test
    fun testDeviceUtilsIsNothingDeviceDefaultFalse() {
        val isNothing = com.aetnox.cooking.data.remote.DeviceUtils.isNothingDevice()
        // On standard JVM unit test environment Build.MANUFACTURER is null/empty
        assertEquals(false, isNothing)
    }
}
