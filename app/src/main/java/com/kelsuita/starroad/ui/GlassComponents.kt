package com.kelsuita.starroad.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.TabRowDefaults
import top.yukonga.miuix.kmp.basic.TabRowWithContour
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.glass.GlassBottomSheetDefaults
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassScrollableTabRow
import top.yukonga.miuix.kmp.glass.GlassSegmentedTabRow
import top.yukonga.miuix.kmp.glass.GlassTabRowDefaults
import top.yukonga.miuix.kmp.layout.BottomSheetDefaults
import top.yukonga.miuix.kmp.overlay.OverlayBottomSheet
import top.yukonga.miuix.kmp.theme.LocalContentColor
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollHorizontal

/**
 * Unified segmented switcher following Miuix 0.9.5-rc06:
 * - Blur ON: always [GlassSegmentedTabRow] sampling a sibling [LayerBackdrop] (avoids self-sampling
 *   or RenderNode cycles inside cards and bottom sheets).
 * - Blur OFF: falls back to classic [TabRowWithContour].
 */
@Composable
internal fun SegmentedTypeRow(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") insideCard: Boolean = false,
    @Suppress("UNUSED_PARAMETER") primaryFallback: Boolean = false,
) {
    val blurActive = LocalBlurActive.current
    if (blurActive) {
        val spareBackdrop = rememberLayerBackdrop()
        GlassSegmentedTabRow(
            tabs = tabs,
            selectedIndex = selectedIndex,
            onSelect = onSelect,
            backdrop = spareBackdrop,
            surfaceAlpha = 0f,
            shadow = null,
            modifier = modifier.fillMaxWidth(),
        )
    } else {
        TabRowWithContour(
            tabs = tabs,
            selectedTabIndex = selectedIndex,
            onTabSelected = onSelect,
            modifier = modifier.fillMaxWidth(),
            colors = TabRowDefaults.tabRowColors(
                backgroundColor = MiuixTheme.colorScheme.surfaceContainerHigh,
                selectedBackgroundColor = MiuixTheme.colorScheme.surfaceContainer,
                selectedContentColor = MiuixTheme.colorScheme.onBackground,
            ),
            maxWidth = Dp.Infinity,
        )
    }
}

/**
 * Scrollable multi-tab dimension selector:
 * - Inside cards/sheets (or when blur is off): uses Miuix ordinary [TabRowWithContour].
 * - Outside cards with blur ON: uses flat in-flow [GlassScrollableTabRow] (`surfaceAlpha = 0f`,
 *   `shadow = null`) wrapped in `LocalOverscrollFactory provides null` + `overScrollHorizontal()`.
 */
@Composable
internal fun ScrollableDimensionTabRow(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    insideCard: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp),
) {
    val blurActive = LocalBlurActive.current
    val inContainer = insideCard || LocalSheetGlass.current
    if (blurActive && !inContainer) {
        val spareBackdrop = rememberLayerBackdrop()
        CompositionLocalProvider(LocalOverscrollFactory provides null) {
            GlassScrollableTabRow(
                tabs = tabs,
                selectedIndex = selectedIndex,
                onSelect = onSelect,
                backdrop = spareBackdrop,
                surfaceAlpha = 0f,
                contentPadding = contentPadding,
                shadow = null,
                colors = GlassTabRowDefaults.primaryColors(),
                modifier = modifier
                    .fillMaxWidth()
                    .overScrollHorizontal(),
            )
        }
    } else {
        TabRowWithContour(
            tabs = tabs,
            selectedTabIndex = selectedIndex,
            onTabSelected = onSelect,
            modifier = modifier
                .fillMaxWidth()
                .padding(contentPadding),
            colors = TabRowDefaults.tabRowColors(
                backgroundColor = MiuixTheme.colorScheme.surfaceContainerHigh,
                selectedBackgroundColor = MiuixTheme.colorScheme.surfaceContainer,
                selectedContentColor = MiuixTheme.colorScheme.onBackground,
            ),
            minWidth = 56.dp,
        )
    }
}

/**
 * Caps a bottom-sheet body height to a fraction of the current window height (subtracting IME
 * when visible) so sheets never overflow landscape screens or get clipped behind the keyboard.
 */
