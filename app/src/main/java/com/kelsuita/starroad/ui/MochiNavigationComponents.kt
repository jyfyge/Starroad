package com.kelsuita.starroad.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kelsuita.starroad.data.LIQUID_BAR_BLUR_DEFAULT_PX
import com.kyant.backdrop.Backdrop as LiquidBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.capsule.ContinuousRoundedRectangle
import com.kyant.shapes.Capsule
import kotlin.math.roundToInt
import kotlinx.collections.immutable.toImmutableList
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.theme.MiuixTheme
import ui.feice.mochi.basic.MochiButtonColors
import ui.feice.mochi.basic.MochiButtonStyle
import ui.feice.mochi.basic.MochiHostControls
import ui.feice.mochi.basic.MochiSliderColors
import ui.feice.mochi.basic.MochiSwitchColors
import ui.feice.mochi.basic.MochiTabBar
import ui.feice.mochi.basic.MochiTabBarDefaults
import ui.feice.mochi.basic.MochiTabItem
import ui.feice.mochi.effect.glass.LocalMochiBackdrop
import ui.feice.mochi.navigation.MochiNavigationRail
import ui.feice.mochi.navigation.MochiNavigationRailDefaults
import ui.feice.mochi.navigation.MochiNavigationRailIndicator
import ui.feice.mochi.navigation.MochiNavigationRailPreset
import ui.feice.mochi.navigation.MochiNavigationRailStyle
import ui.feice.mochi.theme.MochiColorScheme
import ui.feice.mochi.theme.MochiGlass
import ui.feice.mochi.theme.MochiGlassStyle
import ui.feice.mochi.theme.MochiHostTheme
import ui.feice.mochi.theme.MochiMaterials
import ui.feice.mochi.theme.MochiShadows
import ui.feice.mochi.theme.MochiTextStyles
import ui.feice.mochi.theme.MochiTheme
import ui.feice.mochi.theme.defaultShapes
import ui.feice.mochi.theme.defaultTextStyles
import ui.feice.mochi.theme.mochiGlassMaterials

/**
 * Minimal [MochiHostControls] marker passed to [MochiHostTheme] so it keeps the host's
 * `LocalIndication` instead of calling `mochiPressIndication()` BEFORE `LocalMochiColorScheme`
 * is provided (which would trigger `DefaultLightColorScheme` -> `material-color-utilities 4.x`
 * `DynamicScheme` constructor mismatch against Miuix's `material-color-utilities 6.1.0`).
 * Neither [MochiTabBar] nor [MochiNavigationRail] invokes these control delegates.
 */
private object MochiNavHostControls : MochiHostControls {
    @Composable
    override fun Button(
        onClick: () -> Unit,
        modifier: Modifier,
        enabled: Boolean,
        style: MochiButtonStyle,
        colors: MochiButtonColors?,
        cornerRadius: Dp?,
        contentPadding: PaddingValues?,
        content: @Composable RowScope.() -> Unit,
    ) = Unit

    @Composable
    override fun IconButton(
        onClick: () -> Unit,
        modifier: Modifier,
        enabled: Boolean,
        style: MochiButtonStyle,
        colors: MochiButtonColors?,
        cornerRadius: Dp?,
        content: @Composable () -> Unit,
    ) = Unit

    @Composable
    override fun Switch(
        checked: Boolean,
        onCheckedChange: ((Boolean) -> Unit)?,
        modifier: Modifier,
        enabled: Boolean,
        colors: MochiSwitchColors?,
    ) = Unit

    @Composable
    override fun Slider(
        value: Float,
        onValueChange: (Float) -> Unit,
        modifier: Modifier,
        enabled: Boolean,
        valueRange: ClosedFloatingPointRange<Float>,
        steps: Int,
        onValueChangeFinished: (() -> Unit)?,
        colors: MochiSliderColors?,
    ) = Unit
}

