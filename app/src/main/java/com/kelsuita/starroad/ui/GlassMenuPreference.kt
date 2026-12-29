package com.kelsuita.starroad.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference
import top.yukonga.miuix.kmp.preference.OverlayDropdownPreference

/**
 * Blur-aware dropdown row: uses the official [GlassDropdownPreference] when blur is active with a
 * non-null backdrop, and falls back to [OverlayDropdownPreference] otherwise.
 */
@Composable
internal fun AppDropdownPreference(
    title: String,
    items: List<String>,
    selectedIndex: Int,
    onSelectedIndexChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    enabled: Boolean = true,
) {
    val blurActive = LocalBlurActive.current
    val modalBackdrop = LocalModalBackdrop.current
    if (blurActive && modalBackdrop != null) {
        GlassDropdownPreference(
            onSelectedIndexChange = onSelectedIndexChange,
            items = items,
            selectedIndex = selectedIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0)),
            title = title,
            backdrop = modalBackdrop,
            modifier = modifier,
            enabled = enabled,
            summary = summary,
        )
    } else {
        OverlayDropdownPreference(
            title = title,
            items = items,
            selectedIndex = selectedIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0)),
            onSelectedIndexChange = onSelectedIndexChange,
            modifier = modifier,
            summary = summary,
            enabled = enabled,
        )
    }
}
