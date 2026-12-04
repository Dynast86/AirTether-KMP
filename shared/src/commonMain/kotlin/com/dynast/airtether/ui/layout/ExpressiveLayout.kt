package com.dynast.airtether.ui.layout

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Material 3 Expressive (Google I/O 2026) 5-tier adaptive window width breakpoints.
 */
enum class MaterialBreakpoint {
    /** < 600dp: Phones in portrait */
    COMPACT,

    /** 600dp..839dp: Large foldables / portrait tablets */
    MEDIUM,

    /** 840dp..1199dp: Landscape tablets */
    EXPANDED,

    /** 1200dp..1599dp: Desktop windows / large tablets */
    LARGE,

    /** >= 1600dp: Ultrawide / desktop monitors */
    EXTRA_LARGE;

    val isTwoPane: Boolean
        get() = this != COMPACT

    val supportsResizablePanes: Boolean
        get() = this == EXPANDED || this == LARGE || this == EXTRA_LARGE

    companion object {
        fun fromWidth(width: Dp): MaterialBreakpoint = when {
            width < 600.dp -> COMPACT
            width < 840.dp -> MEDIUM
            width < 1200.dp -> EXPANDED
            width < 1600.dp -> LARGE
            else -> EXTRA_LARGE
        }
    }
}

/**
 * Material 3 Expressive 8dp-scale adaptive spacing tokens derived from the active [MaterialBreakpoint].
 */
@Immutable
data class ExpressiveSpacing(
    val breakpoint: MaterialBreakpoint,
    val windowMargin: Dp,
    val paneGap: Dp,
    val paneCornerRadius: Dp,
    val paneInnerPadding: Dp,
    val sectionGap: Dp,
    val listItemGap: Dp,
    val topBarHeight: Dp,
    val defaultFilmstripFraction: Float,
)

fun expressiveSpacingFor(breakpoint: MaterialBreakpoint): ExpressiveSpacing = when (breakpoint) {
    MaterialBreakpoint.COMPACT -> ExpressiveSpacing(
        breakpoint = breakpoint,
        windowMargin = 16.dp,
        paneGap = 12.dp,
        paneCornerRadius = 20.dp,
        paneInnerPadding = 12.dp,
        sectionGap = 12.dp,
        listItemGap = 4.dp,
        topBarHeight = 56.dp,
        defaultFilmstripFraction = 0.42f,
    )
    MaterialBreakpoint.MEDIUM -> ExpressiveSpacing(
        breakpoint = breakpoint,
        windowMargin = 16.dp,
        paneGap = 16.dp,
        paneCornerRadius = 20.dp,
        paneInnerPadding = 12.dp,
        sectionGap = 16.dp,
        listItemGap = 4.dp,
        topBarHeight = 60.dp,
        defaultFilmstripFraction = 0.34f,
    )
    MaterialBreakpoint.EXPANDED -> ExpressiveSpacing(
        breakpoint = breakpoint,
        windowMargin = 24.dp,
        paneGap = 24.dp,
        paneCornerRadius = 24.dp,
        paneInnerPadding = 16.dp,
        sectionGap = 16.dp,
        listItemGap = 4.dp,
        topBarHeight = 64.dp,
        defaultFilmstripFraction = 0.28f,
    )
    MaterialBreakpoint.LARGE -> ExpressiveSpacing(
        breakpoint = breakpoint,
        windowMargin = 24.dp,
        paneGap = 24.dp,
        paneCornerRadius = 24.dp,
        paneInnerPadding = 16.dp,
        sectionGap = 16.dp,
        listItemGap = 4.dp,
        topBarHeight = 64.dp,
        defaultFilmstripFraction = 0.28f,
    )
    MaterialBreakpoint.EXTRA_LARGE -> ExpressiveSpacing(
        breakpoint = breakpoint,
        windowMargin = 24.dp,
        paneGap = 24.dp,
        paneCornerRadius = 24.dp,
        paneInnerPadding = 20.dp,
        sectionGap = 20.dp,
        listItemGap = 4.dp,
        topBarHeight = 64.dp,
        defaultFilmstripFraction = 0.26f,
    )
}

/**
 * Material 3 Expressive segmented list item shape:
 * outer corners use [outerRadius], adjacent inner corners use [innerRadius],
 * and selected items morph into a prominent rounded card ([selectedRadius]).
 */
fun expressiveSegmentedItemShape(
    index: Int,
    totalCount: Int,
    isSelected: Boolean,
    outerRadius: Dp = 20.dp,
    innerRadius: Dp = 6.dp,
    selectedRadius: Dp = 20.dp
): Shape {
    if (isSelected || totalCount <= 1) {
        return RoundedCornerShape(selectedRadius)
    }
    val topRadius = if (index == 0) outerRadius else innerRadius
    val bottomRadius = if (index == totalCount - 1) outerRadius else innerRadius
    return RoundedCornerShape(
        topStart = topRadius,
        topEnd = topRadius,
        bottomStart = bottomRadius,
        bottomEnd = bottomRadius
    )
}

val LocalExpressiveSpacing = staticCompositionLocalOf {
    expressiveSpacingFor(MaterialBreakpoint.EXPANDED)
}