private fun MochiTextStyles.withHostFontFamily(fontFamily: FontFamily?): MochiTextStyles {
    if (fontFamily == null) return this
    return copy(
        displayLarge = displayLarge.copy(fontFamily = fontFamily),
        displayMedium = displayMedium.copy(fontFamily = fontFamily),
        displaySmall = displaySmall.copy(fontFamily = fontFamily),
        headlineLarge = headlineLarge.copy(fontFamily = fontFamily),
        headlineMedium = headlineMedium.copy(fontFamily = fontFamily),
        headlineSmall = headlineSmall.copy(fontFamily = fontFamily),
        titleLarge = titleLarge.copy(fontFamily = fontFamily),
        titleMedium = titleMedium.copy(fontFamily = fontFamily),
        titleSmall = titleSmall.copy(fontFamily = fontFamily),
        bodyLarge = bodyLarge.copy(fontFamily = fontFamily),
        bodyMedium = bodyMedium.copy(fontFamily = fontFamily),
        bodySmall = bodySmall.copy(fontFamily = fontFamily),
        labelLarge = labelLarge.copy(fontFamily = fontFamily),
        labelMedium = labelMedium.copy(fontFamily = fontFamily),
        labelSmall = labelSmall.copy(fontFamily = fontFamily),
        largeTitle = largeTitle.copy(fontFamily = fontFamily),
        navTitle = navTitle.copy(fontFamily = fontFamily),
        body = body.copy(fontFamily = fontFamily),
        subhead = subhead.copy(fontFamily = fontFamily),
        footnote = footnote.copy(fontFamily = fontFamily),
    )
}

/**
 * Builds [MochiTabItem]s via direct Compose [Icon] lambdas instead of the `ImageVector` constructor,
 * avoiding `MochiNavigationRail`'s 96-point `MochiMorphIcon` polyline resampling on multi-path Miuix
 * symbols (selected and unselected icons are identical).
 */
private fun List<Pair<String, ImageVector>>.toMochiTabItems(iconSize: Dp = 22.dp) = map { (label, icon) ->
    MochiTabItem(label = label) { tint ->
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(iconSize),
        )
    }
}.toImmutableList()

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
    val hostFontFamily = MiuixTheme.textStyles.body1.fontFamily
    val colors = remember(miuix, selectedColor, isDark) {
        MochiColorScheme(
            isDark = isDark,
            primary = selectedColor,
            onPrimary = miuix.onPrimary,
            primaryContainer = miuix.tertiaryContainer,
            onPrimaryContainer = miuix.onTertiaryContainer,
            inversePrimary = selectedColor,
            secondary = miuix.secondary,
            onSecondary = miuix.onSecondary,
            // MochiDefaults.selectedIndicator() reads secondaryContainer and selectedContent(glass=false)
            // reads onSecondaryContainer; map Miuix's accent-tinted tertiaryContainer pair here.
            secondaryContainer = miuix.tertiaryContainer,
            onSecondaryContainer = miuix.onTertiaryContainer,
            tertiary = miuix.primary,
            onTertiary = miuix.onPrimary,
            tertiaryContainer = miuix.tertiaryContainer,
            onTertiaryContainer = miuix.onTertiaryContainer,
            background = miuix.surface,
            onBackground = miuix.onBackground,
            surface = miuix.surface,
            onSurface = miuix.onSurface,
            surfaceVariant = miuix.surfaceVariant,
            onSurfaceVariant = miuix.onSurfaceVariantSummary,
            surfaceTint = selectedColor,
            inverseSurface = if (isDark) Color(0xFFE6E6EA) else Color(0xFF1C1C1E),
            inverseOnSurface = if (isDark) Color(0xFF1C1C1E) else Color(0xFFF5F5F7),
            error = miuix.error,
            onError = miuix.onError,
            errorContainer = miuix.errorContainer,
            onErrorContainer = miuix.onErrorContainer,
            outline = miuix.outline,
            outlineVariant = miuix.dividerLine,
            scrim = Color.Black,
            shadow = Color.Black,
            // Align MochiDefaults.floatingContainer() / groupedBackground() / groupedContainer()
            // with Miuix surface hierarchy across Light, Dark, Pure Black, and Monet themes.
            surfaceBright = miuix.surfaceContainer,
            surfaceDim = miuix.surface,
            surfaceContainerLowest = if (isDark) miuix.surface else miuix.surfaceContainer,
            surfaceContainerLow = miuix.surfaceContainer,
            surfaceContainer = if (isDark) miuix.surfaceContainer else miuix.surface,
            surfaceContainerHigh = miuix.surfaceContainerHigh,
            surfaceContainerHighest = miuix.surfaceContainerHighest,
        )
    }
    val materials = remember(glassEnabled) {
        if (glassEnabled) mochiGlassMaterials(scrollEdge = null) else MochiMaterials(scrollEdge = null)
    }
    val shadows = remember { MochiShadows() }
    val textStyles = remember(hostFontFamily) { defaultTextStyles().withHostFontFamily(hostFontFamily) }
    val shapes = remember { defaultShapes() }
    MochiHostTheme(
        colors = colors,
        textStyles = textStyles,
        shapes = shapes,
        materials = materials,
        shadows = shadows,
        controls = MochiNavHostControls,
        content = content,
    )
}

