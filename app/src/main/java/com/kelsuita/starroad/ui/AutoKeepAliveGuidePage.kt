package com.kelsuita.starroad.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.kelsuita.starroad.auto.AutoTrackConfig
import com.kelsuita.starroad.data.tr
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

internal fun isIgnoringBatteryOptimizations(context: Context): Boolean {
    val pm = context.applicationContext.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return false
    return runCatching { pm.isIgnoringBatteryOptimizations(context.packageName) }.getOrDefault(false)
}

internal fun openBatteryOptimizationSettings(context: Context): Boolean {
    val req = Intent(
        Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
        Uri.parse("package:${context.packageName}"),
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return runCatching {
        context.startActivity(req)
        true
    }.getOrElse {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
            true
        }.getOrDefault(false)
    }
}

internal fun openAppDetailsSettings(context: Context): Boolean = runCatching {
    context.startActivity(
        Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:${context.packageName}"),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
    )
    true
}.getOrDefault(false)

internal fun openAppNotificationSettings(context: Context): Boolean = runCatching {
    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(intent)
    true
}.getOrElse { openAppDetailsSettings(context) }

/**
 * Native Miuix secondary page providing one-tap permission setup shortcuts, per-ROM keep-alive
 * checklists (ColorOS / HyperOS / OriginOS / HarmonyOS / AOSP), and auto-accounting FAQ.
 */
