package com.kelsuita.starroad.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.captionBar
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassNavigationRailDefaults
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.glass.glassSearchBarTransition
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * When true (on secondary roots inside wide-screen dual-pane settings),
 * [StarroadTopAppBar] hides its leading back/navigation icon without altering page signatures.
 */
internal val LocalHideTopBarBack = compositionLocalOf { false }

/**
 * Top bar in either of Miuix 0.9.5's official styles:
 * - [glass] true: OS4 [GlassTopAppBar] using [GlassTopAppBarDefaults.bandBrush] and the same
 *   [MiuixScrollBehavior] / scroll state wiring as the official demo.
 * - otherwise: the plain [TopAppBar] branch with the page color painted behind a transparent bar.
 *
 * Actions inside the bar should use [TopBarIconButton] so they switch to [GlassIconButton] only
 * when the glass bar is actually active.
 */
@Composable
internal fun StarroadTopAppBar(
    title: String,
    subtitle: String = "",
    expandable: Boolean = true,
    forceCompact: Boolean = false,
    glass: Boolean,
    pageBackground: Color,
    backdrop: Backdrop?,
    isContentScrolled: Boolean = false,
    scrollBehavior: ScrollBehavior? = null,
    centerObstructionStart: Dp = Dp.Unspecified,
    titleAlpha: () -> Float = { 1f },
    fadeTitleWithGlassRail: Boolean = false,
    searchExpanded: Boolean? = null,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    showAlternateButtons: Boolean? = null,
    alternateNavigationIcon: (@Composable () -> Unit)? = null,
    alternateActions: (@Composable RowScope.() -> Unit)? = null,
) {
    val effectiveExpandable = expandable && !forceCompact && !isMiuixWideWindow()
    val resolvedNavigationIcon: @Composable () -> Unit = if (LocalHideTopBarBack.current) {
        {}
    } else {
        navigationIcon
    }
    val useAlternatePlain = showAlternateButtons == true
    val plainNavigationIcon: @Composable () -> Unit = if (useAlternatePlain && alternateNavigationIcon != null) {
        alternateNavigationIcon
    } else {
        resolvedNavigationIcon
    }
    val plainActions: @Composable RowScope.() -> Unit = if (useAlternatePlain && alternateActions != null) {
        alternateActions
    } else {
        actions
    }
    val glassRail = LocalGlassRailState.current
    val resolvedCenterObstructionStart = when {
        centerObstructionStart != Dp.Unspecified -> centerObstructionStart
        fadeTitleWithGlassRail && glassRail != null && !glassRail.expanded && glassRail.collapsedWidth > 0.dp ->
            glassRail.collapsedStart
        else -> Dp.Unspecified
    }
    val resolvedTitleAlpha: () -> Float = if (fadeTitleWithGlassRail && glassRail != null) {
        { titleAlpha() * glassRail.progress }
    } else {
        titleAlpha
    }
    val baseContentModifier = Modifier
        .horizontalSafeAndRailPadding(clearCollapsedCapsule = !fadeTitleWithGlassRail)
    val searchTransitionModifier = if (searchExpanded != null) {
        Modifier.glassSearchBarTransition(searchExpanded, glass) { 1f }
    } else {
        Modifier
    }
    if (glass && backdrop != null) {
        val bandBrush = remember(pageBackground) {
            GlassTopAppBarDefaults.bandBrush(pageBackground)
        }
        val alignedTopModifier = (if (glassRail != null) {
            val safe = WindowInsets.systemBars
                .union(WindowInsets.captionBar)
                .union(WindowInsets.displayCutout)
            val alignedTop = remember(safe) {
                safe.union(WindowInsets(top = GlassNavigationRailDefaults.MinTopInset))
            }
            baseContentModifier
                .windowInsetsPadding(alignedTop.only(WindowInsetsSides.Top))
                .consumeWindowInsets(WindowInsets.systemBars.only(WindowInsetsSides.Top))
        } else {
            baseContentModifier
        }).then(searchTransitionModifier)
        val glassActions: @Composable RowScope.() -> Unit = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                content = actions,
            )
        }
        val glassAlternateActions: (@Composable RowScope.() -> Unit)? = alternateActions?.let { alt ->
            {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    alt()
                }
            }
        }
        CompositionLocalProvider(LocalTopBarGlass provides true) {
            GlassTopAppBar(
                title = title,
                subtitle = subtitle,
                expandable = effectiveExpandable,
                backdrop = backdrop,
                isContentScrolled = isContentScrolled,
                progressiveBlur = true,
                bandBrush = bandBrush,
                scrollBehavior = scrollBehavior,
                titleAlpha = resolvedTitleAlpha,
                centerObstructionStart = resolvedCenterObstructionStart,
                contentModifier = alignedTopModifier,
                defaultWindowInsetsPadding = glassRail == null,
                navigationIcon = resolvedNavigationIcon,
                actions = glassActions,
                showAlternateButtons = showAlternateButtons,
                alternateNavigationIcon = alternateNavigationIcon,
                alternateActions = glassAlternateActions,
            )
        }
    } else if (!effectiveExpandable) {
        val resolvedTitleColor = MiuixTheme.colorScheme.onSurface.copy(alpha = resolvedTitleAlpha())
        CompositionLocalProvider(LocalTopBarGlass provides false) {
            SmallTopAppBar(
                title = title,
                subtitle = subtitle,
                modifier = Modifier
                    .background(pageBackground)
                    .then(baseContentModifier)
                    .then(searchTransitionModifier),
                color = Color.Transparent,
                titleColor = resolvedTitleColor,
                scrollBehavior = scrollBehavior,
                centerObstructionStart = resolvedCenterObstructionStart,
                navigationIcon = plainNavigationIcon,
                actions = plainActions,
            )
        }
    } else {
        val resolvedTitleColor = MiuixTheme.colorScheme.onSurface.copy(alpha = resolvedTitleAlpha())
        CompositionLocalProvider(LocalTopBarGlass provides false) {
            TopAppBar(
                title = title,
                subtitle = subtitle,
                modifier = Modifier
                    .background(pageBackground)
                    .then(baseContentModifier)
                    .then(searchTransitionModifier),
                expandable = true,
                color = Color.Transparent,
                titleColor = resolvedTitleColor,
                largeTitleColor = resolvedTitleColor,
                scrollBehavior = scrollBehavior,
                centerObstructionStart = resolvedCenterObstructionStart,
                navigationIcon = plainNavigationIcon,
                actions = plainActions,
            )
        }
    }
}

/** Top-bar action: [GlassIconButton] on the OS4 glass bar, standard [IconButton] otherwise. */
@Composable
internal fun TopBarIconButton(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = MiuixTheme.colorScheme.onSurface,
) {
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val mirrorInRtl = isRtl && (icon === iconBack || icon === iconChevronForward)
    val iconMod = if (mirrorInRtl) Modifier.graphicsLayer { scaleX = -1f } else Modifier
    if (LocalTopBarGlass.current) {
        GlassIconButton(onClick = onClick, modifier = modifier) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = iconMod.size(28.dp),
                tint = tint,
            )
        }
    } else {
        IconButton(onClick = onClick, modifier = modifier) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = iconMod,
                tint = tint,
            )
        }
    }
}

/** Remembered `overScrollVertical` offset bridge matching official Miuix demos. */
@Composable
internal fun rememberOverscrollOffsetHandler(scrollBehavior: ScrollBehavior): (Float) -> Unit {
    val state = scrollBehavior.state
    return remember(state) { { state.overscrollOffset = it } }
}
