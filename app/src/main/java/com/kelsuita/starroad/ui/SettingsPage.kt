package com.kelsuita.starroad.ui

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.captionBar
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.kelsuita.starroad.BuildConfig
import com.kelsuita.starroad.StarroadRoute
import com.kelsuita.starroad.auto.AutoTrackConfig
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
import top.yukonga.miuix.kmp.glass.GlassNavigationRailDefaults
import top.yukonga.miuix.kmp.glass.GlassSearchOverlay
import top.yukonga.miuix.kmp.glass.GlassSearchOverlayDefaults
import top.yukonga.miuix.kmp.glass.rememberGlassSearchBarAlpha
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@Composable
internal fun rememberAutoAccountingStatusText(): String {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    fun computeActive(): Boolean =
        AutoTrackConfig.isEnabled(context) && AutoTrackConfig.isAccessibilityServiceEnabled(context)
    var active by remember(context) { mutableStateOf(computeActive()) }
    DisposableEffect(context, lifecycleOwner) {
        val prefs = context.applicationContext.getSharedPreferences(
            "starroad_auto_track_prefs",
            Context.MODE_PRIVATE,
        )
        val prefListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
            active = computeActive()
        }
        val lifecycleObserver = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                active = computeActive()
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(prefListener)
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)
        active = computeActive()
        onDispose {
            prefs.unregisterOnSharedPreferenceChangeListener(prefListener)
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
        }
    }
    return if (active) tr("auto.status_on") else tr("auto.status_off")
}

/**
 * Shared 6-card settings root directory rendered from [SETTINGS_DIRECTORY_ROOTS] with
 * Starswish-style [SettingsEntryIcon] tiles. Reused verbatim by [SettingsHomeScreen]
 * (both bottom tab and pushed SettingsRoot) and [TabletSettingsScreen] left pane.
 */
internal fun LazyListScope.settingsDirectoryItems(
    currentBookName: String,
    autoAccountingStatus: String,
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
                    val endText = when (node.route) {
                        StarroadRoute.BookData -> currentBookName
                        StarroadRoute.AutoAccounting -> autoAccountingStatus
                        StarroadRoute.About -> BuildConfig.VERSION_NAME.takeIf { it.isNotBlank() }
                        else -> null
                    }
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
                        endText = endText,
                        selected = selectedRoot == node.route,
                        onClick = { onSelectRoot(node.route) },
                    )
                }
            }
        }
    }
}

private const val SETTINGS_SEARCH_PREFS = "starroad_prefs"
private const val KEY_SETTINGS_RECENT_SEARCHES = "settings_recent_searches"
private const val MAX_RECENT_SEARCHES = 5
private const val RECENT_SEARCH_SEPARATOR = "\u001F"

/**
 * Focus and semantics isolation matching Miuix 0.9.5-rc08 official `GlassSearch`:
 * only the active layer (browsing page or search overlay) receives focus and semantics.
 */
internal fun Modifier.searchLayer(active: Boolean): Modifier = this
    .focusProperties {
        onEnter = {
            if (!active) cancelFocusChange()
        }
    }
    .focusGroup()
    .then(if (active) Modifier else Modifier.clearAndSetSemantics { })

/**
 * Full-screen Miuix 0.9.5-rc08 [GlassSearchOverlay] with hoisted [TextFieldState],
 * persistent recent search chips, and exit-query snapshot to prevent list flash while closing.
 */
