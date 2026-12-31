package com.kelsuita.starroad.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kelsuita.starroad.data.Appearance
import com.kelsuita.starroad.data.KEY_COLOR_VALUES
import com.kelsuita.starroad.data.tr
import com.kelsuita.starroad.data.withMonet
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.squircle.addSquircleRect
import top.yukonga.miuix.kmp.squircle.isSquircleEnabled
import top.yukonga.miuix.kmp.squircle.squircleBorder
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.Colors
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeColorSpec
import top.yukonga.miuix.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.theme.ThemePaletteStyle
import top.yukonga.miuix.kmp.utils.PressFeedbackType

/**
 * Light/Dark preview cards paired with Follow System switch, aligned with Miuix 0.9.5-rc07.
 * Starroad convention: `themeMode` 0 = System, 1 = Dark, 2 = Light.
 */
@Composable
internal fun ThemeModePicker(
    appearance: Appearance,
    dark: Boolean,
    monetAvailable: Boolean,
    wide: Boolean,
    bookThemeIndex: Int = 0,
    onSelectMode: (Int) -> Unit,
) {
    val followSystem = appearance.themeMode == 0
    val lightPreviewColors = if (appearance.monetEnabled) {
        rememberMonetPreviewColors(appearance, monetAvailable, dark = false, bookThemeIndex = bookThemeIndex)
    } else {
        null
    }
    val darkPreviewColors = if (appearance.monetEnabled) {
        rememberMonetPreviewColors(appearance, monetAvailable, dark = true, bookThemeIndex = bookThemeIndex)
    } else {
        null
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            ThemeModePreview(
                title = tr("theme.light"),
                dark = false,
                wide = wide,
                monetColors = lightPreviewColors,
                isSelected = !dark,
                onClick = { onSelectMode(2) },
                modifier = Modifier.weight(1f),
            )
            ThemeModePreview(
                title = tr("theme.dark"),
                dark = true,
                wide = wide,
                monetColors = darkPreviewColors,
                isSelected = dark,
                onClick = { onSelectMode(1) },
                modifier = Modifier.weight(1f),
            )
        }
        Card(Modifier.fillMaxWidth(), cornerRadius = AppCardRadius, insideMargin = PaddingValues(0.dp)) {
            SwitchPreference(
                title = tr("settings.follow_system"),
                modifier = Modifier.preferenceFlashTarget("settings.follow_system"),
                checked = followSystem,
                onCheckedChange = { follow -> onSelectMode(if (follow) 0 else if (dark) 1 else 2) },
            )
        }
    }
}

