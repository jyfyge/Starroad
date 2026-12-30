package com.kelsuita.starroad.ui

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kelsuita.starroad.data.effectiveFloatingNavBarStyle
import com.kelsuita.starroad.liquidglass.LiquidGlassNavigationBar
import com.kyant.backdrop.Backdrop as LiquidBackdrop
import top.yukonga.miuix.kmp.basic.FloatingNavigationBar
import top.yukonga.miuix.kmp.basic.FloatingNavigationBarItem
import top.yukonga.miuix.kmp.basic.NavigationBarDefaults
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassNavigationBar
import top.yukonga.miuix.kmp.glass.GlassNavigationBarDefaults
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import ui.feice.mochi.effect.glass.MochiBackdrop

@Composable
internal fun StarroadNavigationBar(
    items: List<Pair<String, ImageVector>>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    style: Int,
    selectedColor: Color,
    backdrop: LayerBackdrop?,
    liquidBackdrop: LiquidBackdrop? = null,
    mochiBackdrop: MochiBackdrop? = null,
    blurActive: Boolean = backdrop != null || liquidBackdrop != null || mochiBackdrop != null,
    mochiIconOnly: Boolean = true,
    mochiSelectedLabelOnly: Boolean = true,
    isDark: Boolean,
    liquidBarBlurRadiusPx: Float,
    modifier: Modifier = Modifier,
    defaultWindowInsetsPadding: Boolean = true,
    onInteractingChange: ((Boolean) -> Unit)? = null,
) {
    val itemColors = NavigationBarDefaults.navigationBarItemColors(selectedContentColor = selectedColor)
    val badges = remember(items.size) { List<(@Composable () -> Unit)?>(items.size) { null } }
    val glassItems = remember(items) {
        items.map { (label, icon) -> GlassNavigationItem(icon, label, label) }
    }
    val effectiveStyle = effectiveFloatingNavBarStyle(style, blurActive)
    when {
        effectiveStyle == 3 -> MochiBottomNavigationBar(
            items = items,
            selectedIndex = selectedIndex,
            onSelect = onSelect,
            selectedColor = selectedColor,
            isDark = isDark,
            blurActive = blurActive,
            mochiBackdrop = mochiBackdrop,
            iconOnly = mochiIconOnly,
            selectedLabelOnly = mochiSelectedLabelOnly,
            defaultWindowInsetsPadding = defaultWindowInsetsPadding,
            onInteractingChange = onInteractingChange,
            modifier = modifier.fillMaxWidth(),
        )

        effectiveStyle == 0 -> Box(
            modifier = modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            FloatingNavigationBar(
                defaultWindowInsetsPadding = defaultWindowInsetsPadding,
                modifier = Modifier.lockBarGestures(onInteractingChange),
            ) {
                items.forEachIndexed { index, item ->
                    FloatingNavigationBarItem(
                        selected = selectedIndex == index,
                        onClick = { onSelect(index) },
                        icon = item.second,
                        label = item.first,
                        colors = itemColors,
                    )
                }
            }
        }

        effectiveStyle == 2 && liquidBackdrop != null -> LiquidGlassNavigationBar(
            items = items,
            badges = badges,
            selectedIndex = selectedIndex,
            onSelect = onSelect,
            selectedColor = selectedColor,
            backdrop = liquidBackdrop,
            isDark = isDark,
            blurRadiusPx = liquidBarBlurRadiusPx,
            defaultWindowInsetsPadding = defaultWindowInsetsPadding,
            onInteractingChange = onInteractingChange,
            modifier = modifier.fillMaxWidth(),
        )

        else -> Box(
            modifier = modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            GlassNavigationBar(
                items = glassItems,
                selectedIndex = selectedIndex,
                onSelect = onSelect,
                backdrop = if (blurActive) backdrop else null,
                selectedColor = selectedColor,
                capsuleMaxWidth = GlassNavigationBarDefaults.maxWidth(glassItems.size),
                defaultWindowInsetsPadding = defaultWindowInsetsPadding,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .lockBarGestures(onInteractingChange),
            )
        }
    }
}

internal fun floatingGlassBarWidth(availableWidth: Dp): Dp =
    (availableWidth - 40.dp).coerceIn(0.dp, 356.dp)

@Composable
internal fun Modifier.lockBarGestures(
    onInteractingChange: ((Boolean) -> Unit)? = null,
): Modifier {
    val onInteractingUpdated by rememberUpdatedState(onInteractingChange)
    return pointerInput(Unit) {
        val touchSlop = viewConfiguration.touchSlop
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            onInteractingUpdated?.invoke(true)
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
                onInteractingUpdated?.invoke(false)
            }
        }
    }
}