@OptIn(ExperimentalLayoutApi::class)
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
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val layoutDirection = LocalLayoutDirection.current
    val listState = rememberLazyListState()
    var bouncePx by remember { mutableFloatStateOf(0f) }
    val queryState = remember { TextFieldState() }
    val searchPrefs = remember(context) {
        context.applicationContext.getSharedPreferences(SETTINGS_SEARCH_PREFS, Context.MODE_PRIVATE)
    }
    var recentQueries by remember(searchPrefs) {
        mutableStateOf(
            searchPrefs.getString(KEY_SETTINGS_RECENT_SEARCHES, null)
                ?.split(RECENT_SEARCH_SEPARATOR)
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() }
                ?.distinct()
                ?.take(MAX_RECENT_SEARCHES)
                .orEmpty(),
        )
    }
    var exitQuery by remember { mutableStateOf<String?>(null) }

    fun saveRecentQuery(raw: String) {
        val clean = raw.trim()
        if (clean.isEmpty()) return
        val updated = (listOf(clean) + recentQueries.filterNot { it.equals(clean, ignoreCase = true) })
            .take(MAX_RECENT_SEARCHES)
        recentQueries = updated
        searchPrefs.edit().putString(KEY_SETTINGS_RECENT_SEARCHES, updated.joinToString(RECENT_SEARCH_SEPARATOR)).apply()
    }

    fun clearRecentQueries() {
        if (!expanded) return
        recentQueries = emptyList()
        searchPrefs.edit().remove(KEY_SETTINGS_RECENT_SEARCHES).apply()
    }

    fun dismissOverlay() {
        if (!expanded) return
        val current = queryState.text.toString().trim()
        if (current.isNotEmpty()) saveRecentQuery(current)
        exitQuery = current
        focusManager.clearFocus()
        keyboardController?.hide()
        onDismiss()
    }

    fun selectEntry(entry: SettingsSearchEntry<StarroadRoute>) {
        if (!expanded) return
        val current = queryState.text.toString().trim()
        if (current.isNotEmpty()) saveRecentQuery(current)
        exitQuery = current
        focusManager.clearFocus()
        keyboardController?.hide()
        onSelect(entry)
    }

    LaunchedEffect(expanded) {
        if (expanded) {
            exitQuery = null
            listState.scrollToItem(0)
        }
    }

    val safeInsets = WindowInsets.systemBars.union(WindowInsets.captionBar).union(WindowInsets.displayCutout)
    val safeTop = safeInsets.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val glassRail = LocalGlassRailState.current
    val searchExtraTop = (GlassNavigationRailDefaults.MinTopInset - safeTop).coerceAtLeast(0.dp)
    val railSearchClearance = if (glassRail != null) {
        (searchExtraTop +
            GlassNavigationRailDefaults.CollapsedTop +
            GlassNavigationRailDefaults.CollapsedHeight +
            4.dp) * (1f - glassRail.progress)
    } else {
        0.dp
    }
    val baseSide = if (wideLayout) 32.dp else 12.dp
    val headerReserve = safeTop +
        railSearchClearance +
        GlassSearchOverlayDefaults.BarHeight +
        GlassSearchOverlayDefaults.VerticalPadding * 2 +
        8.dp
    var isPlaceholderState by remember { mutableStateOf(false) }

    GlassSearchOverlay(
        expanded = expanded,
        onDismissRequest = ::dismissOverlay,
        scrollMaterialThreshold = GlassSearchOverlayDefaults.VerticalPadding,
        modifier = modifier.fillMaxSize().searchLayer(active = expanded),
        horizontalInsetsModifier = Modifier.horizontalSafeAndRailPadding(),
        label = tr("settings.search_hint"),
        queryState = queryState,
        topInsets = safeInsets.only(WindowInsetsSides.Top),
        searchTopPadding = { railSearchClearance },
        scrollOffset = {
            when {
                isPlaceholderState || listState.layoutInfo.totalItemsCount == 0 -> 0f
                listState.firstVisibleItemIndex == 0 -> listState.firstVisibleItemScrollOffset - bouncePx
                else -> Float.MAX_VALUE
            }
        },
        blurEnabled = blurActive,
        searchIcon = iconSearch,
        closeIcon = iconClose,
    ) { query ->
        val trimmed = (if (!expanded && exitQuery != null) exitQuery else query).orEmpty().trim()
        LaunchedEffect(trimmed) {
            listState.scrollToItem(0)
        }
        val grouped = remember(trimmed, entries) {
            val matches = SettingsSearchEngine.filter(entries, trimmed)
            val byGroup = LinkedHashMap<StarroadRoute, MutableList<SettingsSearchEntry<StarroadRoute>>>()
            for (m in matches) {
                val root = settingsDisplayRoot(m.route)
                byGroup.getOrPut(root) { mutableListOf() }.add(m)
            }
            byGroup.entries.map { it.key to it.value.toList() }
        }
        val placeholderNow = (trimmed.isNotEmpty() && grouped.isEmpty()) ||
            (trimmed.isEmpty() && recentQueries.isEmpty() && quickJumpEntries.isEmpty())
        LaunchedEffect(placeholderNow) {
            isPlaceholderState = placeholderNow
        }
        LazyColumn(
            state = listState,
            overscrollEffect = null,
            modifier = Modifier
                .fillMaxSize()
                .horizontalSafeAndRailPadding()
                .imePadding()
                .scrollEndHaptic()
                .overScrollVertical(onOffsetChanged = { bouncePx = it }),
            contentPadding = PaddingValues(
                start = baseSide,
                end = baseSide,
                top = headerReserve,
                bottom = navBottom + 16.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (trimmed.isEmpty() && recentQueries.isNotEmpty()) {
                item(key = "settings_search_recent") {
                    SearchResultWidthSlot(wideLayout = wideLayout) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = tr("settings.search_recent_title"),
                                    style = MiuixTheme.textStyles.subtitle,
                                    color = MiuixTheme.colorScheme.onBackgroundVariant,
                                )
                                Text(
                                    text = tr("settings.search_clear_recent"),
                                    style = MiuixTheme.textStyles.footnote1,
                                    color = MiuixTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .squircleClip(8.dp)
                                        .clickable(onClick = ::clearRecentQueries)
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = AppCardRadius,
                                insideMargin = PaddingValues(12.dp),
                            ) {
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    recentQueries.forEach { term ->
                                        Text(
                                            text = term,
                                            style = MiuixTheme.textStyles.body2,
                                            color = MiuixTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier
                                                .squircleSurface(MiuixTheme.colorScheme.surfaceContainerHigh, 10.dp)
                                                .clickable(enabled = expanded) {
                                                    queryState.setTextAndPlaceCursorAtEnd(term)
                                                }
                                                .padding(horizontal = 12.dp, vertical = 7.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (trimmed.isEmpty() && quickJumpEntries.isNotEmpty()) {
                item(key = "settings_search_quick_jump") {
                    SearchResultWidthSlot(wideLayout = wideLayout) {
                        CardSection(title = tr("settings.search_quick_title")) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = AppCardRadius,
                                insideMargin = PaddingValues(0.dp),
                                showDividers = LocalDividerConfig.current.showOtherOption,
                            ) {
                                quickJumpEntries.forEach { entry ->
                                    SettingsSearchResultRow(
                                        root = settingsDisplayRoot(entry.route),
                                        entry = entry,
                                        query = "",
                                        showIcon = true,
                                        showIcons = showIcons,
                                        onClick = { selectEntry(entry) },
                                    )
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
                            showDividers = LocalDividerConfig.current.showOtherOption,
                        ) {
                            groupEntries.forEachIndexed { idx, entry ->
                                SettingsSearchResultRow(
                                    root = root,
                                    entry = entry,
                                    query = trimmed,
                                    showIcon = idx == 0,
                                    showIcons = showIcons,
                                    onClick = { selectEntry(entry) },
                                )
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
    val autoAccountingStatus = rememberAutoAccountingStatusText()
    val pageAlpha = rememberGlassSearchBarAlpha(searchExpanded)
    var pendingSearchEntry by remember { mutableStateOf<SettingsSearchEntry<StarroadRoute>?>(null) }
    val latestOnSelectSearchEntry by rememberUpdatedState(onSelectSearchEntry)
    LaunchedEffect(pendingSearchEntry) {
        val target = pendingSearchEntry ?: return@LaunchedEffect
        withFrameNanos { }
        pendingSearchEntry = null
        latestOnSelectSearchEntry(target)
    }

    CompositionLocalProvider(LocalOptionCardDividers provides LocalDividerConfig.current.showOtherOption) {
    Box(modifier = modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = pageAlpha.value }
                .searchLayer(active = !searchExpanded),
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
                    fadeTitleWithGlassRail = !showBackButton,
                    searchExpanded = searchExpanded,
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
                        userScrollEnabled = !searchExpanded,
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
                            autoAccountingStatus = autoAccountingStatus,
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
                pendingSearchEntry = entry
                onSearchExpandedChange(false)
            },
        )
    }
    }
}
