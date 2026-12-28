package com.kelsuita.starroad.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.kelsuita.starroad.BuildConfig
import com.kelsuita.starroad.StarroadRoute
import com.kelsuita.starroad.data.FeatureSwitches
import com.kelsuita.starroad.data.Languages
import com.kelsuita.starroad.data.tr
import com.kelsuita.starroad.domain.SettingsSearchEngine
import com.kelsuita.starroad.domain.SettingsSearchEntry
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassSearchOverlay
import top.yukonga.miuix.kmp.glass.GlassSearchOverlayDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

/**
 * Shared 5-card settings root directory rendered from [SETTINGS_DIRECTORY_ROOTS] with
 * Starswish-style [SettingsEntryIcon] tiles. Reused verbatim by [SettingsHomeScreen]
 * (both bottom tab and pushed SettingsRoot) and [TabletSettingsScreen] left pane.
 */
internal fun LazyListScope.settingsDirectoryItems(
    currentBookName: String,
    developerMode: Boolean,
    features: FeatureSwitches,
    selectedRoot: StarroadRoute? = null,
    showIcons: Boolean = true,
    onSelectRoot: (StarroadRoute) -> Unit,
) {
    val groups = settingsDirectoryCardGroups(developerMode, features)
    groups.forEachIndexed { cardIndex, nodes ->
        item(key = "settings_card_$cardIndex") {
            Card(Modifier.fillMaxWidth(), cornerRadius = AppCardRadius, insideMargin = PaddingValues(0.dp)) {
                nodes.forEach { node ->
                    val accent = node.iconAccent ?: SettingsAccents.Blue
                    val iconVec = node.icon ?: iconSettings
                    val summary = if (node.route == StarroadRoute.About) {
                        tr("settings.about_summary", BuildConfig.VERSION_NAME)
                    } else null
                    val endText = if (node.route == StarroadRoute.BookData) currentBookName else null
                    SettingsEntryRow(
                        title = tr(node.titleKey),
                        modifier = if (node.route == StarroadRoute.DeveloperOptions) {
                            Modifier.preferenceFlashTarget("settings.developer")
                        } else {
                            Modifier
                        },
                        icon = if (showIcons) {
                            { SettingsEntryIcon(accent, iconVec) }
                        } else {
                            null
                        },
                        summary = summary,
                        endText = endText,
                        selected = selectedRoot == node.route,
                        onClick = { onSelectRoot(node.route) },
                    )
                }
            }
        }
    }
}

/**
 * Full-screen Miuix 0.9.5 [GlassSearchOverlay] aligned with Starswish's search experience,
 * triggered from the Settings TopAppBar search action button.
 */
