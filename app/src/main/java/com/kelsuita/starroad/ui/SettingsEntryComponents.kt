package com.kelsuita.starroad.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kelsuita.starroad.data.tr
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** Fixed vibrant tile accents used on Settings root entries when the default stock palette is active. */
internal object SettingsAccents {
    val Blue = Color(0xFF3482FF)
    val Green = Color(0xFF1DCD3A)
    val Purple = Color(0xFF7767F9)
    val Red = Color(0xFFFA382E)
    val Orange = Color(0xFFFF8A00)
    val Teal = Color(0xFF00A8B5)
    val Gray = Color(0xFF8C9DB0)
}

/**
 * Resolves icon-tile colors for Settings entries (aligned with Starswish):
 * any Monet / non-default key color unifies all tiles onto theme `primary` / `onPrimary`,
 * while the stock palette keeps per-module vibrant colors.
 */
@Stable
internal class SettingsAccentResolver(
    private val unifiedAccent: Boolean,
    private val primary: Color,
    private val onPrimary: Color,
) {
    fun background(accent: Color): Color = if (unifiedAccent) primary else accent

    fun foreground(): Color = if (unifiedAccent) onPrimary else Color.White
}

@Composable
internal fun rememberSettingsAccentResolver(): SettingsAccentResolver {
    val unified = !LocalStockPalette.current
    val scheme = MiuixTheme.colorScheme
    return remember(unified, scheme.primary, scheme.onPrimary) {
        SettingsAccentResolver(
            unifiedAccent = unified,
            primary = scheme.primary,
            onPrimary = scheme.onPrimary,
        )
    }
}

@Composable
internal fun SettingsEntryIcon(
    accent: Color,
    icon: ImageVector,
) {
    val resolver = rememberSettingsAccentResolver()
    Box(
        modifier = Modifier
            .size(28.dp)
            .squircleSurface(color = resolver.background(accent), cornerRadius = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(22.dp),
            tint = resolver.foreground(),
        )
    }
}

/**
 * Compact Starswish-style Settings directory row backed by Miuix [ArrowPreference].
 * Root directory & search group headers pass [icon]; secondary pages omit [icon] for clean text rows.
 */
@Composable
internal fun SettingsEntryRow(
    title: String,
    modifier: Modifier = Modifier,
    icon: (@Composable () -> Unit)? = null,
    summary: String? = null,
    endText: String? = null,
    selected: Boolean = false,
    onClick: () -> Unit,
) {
    ArrowPreference(
        title = title,
        modifier = modifier,
        summary = summary,
        startAction = icon?.let { iconContent ->
            {
                Box(Modifier.padding(end = 4.dp)) {
                    iconContent()
                }
            }
        },
        endActions = {
            if (endText != null) {
                Text(
                    text = endText,
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        holdDownState = selected,
        onClick = onClick,
    )
}

/**
 * Shared scaffold skeleton for standard scrollable settings subpages:
 * TopAppBar with Back action, optional blur backdrop recording, CenteredContentBox, and
 * Miuix overscroll-coordinated [SettingsScrollColumn].
 */
@Composable
internal fun SettingsScaffold(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    actions: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    val pageBackground = MiuixTheme.colorScheme.surface
    val blurActive = LocalBlurActive.current
    val pageBackdrop = rememberLayerBackdrop(backgroundColor = pageBackground)
    val scrollController = rememberSettingsScrollController()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = pageBackground,
        topBar = {
            StarroadTopAppBar(
                title = title,
                glass = blurActive,
                pageBackground = pageBackground,
                backdrop = pageBackdrop,
                isContentScrolled = scrollController.isScrolled,
                scrollBehavior = scrollController.scrollBehavior,
                navigationIcon = {
                    TopBarIconButton(onClick = onBack, icon = iconBack, contentDescription = tr("common.back"))
                },
                actions = { actions() },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (blurActive) Modifier.layerBackdrop(pageBackdrop) else Modifier),
        ) {
            CenteredContentBox {
                SettingsScrollColumn(
                    scrollState = scrollController.scrollState,
                    scrollBehavior = scrollController.scrollBehavior,
                    contentPadding = PaddingValues(
                        start = 12.dp,
                        end = 12.dp,
                        top = innerPadding.calculateTopPadding() + 8.dp,
                        bottom = pageBottomPadding(innerPadding, 28.dp),
                    ),
                    content = content,
                )
            }
        }
    }
}
