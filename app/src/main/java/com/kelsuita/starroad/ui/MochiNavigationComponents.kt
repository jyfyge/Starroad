package com.kelsuita.starroad.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.toImmutableList
import top.yukonga.miuix.kmp.theme.MiuixTheme
import ui.feice.mochi.basic.MochiTabBar
import ui.feice.mochi.basic.MochiTabBarDefaults
import ui.feice.mochi.basic.MochiTabItem
import ui.feice.mochi.effect.glass.MochiBackdrop
import ui.feice.mochi.navigation.MochiNavigationRail
import ui.feice.mochi.navigation.MochiNavigationRailDefaults
import ui.feice.mochi.navigation.MochiNavigationRailIndicator
import ui.feice.mochi.navigation.MochiNavigationRailPreset
import ui.feice.mochi.navigation.MochiNavigationRailStyle
import ui.feice.mochi.theme.MochiHostTheme
import ui.feice.mochi.theme.MochiMaterials
import ui.feice.mochi.theme.MochiShadows
import ui.feice.mochi.theme.MochiTheme
import ui.feice.mochi.theme.darkColorScheme
import ui.feice.mochi.theme.defaultShapes
import ui.feice.mochi.theme.defaultTextStyles
import ui.feice.mochi.theme.lightColorScheme
import ui.feice.mochi.theme.mochiGlassMaterials

/**
 * Isolated [MochiHostTheme] bridge so ONLY the Mochi navigation bar / rail adopts Mochi styling
 * and AGSL liquid glass while all other screens, windows, and system bars remain pure Miuix.
 */
@Composable
internal fun MochiNavThemeBridge(
    selectedColor: Color,
    isDark: Boolean,
    glassEnabled: Boolean,
    content: @Composable () -> Unit,
) {
    val miuix = MiuixTheme.colorScheme
    val base = remember(selectedColor, isDark) {
        if (isDark) darkColorScheme(keyColor = selectedColor) else lightColorScheme(keyColor = selectedColor)
    }
    val colors = remember(base, miuix, selectedColor) {
        base.copy(
            primary = selectedColor,
            onPrimary = miuix.onPrimary,
            primaryContainer = miuix.tertiaryContainer,
            onPrimaryContainer = miuix.onTertiaryContainer,
            background = miuix.background,
            onBackground = miuix.onBackground,
            surface = miuix.surface,
            onSurface = miuix.onSurface,
            onSurfaceVariant = miuix.onSurfaceVariantSummary,
            surfaceContainer = miuix.surfaceContainer,
            surfaceContainerHigh = miuix.surfaceContainerHigh,
        )
    }
    val materials = remember(glassEnabled) {
        if (glassEnabled) mochiGlassMaterials(scrollEdge = null) else MochiMaterials(scrollEdge = null)
    }
    val shadows = remember { MochiShadows() }
    val textStyles = remember { defaultTextStyles() }
    val shapes = remember { defaultShapes() }
    MochiHostTheme(
        colors = colors,
        textStyles = textStyles,
        shapes = shapes,
        materials = materials,
        shadows = shadows,
        content = content,
    )
}

@Composable
internal fun MochiBottomNavigationBar(
    items: List<Pair<String, ImageVector>>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    selectedColor: Color,
    isDark: Boolean,
    blurActive: Boolean,
    mochiBackdrop: MochiBackdrop?,
    iconOnly: Boolean = false,
    selectedLabelOnly: Boolean = false,
    defaultWindowInsetsPadding: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val useGlass = blurActive && mochiBackdrop != null
    val tabItems = remember(items) {
        items.map { (label, icon) -> MochiTabItem(label = label, icon = icon) }.toImmutableList()
    }
    val behavior = remember(iconOnly, selectedLabelOnly) {
        if (iconOnly) {
            MochiTabBarDefaults.iconOnlyBehavior(selectedLabelOnly = selectedLabelOnly)
        } else {
            MochiTabBarDefaults.behavior(selectedLabelOnly = selectedLabelOnly)
        }
    }
    val miuix = MiuixTheme.colorScheme
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        MochiNavThemeBridge(
            selectedColor = selectedColor,
            isDark = isDark,
            glassEnabled = useGlass,
        ) {
            val colors = if (useGlass) {
                MochiTabBarDefaults.colors(selectedContent = selectedColor)
            } else {
                MochiTabBarDefaults.colors(
                    container = miuix.surfaceContainer,
                    indicator = miuix.tertiaryContainer,
                    selectedContent = selectedColor,
                    content = miuix.onSurfaceVariantSummary,
                )
            }
            MochiTabBar(
                selectedIndex = selectedIndex.coerceIn(0, (tabItems.size - 1).coerceAtLeast(0)),
                onSelect = onSelect,
                items = tabItems,
                modifier = Modifier.padding(
                    start = 16.dp,
                    end = 16.dp,
                    bottom = if (defaultWindowInsetsPadding) 12.dp else 0.dp,
                ),
                colors = colors,
                behavior = behavior,
                windowInsets = if (defaultWindowInsetsPadding) MochiTabBarDefaults.windowInsets else WindowInsets(0),
                material = if (useGlass) MochiTheme.materials.bar else null,
                backdrop = if (useGlass) mochiBackdrop else null,
            )
        }
    }
}