@Composable
internal fun Modifier.sheetMaxHeight(
    fraction: Float = 0.66f,
    minHeight: Dp = 180.dp,
): Modifier {
    val density = LocalDensity.current
    val containerHeightDp = with(density) { LocalWindowInfo.current.containerSize.height.toDp() }
    val statusTopDp = with(density) { WindowInsets.statusBars.getTop(density).toDp() }
    val imeBottomDp = with(density) { WindowInsets.ime.getBottom(density).toDp() }
    val navBottomDp = with(density) { WindowInsets.navigationBars.getBottom(density).toDp() }
    val available = (containerHeightDp - statusTopDp - maxOf(imeBottomDp, navBottomDp) - 16.dp).coerceAtLeast(minHeight)
    val effectiveFraction = if (available < 480.dp) 1f else fraction
    val maxCap = (available * effectiveFraction).coerceAtLeast(minHeight)
    return this.heightIn(max = maxCap)
}

/**
 * When true (inside non-fullscreen system overlay dialogs), [AppBottomSheet] renders
 * [OverlayBottomSheet] with `dimColor = Color.Transparent` so no cropped dark scrim strip
 * appears above the sheet.
 */
internal val LocalOverlaySheetNoDim = staticCompositionLocalOf { false }

/**
 * Always kept composed in the tree (controlled via [show]). Routes to [GlassBottomSheet] with
 * progressive blur when blur is active and falls back cleanly to [OverlayBottomSheet].
 *
 * Also provides [LocalSheetGlass] so sheet content can use [SheetCard] / [SheetTextField] and
 * automatically fall back to plain [top.yukonga.miuix.kmp.basic.Card] / [TextField].
 */
@Composable
internal fun AppBottomSheet(
    show: Boolean,
    title: String,
    onDismissRequest: () -> Unit,
    onDismissFinished: () -> Unit = {},
    startAction: (@Composable () -> Unit)? = null,
    endAction: (@Composable () -> Unit)? = null,
    progressiveBlur: Boolean = false,
    scrollOffset: (() -> Float)? = null,
    content: @Composable (PaddingValues) -> Unit,
) {
    val blurActive = LocalBlurActive.current
    val modalBackdrop = LocalModalBackdrop.current
    val desiredGlass = blurActive && modalBackdrop != null
    var dismissing by remember { mutableStateOf(false) }
    val sessionHolder = remember { object { var lockedGlass: Boolean? = null } }
    if (!show && !dismissing) {
        sessionHolder.lockedGlass = null
    }
    val useGlass = (sessionHolder.lockedGlass ?: desiredGlass) && modalBackdrop != null
    if (show && sessionHolder.lockedGlass == null) {
        sessionHolder.lockedGlass = useGlass
    }
    LaunchedEffect(show) {
        if (show) dismissing = true
    }
    LaunchedEffect(useGlass) {
        if (!show) {
            dismissing = false
            sessionHolder.lockedGlass = null
        }
    }
    val handleDismissFinished = {
        dismissing = false
        sessionHolder.lockedGlass = null
        onDismissFinished()
    }
    val sheetBodyModifier = Modifier
        .fillMaxWidth()
        .windowInsetsPadding(
            WindowInsets.systemBars
                .union(WindowInsets.displayCutout)
                .only(WindowInsetsSides.Bottom)
                .exclude(WindowInsets.ime),
        )
    if (useGlass) {
        val imeInsets = WindowInsets.ime
        val backingColor = GlassBottomSheetDefaults.containerColor()
        val glassBottomSeamGuard = Modifier.drawBehind {
            // Miuix 0.9.5-rc08 backdropTextureSize() still rounds (fullHeight / 16f) to nearest int for
            // 60.dp dialogGlass, so the blurred layer can stop up to 8px short of the bottom edge
            // during upward handle drag. Paint a matching backing below the top squircle curve
            // (hidden anywhere the opaque glass draws, sealing any bottom-edge shortfall).
            val sheetBottom = (size.height - imeInsets.getBottom(this).toFloat()).coerceAtLeast(0f)
            val safeTop = (BottomSheetDefaults.cornerRadius * 2f).toPx().coerceAtMost(sheetBottom)
            val fillHeight = sheetBottom - safeTop
            if (fillHeight > 0f && size.width > 0f) {
                drawRect(
                    color = backingColor,
                    topLeft = Offset(0f, safeTop),
                    size = Size(size.width, fillHeight),
                )
            }
        }
        CompositionLocalProvider(LocalSheetGlass provides true) {
            GlassBottomSheet(
                show = show,
                backdrop = modalBackdrop,
                modifier = glassBottomSeamGuard,
                title = title,
                progressiveBlur = progressiveBlur,
                scrollOffset = scrollOffset,
                onDismissRequest = onDismissRequest,
                onDismissFinished = handleDismissFinished,
                startAction = startAction,
                endAction = endAction,
                content = { inner ->
                    Box(sheetBodyModifier) {
                        content(inner)
                    }
                },
            )
        }
    } else {
        val noDim = LocalOverlaySheetNoDim.current
        CompositionLocalProvider(LocalSheetGlass provides false) {
            if (noDim) {
                OverlayBottomSheet(
                    show = show,
                    title = title,
                    dimColor = Color.Transparent,
                    onDismissRequest = onDismissRequest,
                    onDismissFinished = handleDismissFinished,
                    startAction = startAction,
                    endAction = endAction,
                ) {
                    Box(sheetBodyModifier) {
                        content(PaddingValues(0.dp))
                    }
                }
            } else {
                OverlayBottomSheet(
                    show = show,
                    title = title,
                    onDismissRequest = onDismissRequest,
                    onDismissFinished = handleDismissFinished,
                    startAction = startAction,
                    endAction = endAction,
                ) {
                    Box(sheetBodyModifier) {
                        content(PaddingValues(0.dp))
                    }
                }
            }
        }
    }
}