@Composable
private fun ThemeModePreview(
    title: String,
    dark: Boolean,
    wide: Boolean,
    monetColors: Colors?,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val colors = MiuixTheme.colorScheme
    Card(
        modifier = modifier.semantics(mergeDescendants = true) {
            role = Role.RadioButton
            selected = isSelected
        },
        cornerRadius = 26.dp,
        insideMargin = PaddingValues(vertical = 6.dp),
        colors = CardDefaults.defaultColors(color = Color.Transparent),
        pressFeedbackType = PressFeedbackType.Sink,
        showIndication = true,
        onClick = onClick,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .squircleBorder(
                    width = 3.dp,
                    color = if (isSelected) colors.primary else Color.Transparent,
                    cornerRadius = 26.dp,
                )
                .padding(6.dp),
        ) {
            ThemeModeIllustration(dark = dark, wide = wide, monetColors = monetColors)
        }
        Text(
            text = title,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            color = if (isSelected) colors.primary else colors.onSurfaceSecondary,
            style = MiuixTheme.textStyles.body2,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun ThemeModeIllustration(
    dark: Boolean,
    wide: Boolean,
    monetColors: Colors?,
    modifier: Modifier = Modifier,
) {
    val squircleEnabled = isSquircleEnabled()
    Spacer(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(if (wide) 2f else 1f)
            .squircleClip(20.dp)
            .drawWithCache {
                val bgBrush = if (monetColors == null) Brush.verticalGradient(ThemeIllustrationGradientColors) else null
                val bgColor = monetColors?.background ?: Color.Unspecified
                val defaultPanelColor = if (dark) ThemeIllustrationDarkPanelColor else ThemeIllustrationLightPanelColor
                val defaultLineColor = if (dark) ThemeIllustrationDarkLineColor else ThemeIllustrationLightLineColor
                val panelColor = monetColors?.surfaceContainer ?: defaultPanelColor
                val lineColor = monetColors?.onSurfaceContainer ?: defaultLineColor
                val illustrationWidth = size.width * if (wide) 0.7f else 1f
                val start = (size.width - illustrationWidth) / 2f
                val unitX = illustrationWidth / 680f
                val unitY = size.height / 680f
                val cornerUnit = minOf(unitX, unitY)
                val panelPath = Path()
                val linePath = Path()
                // With Monet enabled, the first row uses the accent container (Miuix 0.9.5-rc07).
                val accentPanelPath = if (monetColors != null) Path() else panelPath
                val accentLinePath = if (monetColors != null) Path() else linePath
                val shapePath = Path()
                shapePath.addSquircleRect(
                    584f * unitX,
                    176f * unitY,
                    44f * cornerUnit,
                    squircleEnabled = squircleEnabled,
                )
                for ((index, top) in ThemeIllustrationRowTops.withIndex()) {
                    val rowPath = if (index == 0) accentPanelPath else panelPath
                    rowPath.addPath(shapePath, Offset(start + 48f * unitX, top * unitY))
                }
                for (j in ThemeIllustrationLineOffsets.indices) {
                    shapePath.rewind()
                    shapePath.addSquircleRect(
                        ThemeIllustrationLineWidths[j] * unitX,
                        24f * unitY,
                        12f * cornerUnit,
                        squircleEnabled = squircleEnabled,
                    )
                    for ((index, top) in ThemeIllustrationRowTops.withIndex()) {
                        val rowPath = if (index == 0) accentLinePath else linePath
                        rowPath.addPath(shapePath, Offset(start + 112f * unitX, (top + ThemeIllustrationLineOffsets[j]) * unitY))
                    }
                }
                onDrawBehind {
                    if (bgBrush != null) drawRect(brush = bgBrush) else drawRect(color = bgColor)
                    drawPath(panelPath, panelColor)
                    drawPath(linePath, lineColor)
                    if (monetColors != null) {
                        drawPath(accentPanelPath, monetColors.secondaryContainerVariant)
                        drawPath(accentLinePath, monetColors.onSecondaryContainerVariant)
                    }
                }
            },
    )
}

/**
 * Resolves the light/dark preview colors when Monet dynamic color is enabled, mirroring
 * [StarroadThemeHost] so system wallpaper seed, custom seed, palette style, color spec,
 * and dark pure-black OLED mode are reflected accurately in the preview cards.
 */
@Composable
private fun rememberMonetPreviewColors(
    appearance: Appearance,
    monetAvailable: Boolean,
    dark: Boolean,
    bookThemeIndex: Int = 0,
): Colors {
    val effectiveKeyColor = appearance.withMonet(enabled = true, wallpaperAvailable = monetAvailable).keyColorIndex
    val bookKeyColorIndex = bookThemeIndex.takeIf { it in 1..KEY_COLOR_VALUES.size } ?: 0
    val resolvedKeyColorIndex = if (bookKeyColorIndex > 0) bookKeyColorIndex else effectiveKeyColor
    val keyColor: Color? = if (resolvedKeyColorIndex in 1..KEY_COLOR_VALUES.size) {
        Color(KEY_COLOR_VALUES[resolvedKeyColorIndex - 1])
    } else {
        null
    }
    val paletteStyle = ThemePaletteStyle.entries.getOrElse(appearance.paletteStyle) {
        ThemePaletteStyle.TonalSpot
    }
    val colorSpec = ThemeColorSpec.entries.getOrElse(appearance.colorSpec) {
        ThemeColorSpec.Spec2025
    }
    val controller = remember(keyColor, paletteStyle, colorSpec, dark) {
        ThemeController(
            colorSchemeMode = if (dark) ColorSchemeMode.MonetDark else ColorSchemeMode.MonetLight,
            keyColor = keyColor,
            paletteStyle = paletteStyle,
            colorSpec = colorSpec,
            isDark = dark,
        )
    }
    val base = controller.currentColors()
    return if (dark && appearance.pureBlackBackground) {
        remember(base) { base.copy(background = Color.Black, surface = Color.Black) }
    } else {
        base
    }
}

private val ThemeIllustrationGradientColors = listOf(Color(0xFF406EFF), Color(0xFF55B9FA))
private val ThemeIllustrationLightPanelColor = Color.White.copy(alpha = 0.2f)
private val ThemeIllustrationDarkPanelColor = Color.Black.copy(alpha = 0.2f)
private val ThemeIllustrationLightLineColor = Color(0xFF285ABC).copy(alpha = 0.6f)
private val ThemeIllustrationDarkLineColor = Color.White.copy(alpha = 0.35f)
private val ThemeIllustrationRowTops = floatArrayOf(148f, 356f)
private val ThemeIllustrationLineOffsets = floatArrayOf(52f, 100f)
private val ThemeIllustrationLineWidths = floatArrayOf(460f, 312f)
