package com.dynast.airtether.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.dynast.airtether.ui.layout.MaterialBreakpoint
import com.dynast.airtether.ui.layout.expressiveSpacingFor
import com.dynast.airtether.ui.theme.harmonizeColor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class ExpressiveLayoutAndThemeTest {

    @Test
    fun breakpointsFollowMaterial3IO2026Thresholds() {
        assertEquals(MaterialBreakpoint.COMPACT, MaterialBreakpoint.fromWidth(412.dp))
        assertEquals(MaterialBreakpoint.MEDIUM, MaterialBreakpoint.fromWidth(600.dp))
        assertEquals(MaterialBreakpoint.EXPANDED, MaterialBreakpoint.fromWidth(840.dp))
        assertEquals(MaterialBreakpoint.LARGE, MaterialBreakpoint.fromWidth(1280.dp))
        assertEquals(MaterialBreakpoint.EXTRA_LARGE, MaterialBreakpoint.fromWidth(1600.dp))

        assertFalse(MaterialBreakpoint.COMPACT.isTwoPane)
        assertTrue(MaterialBreakpoint.MEDIUM.isTwoPane)
        assertTrue(MaterialBreakpoint.EXPANDED.supportsResizablePanes)
        assertFalse(MaterialBreakpoint.MEDIUM.supportsResizablePanes)
    }

    @Test
    fun spacingTokensAdaptOn8dpScale() {
        val compact = expressiveSpacingFor(MaterialBreakpoint.COMPACT)
        val expanded = expressiveSpacingFor(MaterialBreakpoint.EXPANDED)

        assertEquals(16.dp, compact.windowMargin)
        assertEquals(24.dp, expanded.windowMargin)
        assertEquals(24.dp, expanded.paneGap)
        assertEquals(0.28f, expanded.defaultFilmstripFraction)
    }

    @Test
    fun harmonizeColorBlendsSubtlyTowardPrimary() {
        val base = Color(0xFF34D399)
        val primary = Color(0xFF7DD3FC)
        val harmonized = harmonizeColor(base, primary, factor = 0.16f)

        assertNotEquals(base, harmonized)
        assertNotEquals(primary, harmonized)
    }
}