@Composable
internal fun AutoKeepAliveGuidePage(
    onBack: () -> Unit,
    onShowNotice: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val pageBackground = MiuixTheme.colorScheme.surface
    val blurActive = LocalBlurActive.current
    val pageBackdrop = rememberLayerBackdrop(backgroundColor = pageBackground)
    val scrollController = rememberLazyScrollController()
    val statusGreen = incomeColor()

    var a11yRunning by remember { mutableStateOf(AutoTrackConfig.isAccessibilityServiceEnabled(context)) }
    var overlayGranted by remember { mutableStateOf(AutoTrackConfig.isOverlayPermissionGranted(context)) }
    var batteryIgnored by remember { mutableStateOf(isIgnoringBatteryOptimizations(context)) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                a11yRunning = AutoTrackConfig.isAccessibilityServiceEnabled(context)
                overlayGranted = AutoTrackConfig.isOverlayPermissionGranted(context)
                batteryIgnored = isIgnoringBatteryOptimizations(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val defaultBrandTab = remember {
        val brand = "${Build.MANUFACTURER} ${Build.BRAND}".lowercase()
        when {
            brand.contains("oppo") || brand.contains("oneplus") || brand.contains("realme") -> 0
            brand.contains("xiaomi") || brand.contains("redmi") || brand.contains("poco") -> 1
            brand.contains("vivo") || brand.contains("iqoo") -> 2
            brand.contains("huawei") || brand.contains("honor") -> 3
            else -> 4
        }
    }
    var selectedBrand by remember { mutableIntStateOf(defaultBrandTab) }
    val brandTabs = listOf(
        tr("auto.guide.brand_coloros"),
        tr("auto.guide.brand_hyperos"),
        tr("auto.guide.brand_originos"),
        tr("auto.guide.brand_harmony"),
        tr("auto.guide.brand_aosp"),
    )
    val brandSteps = when (selectedBrand) {
        0 -> tr("auto.guide.steps_coloros")
        1 -> tr("auto.guide.steps_hyperos")
        2 -> tr("auto.guide.steps_originos")
        3 -> tr("auto.guide.steps_harmony")
        else -> tr("auto.guide.steps_aosp")
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = pageBackground,
        topBar = {
            StarroadTopAppBar(
                title = tr("auto.guide.title"),
                expandable = true,
                glass = blurActive,
                pageBackground = pageBackground,
                backdrop = pageBackdrop,
                isContentScrolled = scrollController.isScrolled,
                scrollBehavior = scrollController.scrollBehavior,
                navigationIcon = {
                    TopBarIconButton(onClick = onBack, icon = iconBack, contentDescription = tr("common.back"))
                },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (blurActive) Modifier.layerBackdrop(pageBackdrop) else Modifier),
        ) {
            CenteredContentBox {
                LazyColumn(
                    state = scrollController.listState,
                    overscrollEffect = null,
                    modifier = Modifier
                        .fillMaxSize()
                        .scrollEndHaptic()
                        .overScrollVertical(onOffsetChanged = rememberOverscrollOffsetHandler(scrollController.scrollBehavior))
                        .nestedScroll(scrollController.scrollBehavior.nestedScrollConnection),
                    contentPadding = PaddingValues(
                        start = 12.dp,
                        end = 12.dp,
                        top = innerPadding.calculateTopPadding() + 8.dp,
                        bottom = 28.dp + navBarBottomPadding(),
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item(key = "sec_quick_perms") {
                        CardSection(tr("auto.guide.section_perms")) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = AppCardRadius,
                                insideMargin = PaddingValues(0.dp),
                            ) {
                                ArrowPreference(
                                    title = tr("auto.a11y_status"),
                                    summary = if (a11yRunning) tr("auto.a11y_running") else tr("auto.a11y_stopped"),
                                    endActions = {
                                        Text(
                                            text = if (a11yRunning) tr("auto.status_on") else tr("auto.status_off"),
                                            style = MiuixTheme.textStyles.body2,
                                            color = if (a11yRunning) statusGreen else MiuixTheme.colorScheme.error,
                                        )
                                    },
                                    onClick = {
                                        runCatching {
                                            context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                                        }.onFailure { onShowNotice(tr("auto.open_a11y_failed")) }
                                    },
                                )
                                ArrowPreference(
                                    title = tr("auto.overlay_permission"),
                                    summary = if (overlayGranted) tr("auto.overlay_granted") else tr("auto.overlay_denied"),
                                    endActions = {
                                        Text(
                                            text = if (overlayGranted) tr("auto.status_granted") else tr("auto.status_denied"),
                                            style = MiuixTheme.textStyles.body2,
                                            color = if (overlayGranted) statusGreen else MiuixTheme.colorScheme.error,
                                        )
                                    },
                                    onClick = {
                                        if (!AutoTrackConfig.openOverlayPermissionSettings(context)) {
                                            onShowNotice(tr("auto.open_overlay_failed"))
                                        }
                                    },
                                )
                                ArrowPreference(
                                    title = tr("auto.guide.battery_title"),
                                    summary = if (batteryIgnored) {
                                        tr("auto.guide.battery_ok")
                                    } else {
                                        tr("auto.guide.battery_needed")
                                    },
                                    endActions = {
                                        Text(
                                            text = if (batteryIgnored) tr("auto.status_granted") else tr("auto.guide.status_pending"),
                                            style = MiuixTheme.textStyles.body2,
                                            color = if (batteryIgnored) statusGreen else SettingsAccents.Orange,
                                        )
                                    },
                                    onClick = { openBatteryOptimizationSettings(context) },
                                )
                                ArrowPreference(
                                    title = tr("auto.guide.app_details_title"),
                                    summary = tr("auto.guide.app_details_summary"),
                                    onClick = { openAppDetailsSettings(context) },
                                )
                                ArrowPreference(
                                    title = tr("auto.guide.notif_settings_title"),
                                    summary = tr("auto.guide.notif_settings_summary"),
                                    onClick = { openAppNotificationSettings(context) },
                                )
                            }
                        }
                    }

                    item(key = "sec_brand_steps") {
                        CardSection(tr("auto.guide.section_brands")) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                ScrollableDimensionTabRow(
                                    tabs = brandTabs,
                                    selectedIndex = selectedBrand,
                                    onSelect = { selectedBrand = it },
                                    insideCard = true,
                                    contentPadding = PaddingValues(0.dp),
                                )
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    cornerRadius = AppCardRadius,
                                    insideMargin = PaddingValues(16.dp),
                                ) {
                                    Text(
                                        text = brandSteps,
                                        style = MiuixTheme.textStyles.body2,
                                        color = MiuixTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }

                    item(key = "sec_faq") {
                        CardSection(tr("auto.guide.section_faq")) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = AppCardRadius,
                                insideMargin = PaddingValues(16.dp),
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    GuideFaqBlock(
                                        q = tr("auto.guide.faq1_q"),
                                        a = tr("auto.guide.faq1_a"),
                                    )
                                    GuideFaqBlock(
                                        q = tr("auto.guide.faq2_q"),
                                        a = tr("auto.guide.faq2_a"),
                                    )
                                    GuideFaqBlock(
                                        q = tr("auto.guide.faq3_q"),
                                        a = tr("auto.guide.faq3_a"),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GuideFaqBlock(q: String, a: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = q,
            style = MiuixTheme.textStyles.headline2.copy(fontWeight = FontWeight.SemiBold),
            color = MiuixTheme.colorScheme.onSurface,
        )
        Text(
            text = a,
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
    }
}
