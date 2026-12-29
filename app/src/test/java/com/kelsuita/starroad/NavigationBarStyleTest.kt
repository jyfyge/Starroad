package com.kelsuita.starroad

import com.kelsuita.starroad.data.Appearance
import com.kelsuita.starroad.data.effectiveFloatingNavBarStyle
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NavigationBarStyleTest {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Test
    fun blurOffFallsBackLiquidGlassToMiuixGlassAndRestoresWhenBlurReturns() {
        // Blur ON: every style 0..3 passes through as-is
        assertEquals(0, effectiveFloatingNavBarStyle(0, blurActive = true))
        assertEquals(1, effectiveFloatingNavBarStyle(1, blurActive = true))
        assertEquals(2, effectiveFloatingNavBarStyle(2, blurActive = true))
        assertEquals(3, effectiveFloatingNavBarStyle(3, blurActive = true))

        // Blur OFF: Miuix floating (0), Miuix glass (1), and Mochi (3) stay intact;
        // Liquid glass (2) automatically falls back to Miuix glass (1).
        assertEquals(0, effectiveFloatingNavBarStyle(0, blurActive = false))
        assertEquals(1, effectiveFloatingNavBarStyle(1, blurActive = false))
        assertEquals(1, effectiveFloatingNavBarStyle(2, blurActive = false))
        assertEquals(3, effectiveFloatingNavBarStyle(3, blurActive = false))

        // Stored preference stays 2 so turning blur back ON restores Liquid glass automatically.
        val saved = Appearance(floatingNavBar = true, floatingNavBarStyle = 2, blurEnabled = false)
        assertEquals(1, effectiveFloatingNavBarStyle(saved.floatingNavBarStyle, blurActive = false))
        val reenabled = saved.copy(blurEnabled = true)
        assertEquals(2, effectiveFloatingNavBarStyle(reenabled.floatingNavBarStyle, blurActive = true))
    }

    @Test
    fun legacyAppearanceJsonDecodesWithMochiDefaultsAndRoundTrips() {
        val legacyJson = """{"floatingNavBar":true,"floatingNavBarStyle":2}"""
        val decoded = json.decodeFromString<Appearance>(legacyJson)
        assertEquals(2, decoded.floatingNavBarStyle)
        assertTrue(decoded.mochiTabBarIconOnly)
        assertTrue(decoded.mochiTabBarSelectedLabelOnly)
        assertEquals(0, decoded.mochiRailStyle)
        assertEquals(0, decoded.mochiRailIndicator)
        assertEquals(1, decoded.mochiRailLabelMode)
        assertTrue(decoded.mochiRailSolidSelected)
        assertFalse(decoded.mochiRailShowDividers)

        val custom = decoded.copy(
            floatingNavBarStyle = 3,
            mochiTabBarIconOnly = false,
            mochiTabBarSelectedLabelOnly = false,
            mochiRailStyle = 1,
            mochiRailIndicator = 1,
            mochiRailLabelMode = 0,
            mochiRailSolidSelected = false,
            mochiRailShowDividers = true,
        )
        val roundTripped = json.decodeFromString<Appearance>(json.encodeToString(custom))
        assertEquals(custom, roundTripped)
    }
}