@Composable
private fun Modifier.lockMochiCapsuleGestures(
    capsuleRect: () -> Rect,
    onInteractingChange: ((Boolean) -> Unit)?,
): Modifier {
    if (onInteractingChange == null) return this
    val rectUpdated by rememberUpdatedState(capsuleRect)
    val onInteractingUpdated by rememberUpdatedState(onInteractingChange)
    return pointerInput(Unit) {
        val hitSlopPx = 4.dp.toPx()
        val touchSlop = viewConfiguration.touchSlop
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val rect = rectUpdated()
            if (rect.isEmpty || !rect.inflate(hitSlopPx).contains(down.position)) {
                return@awaitEachGesture
            }
            onInteractingUpdated(true)
            var dragged = false
            try {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Main)
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (!change.pressed) break
                    if (!dragged && (change.position - down.position).getDistance() > touchSlop) {
                        dragged = true
                    }
                    if (dragged && change.position != change.previousPosition) {
                        change.consume()
                    }
                }
            } finally {
                onInteractingUpdated(false)
            }
        }
    }
}

/** Matches MochiNavigationRail's concentric outer corner formula for floating rail pills. */
private fun mochiConcentricOuterCornerPx(
    innerCornerRadiusPx: Float,
    containerWidthPx: Float,
    indicatorWidthPx: Float,
    topPadPx: Float,
    indicatorTopOffsetPx: Float,
): Float {
    val sidePad = ((containerWidthPx - indicatorWidthPx) * 0.5f).coerceAtLeast(0f)
    val topPad = (topPadPx + indicatorTopOffsetPx).coerceAtLeast(0f)
    val halfWidth = (containerWidthPx * 0.5f).coerceAtLeast(0f)
    return (innerCornerRadiusPx + minOf(sidePad, topPad)).coerceAtMost(halfWidth)
}

/** Halved surface overlay alpha for Mochi Backdrop 2.0.0 glass (Liquid Glass bar keeps 0.4f). */
private const val MOCHI_GLASS_SURFACE_ALPHA = 0.2f