@Composable
internal fun MochiSideNavigationRail(
    items: List<Pair<String, ImageVector>>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    selectedColor: Color,
    isDark: Boolean,
    blurActive: Boolean,
    railStyle: Int,
    railIndicator: Int,
    railLabelMode: Int,
    solidSelected: Boolean,
    showDividers: Boolean,
    containerColor: Color,
    applyWindowInsets: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val tabItems = remember(items) {
        items.map { (label, icon) -> MochiTabItem(label = label, icon = icon) }.toImmutableList()
    }
    val style = if (railStyle == 1) MochiNavigationRailStyle.Floating else MochiNavigationRailStyle.Docked
    val indicator = if (railIndicator == 1) MochiNavigationRailIndicator.Tile else MochiNavigationRailIndicator.Pill
    val behavior = remember(railLabelMode) {
        when (railLabelMode) {
            0 -> MochiNavigationRailDefaults.behavior(showLabels = true, selectedLabelOnly = false)
            2 -> MochiTabBarDefaults.iconOnlyBehavior()
            else -> MochiNavigationRailDefaults.behavior(showLabels = true, selectedLabelOnly = true)
        }
    }
    val dividersAfter = remember(showDividers, items.size) {
        if (showDividers && items.size >= 3) setOf(items.lastIndex - 1) else emptySet()
    }
    val insetsModifier = if (applyWindowInsets) {
        Modifier.windowInsetsPadding(
            WindowInsets.systemBars
                .union(WindowInsets.displayCutout)
                .only(WindowInsetsSides.Vertical + WindowInsetsSides.Start),
        )
    } else {
        Modifier
    }
    MochiNavThemeBridge(
        selectedColor = selectedColor,
        isDark = isDark,
        glassEnabled = blurActive,
    ) {
        val railColors = MochiNavigationRailDefaults.colors(
            solidSelected = solidSelected,
            style = style,
            container = containerColor,
            selectedContent = if (solidSelected) MiuixTheme.colorScheme.onTertiaryContainer else selectedColor,
            content = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            indicator = MiuixTheme.colorScheme.tertiaryContainer,
        )
        MochiNavigationRail(
            items = tabItems,
            selectedIndex = selectedIndex.coerceIn(0, (tabItems.size - 1).coerceAtLeast(0)),
            onSelect = onSelect,
            modifier = modifier.then(insetsModifier),
            behavior = behavior,
            style = style,
            indicator = indicator,
            solidSelected = solidSelected,
            colors = railColors,
            dividersAfter = dividersAfter,
            footer = null,
        )
    }
}

internal fun MochiNavigationRailPreset.toStarroadConfig(): MochiRailPresetConfig = MochiRailPresetConfig(
    style = if (style == MochiNavigationRailStyle.Floating) 1 else 0,
    indicator = if (indicator == MochiNavigationRailIndicator.Tile) 1 else 0,
    labelMode = when {
        !behavior.showLabels && !behavior.selectedLabelOnly -> 2
        behavior.selectedLabelOnly -> 1
        else -> 0
    },
    solidSelected = solidSelected,
)

internal data class MochiRailPresetConfig(
    val style: Int,
    val indicator: Int,
    val labelMode: Int,
    val solidSelected: Boolean,
)