/** Sheet header action: [GlassIconButton] inside a glass sheet, standard [TextButton] otherwise. */
@Composable
internal fun SheetTextAction(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    if (LocalSheetGlass.current) {
        GlassIconButton(onClick = onClick) {
            Icon(
                imageVector = icon,
                contentDescription = text,
                modifier = Modifier.size(28.dp),
                tint = MiuixTheme.colorScheme.onSurface,
            )
        }
    } else {
        TextButton(text = text, onClick = onClick)
    }
}

/** Icon-only sheet header action matching [TopBarIconButton]'s glass/fallback split. */
@Composable
internal fun SheetIconAction(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = MiuixTheme.colorScheme.onSurface,
) {
    if (LocalSheetGlass.current) {
        GlassIconButton(onClick = onClick, modifier = modifier) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(28.dp),
                tint = tint,
            )
        }
    } else {
        IconButton(onClick = onClick, modifier = modifier) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
            )
        }
    }
}

/**
 * Miuix-style option button (replaces the former COUI-like capsule chip).
 * Uses Miuix's [Button] shape/colors/press feedback: 16.dp squircle radius, secondary or primary
 * role depending on [selected].
 */
@Composable
internal fun ActionCapsule(
    label: String,
    selected: Boolean = false,
    icon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        cornerRadius = 16.dp,
        minWidth = 0.dp,
        minHeight = 36.dp,
        insideMargin = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        colors = if (selected) ButtonDefaults.buttonColorsPrimary() else ButtonDefaults.buttonColors(),
    ) {
        val fg = LocalContentColor.current
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = fg,
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = label,
            style = MiuixTheme.textStyles.body2.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = fg,
            maxLines = 1,
        )
        if (trailingIcon != null) {
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = trailingIcon,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = fg,
            )
        }
    }
}

/** Miuix chevron used by expandable cards, rotating 90 degrees when expanded. */
@Composable
internal fun MiuixExpandArrow(
    expanded: Boolean,
    modifier: Modifier = Modifier,
    color: Color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
) {
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 90f else 0f,
        label = "miuixExpandArrow",
    )
    Icon(
        imageVector = iconChevronForward,
        contentDescription = null,
        modifier = modifier
            .size(18.dp)
            .graphicsLayer {
                scaleX = if (isRtl) -1f else 1f
                rotationZ = rotation
            },
        tint = color,
    )
}

/** Collapsible content for Miuix [top.yukonga.miuix.kmp.basic.Card] groups. */
@Composable
internal fun MiuixExpandableContent(
    expanded: Boolean,
    showDividers: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    AnimatedVisibility(
        visible = expanded,
        enter = expandVertically(expandFrom = Alignment.Top) + fadeIn(),
        exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut(),
    ) {
        Column(Modifier.fillMaxWidth()) {
            val columnScope = this
            DividedVerticalLayout(
                showDividers = showDividers,
                modifier = Modifier.fillMaxWidth(),
            ) {
                columnScope.content()
            }
        }
    }
}