@Composable
internal fun MochiBottomNavigationBar(
    items: List<Pair<String, ImageVector>>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    selectedColor: Color,
    isDark: Boolean,
    blurActive: Boolean,
    liquidBackdrop: LiquidBackdrop?,
    blurRadiusPx: Float = LIQUID_BAR_BLUR_DEFAULT_PX.toFloat(),
    iconOnly: Boolean = true,
    selectedLabelOnly: Boolean = true,
    defaultWindowInsetsPadding: Boolean = true,
    onInteractingChange: ((Boolean) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val useGlass = blurActive && liquidBackdrop != null
    val tabItems = remember(items) { items.toMochiTabItems() }
    val behavior = remember(iconOnly, selectedLabelOnly) {
        if (iconOnly) {
            MochiTabBarDefaults.iconOnlyBehavior(selectedLabelOnly = selectedLabelOnly)
        } else {
            MochiTabBarDefaults.behavior(selectedLabelOnly = selectedLabelOnly)
        }
    }
    // Use MochiGlassTabBar with transparent fallback and null MochiBackdrop so Mochi skips its
    // hardcoded milky GlassBody while keeping its authentic glass capsule + refractive tabLens
    // indicator cleanly layered over our Backdrop 2.0.0 capsule.
    val glassMaterial = remember {
        MochiGlass(style = MochiGlassStyle.Regular, adaptive = false, fallback = Color.Transparent)
    }
    var capsuleRect by remember { mutableStateOf(Rect.Zero) }
    var hasCapsuleRect by remember { mutableStateOf(false) }
    val miuix = MiuixTheme.colorScheme
    val glassSurfaceColor = miuix.surfaceContainer.copy(alpha = MOCHI_GLASS_SURFACE_ALPHA)
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        MochiNavThemeBridge(
            selectedColor = selectedColor,
            isDark = isDark,
            glassEnabled = false,
        ) {
            val colors = if (useGlass) {
                MochiTabBarDefaults.colors(
                    container = Color.Transparent,
                    indicator = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.09f),
                    selectedContent = selectedColor,
                    content = miuix.onSurface,
                    shadow = Color.Transparent,
                )
            } else {
                MochiTabBarDefaults.colors(
                    container = if (isDark) miuix.surfaceContainerHigh else miuix.surfaceContainer,
                    indicator = miuix.tertiaryContainer,
                    selectedContent = miuix.onTertiaryContainer,
                    content = miuix.onSurfaceVariantSummary,
                )
            }
            Box(
                modifier = Modifier
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        bottom = if (defaultWindowInsetsPadding) 12.dp else 0.dp,
                    )
                    .lockMochiCapsuleGestures(
                        capsuleRect = { capsuleRect },
                        onInteractingChange = onInteractingChange,
                    ),
            ) {
                if (useGlass && hasCapsuleRect) {
                    Box(
                        modifier = Modifier
                            .layout { measurable, constraints ->
                                val rect = capsuleRect
                                val w = rect.width.roundToInt().coerceAtLeast(0)
                                val h = rect.height.roundToInt().coerceAtLeast(0)
                                val placeable = measurable.measure(Constraints.fixed(w, h))
                                val layoutW = if (constraints.hasBoundedWidth) constraints.maxWidth else w
                                layout(layoutW, h) {
                                    if (w > 0 && h > 0) {
                                        val x = if (layoutDirection == LayoutDirection.Rtl && constraints.hasBoundedWidth) {
                                            (constraints.maxWidth - rect.right).roundToInt()
                                        } else {
                                            rect.left.roundToInt()
                                        }
                                        placeable.place(x, rect.top.roundToInt())
                                    }
                                }
                            }
                            .drawBackdrop(
                                backdrop = liquidBackdrop,
                                shape = { Capsule() },
                                effects = {
                                    vibrancy()
                                    if (blurRadiusPx > 0f) blur(blurRadiusPx)
                                    lens(24f.dp.toPx(), 24f.dp.toPx())
                                },
                                onDrawSurface = { drawRect(glassSurfaceColor) },
                            ),
                    )
                }
                MochiTabBar(
                    selectedIndex = selectedIndex.coerceIn(0, (tabItems.size - 1).coerceAtLeast(0)),
                    onSelect = onSelect,
                    items = tabItems,
                    textOnly = false,
                    colors = colors,
                    behavior = behavior,
                    windowInsets = if (defaultWindowInsetsPadding) MochiTabBarDefaults.windowInsets else WindowInsets(0),
                    material = if (useGlass) glassMaterial else null,
                    backdrop = null,
                    onCapsuleRectChange = { rect ->
                        capsuleRect = rect
                        if (!hasCapsuleRect && !rect.isEmpty) hasCapsuleRect = true
                    },
                )
            }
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
    liquidBackdrop: LiquidBackdrop? = null,
    blurRadiusPx: Float = LIQUID_BAR_BLUR_DEFAULT_PX.toFloat(),
    applyWindowInsets: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val tabItems = remember(items) { items.toMochiTabItems() }
    val style = if (railStyle == 1) MochiNavigationRailStyle.Floating else MochiNavigationRailStyle.Docked
    val indicator = if (railIndicator == 1) MochiNavigationRailIndicator.Tile else MochiNavigationRailIndicator.Pill
    val useFloatingGlass = blurActive && style == MochiNavigationRailStyle.Floating && liquidBackdrop != null
    val behavior = remember(railLabelMode, useFloatingGlass) {
        val base = when (railLabelMode) {
            0 -> MochiNavigationRailDefaults.behavior(showLabels = true, selectedLabelOnly = false)
            2 -> MochiTabBarDefaults.iconOnlyBehavior()
            else -> MochiNavigationRailDefaults.behavior(showLabels = true, selectedLabelOnly = true)
        }
        if (useFloatingGlass) base.copy(fuseRadius = 0.dp) else base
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
    val glassSurfaceColor = MiuixTheme.colorScheme.surfaceContainer.copy(alpha = MOCHI_GLASS_SURFACE_ALPHA)
    val density = LocalDensity.current
    MochiNavThemeBridge(
        selectedColor = selectedColor,
        isDark = isDark,
        glassEnabled = false,
    ) {
        CompositionLocalProvider(
            LocalMochiBackdrop provides null,
        ) {
            val railColors = MochiNavigationRailDefaults.colors(
                solidSelected = solidSelected,
                style = style,
                container = if (useFloatingGlass) Color.Transparent else containerColor,
                selectedContent = if (solidSelected && !useFloatingGlass) {
                    MiuixTheme.colorScheme.onTertiaryContainer
                } else {
                    selectedColor
                },
                content = if (useFloatingGlass) {
                    MiuixTheme.colorScheme.onSurface
                } else {
                    MiuixTheme.colorScheme.onSurfaceVariantSummary
                },
                indicator = when {
                    !solidSelected -> Color.Transparent
                    useFloatingGlass -> if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.09f)
                    else -> MiuixTheme.colorScheme.tertiaryContainer
                },
                shadow = if (useFloatingGlass) Color.Transparent else MochiTheme.colorScheme.shadow,
            )
            val railContainerModifier = if (style == MochiNavigationRailStyle.Docked) {
                modifier
                    .background(containerColor)
                    .then(insetsModifier)
            } else {
                modifier.then(insetsModifier)
            }
            BoxWithConstraints(modifier = railContainerModifier) {
                if (useFloatingGlass && tabItems.isNotEmpty()) {
                    val isTile = indicator == MochiNavigationRailIndicator.Tile
                    val hasAnyLabel = behavior.showLabels || behavior.selectedLabelOnly
                    val labelLineHeightDp = with(density) {
                        val lh = MochiTheme.textStyles.labelMedium.lineHeight
                        (if (lh.isSp) lh else 16.sp).toDp()
                    }
                    val rowHeightDp = when {
                        isTile && hasAnyLabel -> maxOf(64.dp, 48.dp + labelLineHeightDp)
                        isTile -> 60.dp
                        hasAnyLabel -> maxOf(60.dp, 42.dp + labelLineHeightDp)
                        else -> MochiNavigationRailDefaults.MinItemHeight
                    }
                    val outerPad = MochiNavigationRailDefaults.Padding
                    val pillWidth = (MochiNavigationRailDefaults.Width - outerPad * 2).coerceAtLeast(0.dp)
                    val indWidth = if (isTile) MochiNavigationRailDefaults.TileWidth else MochiNavigationRailDefaults.IndicatorWidth
                    val indHeight = when {
                        isTile -> (rowHeightDp - 4.dp).coerceAtLeast(MochiNavigationRailDefaults.TileIconOnlyHeight)
                        hasAnyLabel -> MochiNavigationRailDefaults.IndicatorHeight
                        else -> 36.dp
                    }
                    val indTopOffset = when {
                        isTile -> ((rowHeightDp - indHeight) / 2f).coerceAtLeast(0.dp)
                        hasAnyLabel -> 4.dp
                        else -> ((rowHeightDp - indHeight) / 2f).coerceAtLeast(0.dp)
                    }
                    val indCorner = if (isTile) MochiNavigationRailDefaults.TileCornerRadius else indHeight / 2f
                    val horizGap = ((pillWidth - indWidth) / 2f).coerceAtLeast(0.dp)
                    val floatingPad = (horizGap - indTopOffset).coerceAtLeast(0.dp)
                    val labelTighten = if (hasAnyLabel && behavior.selectedLabelOnly) 8.dp else 0.dp
                    val totalHeightDp = floatingPad * 2 +
                        rowHeightDp * tabItems.size -
                        labelTighten * (tabItems.size - 1).coerceAtLeast(0) +
                        17.dp * dividersAfter.size
                    val pillHeightDp = minOf(maxHeight, totalHeightDp).coerceAtLeast(0.dp)
                    val cornerRadiusDp = with(density) {
                        mochiConcentricOuterCornerPx(
                            indCorner.toPx(),
                            pillWidth.toPx(),
                            indWidth.toPx(),
                            floatingPad.toPx(),
                            indTopOffset.toPx(),
                        ).toDp()
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(pillWidth, pillHeightDp)
                            .drawBackdrop(
                                backdrop = liquidBackdrop,
                                shape = { ContinuousRoundedRectangle(cornerRadiusDp) },
                                effects = {
                                    vibrancy()
                                    if (blurRadiusPx > 0f) blur(blurRadiusPx)
                                    lens(24f.dp.toPx(), 24f.dp.toPx())
                                },
                                onDrawSurface = { drawRect(glassSurfaceColor) },
                            ),
                    )
                }
                MochiNavigationRail(
                    items = tabItems,
                    selectedIndex = selectedIndex.coerceIn(0, (tabItems.size - 1).coerceAtLeast(0)),
                    onSelect = onSelect,
                    modifier = Modifier.fillMaxHeight(),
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
