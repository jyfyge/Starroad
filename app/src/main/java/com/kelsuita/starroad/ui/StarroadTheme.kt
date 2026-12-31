package com.kelsuita.starroad.ui

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.kelsuita.starroad.data.Appearance
import com.kelsuita.starroad.data.CustomFontManager
import com.kelsuita.starroad.data.KEY_COLOR_VALUES
import com.kelsuita.starroad.data.normalizeUiScale
import com.kelsuita.starroad.data.withMonet
import org.json.JSONObject
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeColorSpec
import top.yukonga.miuix.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.theme.ThemePaletteStyle

internal val LocalPlatformDensity = compositionLocalOf<Density?> { null }

@SuppressLint("InlinedApi")
internal fun monetSeedColor(context: Context): Color? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val parsed = runCatching {
            val json = Settings.Secure.getString(context.contentResolver, "theme_customization_overlay_packages")
            val hex = json?.let { JSONObject(it).optString("android.theme.customization.system_palette") }.orEmpty()
            if (hex.isNotBlank()) {
                Color(android.graphics.Color.parseColor(if (hex.startsWith("#")) hex else "#$hex"))
            } else {
                null
            }
        }.getOrNull()
        if (parsed != null) return parsed
    }
    return runCatching {
        Color(context.resources.getColor(android.R.color.system_accent1_500, context.theme))
    }.getOrNull()
}

/**
 * Shared theme host inheriting full [Appearance] (theme mode, Monet palette/style/spec/key color,
 * OLED pure black, UI scale, custom font/weight, expense/income palette, and blur capability).
 * Reused across [com.kelsuita.starroad.MainActivity], [com.kelsuita.starroad.auto.AutoConfirmActivity],
 * and [com.kelsuita.starroad.auto.AutoOverlayHost].
 */
@Composable
internal fun StarroadThemeHost(
    appearance: Appearance,
    forceBlurOff: Boolean = false,
    monetSeedTick: Int = 0,
    bookThemeIndex: Int = 0,
    content: @Composable (dark: Boolean, monetAvailable: Boolean) -> Unit,
) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val dark = when (appearance.themeMode) {
        1 -> true
        2 -> false
        else -> systemDark
    }
    val monetSeed = remember(context, monetSeedTick) { monetSeedColor(context) }
    val monetAvailable = monetSeed != null
    val effectiveKeyColor = appearance.withMonet(appearance.monetEnabled, monetAvailable).keyColorIndex
    val bookKeyColorIndex = if (appearance.monetEnabled) {
        bookThemeIndex.takeIf { it in 1..KEY_COLOR_VALUES.size } ?: 0
    } else {
        0
    }
    val resolvedKeyColorIndex = if (appearance.monetEnabled) {
        if (bookKeyColorIndex > 0) bookKeyColorIndex else effectiveKeyColor
    } else {
        0
    }
    val keyColor: Color? = if (resolvedKeyColorIndex in 1..KEY_COLOR_VALUES.size) {
        Color(KEY_COLOR_VALUES[resolvedKeyColorIndex - 1])
    } else {
        null
    }
    val stockPalette = !appearance.monetEnabled
    val colorSchemeMode = when {
        !appearance.monetEnabled -> if (dark) ColorSchemeMode.Dark else ColorSchemeMode.Light
        keyColor != null -> if (dark) ColorSchemeMode.MonetDark else ColorSchemeMode.MonetLight
        else -> when (appearance.themeMode) {
            1 -> ColorSchemeMode.MonetDark
            2 -> ColorSchemeMode.MonetLight
            else -> ColorSchemeMode.MonetSystem
        }
    }
    val paletteStyle = ThemePaletteStyle.entries.getOrElse(appearance.paletteStyle) {
        ThemePaletteStyle.TonalSpot
    }
    val colorSpec = ThemeColorSpec.entries.getOrElse(appearance.colorSpec) {
        ThemeColorSpec.Spec2025
    }
    val baseController = remember(colorSchemeMode, keyColor, paletteStyle, colorSpec, dark) {
        ThemeController(
            colorSchemeMode = colorSchemeMode,
            keyColor = keyColor,
            paletteStyle = paletteStyle,
            colorSpec = colorSpec,
            isDark = dark,
        )
    }
    val baseColors = baseController.currentColors()
    val pureBlackOverride = dark && appearance.monetEnabled && appearance.pureBlackBackground
    val controller = remember(baseController, baseColors, pureBlackOverride) {
        if (pureBlackOverride) {
            val blackColors = baseColors.copy(background = Color.Black, surface = Color.Black)
            ThemeController(
                colorSchemeMode = ColorSchemeMode.Dark,
                lightColors = blackColors,
                darkColors = blackColors,
                isDark = true,
            )
        } else {
            baseController
        }
    }
    val blurActive = !forceBlurOff &&
        appearance.blurEnabled &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        isRuntimeShaderSupported()

    val platformDensity = LocalPlatformDensity.current ?: LocalDensity.current
    val baseDensity = LocalDensity.current
    val scaledDensity = remember(baseDensity, appearance.uiScale) {
        Density(
            density = baseDensity.density * normalizeUiScale(appearance.uiScale),
            fontScale = baseDensity.fontScale,
        )
    }
    val customFontFamily = remember(context, appearance.fontMode, appearance.fontWeight, appearance.fontRevision) {
        if (appearance.fontMode == CustomFontManager.FOLLOW_SYSTEM) {
            null
        } else {
            CustomFontManager.load(context, appearance.fontMode, appearance.fontWeight)
        }
    }
    val baseTextStyles = MiuixTheme.textStyles
    val textStyles = remember(baseTextStyles, customFontFamily) {
        if (customFontFamily != null) {
            CustomFontManager.applyFontFamily(baseTextStyles, customFontFamily)
        } else {
            baseTextStyles
        }
    }

    CompositionLocalProvider(
        LocalPlatformDensity provides platformDensity,
        LocalDensity provides scaledDensity,
        LocalBlurActive provides blurActive,
        LocalStockPalette provides stockPalette,
        LocalExpenseRedIncomeGreen provides appearance.expenseRedIncomeGreen,
        LocalBaseTextStyles provides baseTextStyles,
    ) {
        MiuixTheme(controller = controller, textStyles = textStyles) {
            content(dark, monetAvailable)
        }
    }
}