@Composable
internal fun SettingsSearchOverlay(
    expanded: Boolean,
    onDismiss: () -> Unit,
    entries: List<SettingsSearchEntry<StarroadRoute>>,
    blurActive: Boolean,
    quickJumpEntries: List<SettingsSearchEntry<StarroadRoute>> = emptyList(),
    wideLayout: Boolean = false,
    showIcons: Boolean = true,
    onSelect: (SettingsSearchEntry<StarroadRoute>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val layoutDirection = LocalLayoutDirection.current
    val listState = rememberLazyListState()

    AppBackHandler(enabled = expanded) {
        focusManager.clearFocus()
        keyboardController?.hide()
        onDismiss()
    }

    LaunchedEffect(expanded) {
        if (expanded) listState.scrollToItem(0)
    }

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val cutout = WindowInsets.displayCutout.asPaddingValues()
    val baseSide = if (wideLayout) 32.dp else 12.dp
    val sideStart = maxOf(baseSide, cutout.calculateStartPadding(layoutDirection))
    val sideEnd = maxOf(baseSide, cutout.calculateEndPadding(layoutDirection))
    val headerReserve = statusTop +
        GlassSearchOverlayDefaults.BarHeight +
        GlassSearchOverlayDefaults.VerticalPadding * 2 +
        8.dp

    GlassSearchOverlay(
        expanded = expanded,
        onDismissRequest = onDismiss,
        modifier = modifier.fillMaxSize(),
        label = tr("settings.search_hint"),
        scrollOffset = {
            if (listState.firstVisibleItemIndex > 0) 100f
            else listState.firstVisibleItemScrollOffset.toFloat()
        },
        blurEnabled = blurActive,
        searchIcon = iconSearch,
        closeIcon = iconClose,
    ) { query ->
        LaunchedEffect(query) {
            listState.scrollToItem(0)
        }
        val trimmed = query.trim()
        val grouped = remember(trimmed, entries) {
            val matches = SettingsSearchEngine.filter(entries, trimmed)
            val byGroup = LinkedHashMap<StarroadRoute, MutableList<SettingsSearchEntry<StarroadRoute>>>()
            for (m in matches) {
                val root = settingsDisplayRoot(m.route)
                byGroup.getOrPut(root) { mutableListOf() }.add(m)
            }
            byGroup.entries.map { it.key to it.value.toList() }
        }
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .scrollEndHaptic(),
            contentPadding = PaddingValues(
                start = sideStart,
                end = sideEnd,
                top = headerReserve,
                bottom = navBottom + 16.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (trimmed.isEmpty() && quickJumpEntries.isNotEmpty()) {
                item(key = "settings_search_quick_jump") {
                    SearchResultWidthSlot(wideLayout = wideLayout) {
                        CardSection(title = tr("settings.search_quick_title")) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = AppCardRadius,
                                insideMargin = PaddingValues(0.dp),
                            ) {
                                Column(Modifier.fillMaxWidth()) {
                                    quickJumpEntries.forEach { entry ->
                                        SettingsSearchResultRow(
                                            root = settingsDisplayRoot(entry.route),
                                            entry = entry,
                                            query = "",
                                            showIcon = true,
                                            showIcons = showIcons,
                                            onClick = {
                                                focusManager.clearFocus()
                                                keyboardController?.hide()
                                                onSelect(entry)
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (trimmed.isNotEmpty() && grouped.isEmpty()) {
                item(key = "settings_search_empty") {
                    SearchResultWidthSlot(wideLayout = wideLayout) {
                        Card(Modifier.fillMaxWidth(), cornerRadius = AppCardRadius) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp, horizontal = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                ColoredSymbolBadge(
                                    icon = iconSearch,
                                    color = MiuixTheme.colorScheme.tertiaryContainer,
                                    tint = MiuixTheme.colorScheme.onTertiaryContainer,
                                    sizeDp = 44,
                                    iconSizeDp = 22,
                                    cornerDp = 15,
                                )
                                Text(
                                    text = tr("settings.search_no_results"),
                                    style = MiuixTheme.textStyles.title4,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = tr("settings.search_empty_hint"),
                                    style = MiuixTheme.textStyles.body2,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                )
                            }
                        }
                    }
                }
            }
            grouped.forEach { (root, groupEntries) ->
                item(key = "search_${root::class.simpleName}") {
                    SearchResultWidthSlot(wideLayout = wideLayout) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = AppCardRadius,
                            insideMargin = PaddingValues(0.dp),
                        ) {
                            Column(Modifier.fillMaxWidth()) {
                                groupEntries.forEachIndexed { idx, entry ->
                                    SettingsSearchResultRow(
                                        root = root,
                                        entry = entry,
                                        query = trimmed,
                                        showIcon = idx == 0,
                                        showIcons = showIcons,
                                        onClick = {
                                            focusManager.clearFocus()
                                            keyboardController?.hide()
                                            onSelect(entry)
                                        },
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
private fun SearchResultWidthSlot(
    wideLayout: Boolean,
    content: @Composable () -> Unit,
) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        Box(
            Modifier
                .then(if (wideLayout) Modifier.widthIn(max = 880.dp) else Modifier)
                .fillMaxWidth(),
        ) {
            content()
        }
    }
}

@Composable
private fun SettingsSearchResultRow(
    root: StarroadRoute,
    entry: SettingsSearchEntry<StarroadRoute>,
    query: String,
    showIcon: Boolean,
    showIcons: Boolean = true,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showIcons) {
            if (showIcon) {
                SettingsSearchGroupIcon(root)
                Spacer(Modifier.width(14.dp))
            } else {
                Spacer(Modifier.width(42.dp))
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = highlightedMatch(entry.title, query),
                style = MiuixTheme.textStyles.headline1,
                fontWeight = FontWeight.Medium,
                color = MiuixTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (entry.subtitle.isNotBlank()) {
                Text(
                    text = entry.subtitle,
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SettingsSearchGroupIcon(root: StarroadRoute) {
    val node = settingsRootNodeFor(root)
    SettingsEntryIcon(
        accent = node?.iconAccent ?: SettingsAccents.Blue,
        icon = node?.icon ?: iconSettings,
    )
}

@Composable
private fun highlightedMatch(title: String, query: String): AnnotatedString {
    val accent = MiuixTheme.colorScheme.primary
    val q = query.trim()
    return remember(title, q, accent) {
        if (q.isEmpty()) {
            AnnotatedString(title)
        } else {
            buildAnnotatedString {
                var cursor = 0
                while (true) {
                    val idx = title.indexOf(q, startIndex = cursor, ignoreCase = true)
                    if (idx < 0) {
                        append(title.substring(cursor))
                        break
                    }
                    append(title.substring(cursor, idx))
                    withStyle(SpanStyle(color = accent)) {
                        append(title.substring(idx, idx + q.length))
                    }
                    cursor = idx + q.length
                }
            }
        }
    }
}

/**
 * Single unified Settings root screen used both as the 4th bottom navigation tab (no back button)
 * and when pushed onto the back stack as [StarroadRoute.SettingsRoot] (with back button).
 */
@Composable
internal fun SettingsHomeScreen(
    currentBookName: String,
    developerMode: Boolean,
    features: FeatureSwitches,
    wideLayout: Boolean,
    searchExpanded: Boolean,
    onSearchExpandedChange: (Boolean) -> Unit,
    onOpenRoute: (StarroadRoute) -> Unit,
    onSelectSearchEntry: (SettingsSearchEntry<StarroadRoute>) -> Unit,
    showIcons: Boolean = true,
    showBackButton: Boolean = false,
    onBack: () -> Unit = {},
    contentPadding: PaddingValues = PaddingValues(0.dp),
    modifier: Modifier = Modifier,
) {
    val pageBackground = MiuixTheme.colorScheme.surface
    val blurActive = LocalBlurActive.current
    val pageBackdrop = rememberLayerBackdrop(backgroundColor = pageBackground)
    val listState = rememberLazyListState()
    val scrollBehavior = MiuixScrollBehavior()
    val isScrolled by remember(listState, scrollBehavior) {
        derivedStateOf { listState.canScrollBackward || scrollBehavior.state.overscrollOffset < -1f }
    }

    val searchEntries = remember(developerMode, features, Languages.current) {
        buildSettingsSearchIndex(developerMode, features)
    }

    Box(modifier = modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = pageBackground,
            topBar = {
                StarroadTopAppBar(
                    title = tr("settings.title"),
                    expandable = true,
                    glass = blurActive,
                    pageBackground = pageBackground,
                    backdrop = pageBackdrop,
                    isContentScrolled = isScrolled,
                    scrollBehavior = scrollBehavior,
                    navigationIcon = {
                        if (showBackButton) {
                            TopBarIconButton(
                                onClick = onBack,
                                icon = iconBack,
                                contentDescription = tr("common.back"),
                            )
                        }
                    },
                    actions = {
                        TopBarIconButton(
                            onClick = { onSearchExpandedChange(true) },
                            icon = iconSearch,
                            contentDescription = tr("settings.search_hint"),
                        )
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
                        state = listState,
                        overscrollEffect = null,
                        modifier = Modifier
                            .fillMaxSize()
                            .scrollEndHaptic()
                            .overScrollVertical(onOffsetChanged = rememberOverscrollOffsetHandler(scrollBehavior))
                            .nestedScroll(scrollBehavior.nestedScrollConnection),
                        contentPadding = PaddingValues(
                            start = 12.dp,
                            end = 12.dp,
                            top = innerPadding.calculateTopPadding() + 8.dp,
                            bottom = maxOf(
                                innerPadding.calculateBottomPadding(),
                                contentPadding.calculateBottomPadding(),
                                navBarBottomPadding(),
                            ) + 24.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        settingsDirectoryItems(
                            currentBookName = currentBookName,
                            developerMode = developerMode,
                            features = features,
                            selectedRoot = null,
                            showIcons = showIcons,
                            onSelectRoot = onOpenRoute,
                        )
                    }
                }
            }
        }

        val quickJumpEntries = remember(developerMode, Languages.current) {
            buildSettingsQuickJumpEntries(developerMode)
        }
        SettingsSearchOverlay(
            expanded = searchExpanded,
            onDismiss = { onSearchExpandedChange(false) },
            entries = searchEntries,
            quickJumpEntries = quickJumpEntries,
            blurActive = blurActive,
            wideLayout = wideLayout,
            showIcons = showIcons,
            onSelect = { entry ->
                onSearchExpandedChange(false)
                onSelectSearchEntry(entry)
            },
        )
    }
}
