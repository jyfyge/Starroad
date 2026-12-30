package com.kelsuita.starroad.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kelsuita.starroad.InterceptBack
import com.kelsuita.starroad.data.DataDisplayConfig
import com.kelsuita.starroad.data.db.AccountEntity
import com.kelsuita.starroad.data.db.BookEntity
import com.kelsuita.starroad.data.db.CategorySmallEntity
import com.kelsuita.starroad.data.db.CurrencyEntity
import com.kelsuita.starroad.data.db.DetailEntity
import com.kelsuita.starroad.data.db.MemberEntity
import com.kelsuita.starroad.data.db.ShopEntity
import com.kelsuita.starroad.data.db.TagEntity
import com.kelsuita.starroad.data.repo.DetailRepository
import com.kelsuita.starroad.data.tr
import com.kelsuita.starroad.domain.ChartPeriodMode
import com.kelsuita.starroad.domain.DatePeriods
import com.kelsuita.starroad.domain.DetailFilterCriteria
import com.kelsuita.starroad.domain.DetailFilterEngine
import com.kelsuita.starroad.domain.Money
import com.kelsuita.starroad.domain.PeriodRange
import java.io.File
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.longOrNull
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.FloatingActionButton
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassActionBar
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@Composable
internal fun DetailListPage(
    currentBook: BookEntity?,
    books: List<BookEntity>,
    details: List<DetailEntity>,
    accounts: List<AccountEntity>,
    smallCategories: List<CategorySmallEntity>,
    tags: List<TagEntity>,
    shops: List<ShopEntity>,
    members: List<MemberEntity> = emptyList(),
    currencies: Map<Int, CurrencyEntity>,
    validLinkIds: Set<Long> = emptySet(),
    reconciledIds: Set<Long> = emptySet(),
    linkPriorityView: Boolean = true,
    monthStart: Int,
    amountsHidden: Boolean,
    dataDisplay: DataDisplayConfig = DataDisplayConfig(),
    drillTitle: String? = null,
    initialCriteria: DetailFilterCriteria? = null,
    fixedRange: PeriodRange? = null,
    detailRepository: DetailRepository,
    onBack: () -> Unit,
    onOpenSearch: () -> Unit,
    onEditDetail: (Long) -> Unit,
    onOpenLink: (Long, Long?) -> Unit = { _, _ -> },
    onCreateDetail: () -> Unit,
    onShowNotice: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val zone = remember { ZoneId.systemDefault() }
    val pageBackground = MiuixTheme.colorScheme.surface
    val blurActive = LocalBlurActive.current
    val pageBackdrop = rememberLayerBackdrop(backgroundColor = pageBackground)
    val listState = rememberLazyListState()
    val scrollBehavior = MiuixScrollBehavior()
    val isScrolled by remember(listState, scrollBehavior) {
        derivedStateOf { listState.canScrollBackward || scrollBehavior.state.overscrollOffset < -1f }
    }

    var viewMode by remember { mutableIntStateOf(0) } // 0 = month, 1 = year, 2 = custom range
    var anchorDate by remember { mutableStateOf(LocalDate.now(zone)) }
    var customRange by remember { mutableStateOf<PeriodRange?>(null) }
    var showPeriodSheet by remember { mutableStateOf(false) }
    var filterCriteria by remember {
        mutableStateOf(
            initialCriteria ?: DetailFilterCriteria(hideSystem = dataDisplay.hideSystemDetails),
        )
    }
    LaunchedEffect(dataDisplay.hideSystemDetails) {
        if (initialCriteria == null) {
            filterCriteria = filterCriteria.copy(hideSystem = dataDisplay.hideSystemDetails)
        }
    }
    var showFilterSheet by remember { mutableStateOf(false) }

    // Multi-select mode (aligned with Xiaoxing detail_batch_edit_layout; NO export button)
    var selectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showMoveBookSheet by remember { mutableStateOf(false) }
    var showMergeConfirm by remember { mutableStateOf(false) }
    var showLinkDialog by remember { mutableStateOf(false) }
    val linkNameState = rememberTextFieldState()
    var showBatchEditSheet by remember { mutableStateOf(false) }
    var showMoreBatchSheet by remember { mutableStateOf(false) }
    var longPressedDetail by remember { mutableStateOf<DetailEntity?>(null) }
    var lastLongPressedDetail by remember { mutableStateOf<DetailEntity?>(null) }
    LaunchedEffect(longPressedDetail) {
        if (longPressedDetail != null) lastLongPressedDetail = longPressedDetail
    }
    var pendingSingleDelete by remember { mutableStateOf<DetailEntity?>(null) }

    // Expandable groups state for Year/All view (first group expanded by default)
    val expandedGroups = remember { mutableStateMapOf<String, Boolean>() }

    com.kelsuita.starroad.InterceptBack(enabled = selectionMode) {
        selectionMode = false
        selectedIds = emptySet()
    }
    AppBackHandler(enabled = selectionMode) {
        selectionMode = false
        selectedIds = emptySet()
    }
    LaunchedEffect(selectionMode) {
        if (!selectionMode) showMoreBatchSheet = false
    }
    LaunchedEffect(viewMode, anchorDate, customRange) {
        if (selectionMode) {
            selectionMode = false
            selectedIds = emptySet()
        }
    }

    val anchorMs = remember(anchorDate) { anchorDate.atStartOfDay(zone).toInstant().toEpochMilli() }
    val activeRange = remember(viewMode, anchorMs, monthStart, fixedRange, customRange) {
        when {
            fixedRange != null -> fixedRange
            viewMode == 2 -> customRange ?: DatePeriods.monthRange(anchorMs, monthStart, zone)
            viewMode == 0 -> DatePeriods.monthRange(anchorMs, monthStart, zone)
            else -> DatePeriods.yearRange(anchorMs, monthStart, zone)
        }
    }
    val filtered = remember(details, filterCriteria, activeRange) {
        DetailFilterEngine.filter(details, filterCriteria.copy(range = activeRange))
    }
    val summary = remember(filtered) { DetailFilterEngine.summarize(filtered) }
    val baseCode = currencies[currentBook?.currencyId ?: 0]?.code ?: "CNY"
    val accountNames = rememberAccountNames(accounts)
    val memberNames = remember(members) { members.associate { it.id to it.name } }
    val selectedSummary = remember(filtered, selectedIds) {
        if (selectedIds.isEmpty()) 0L
        else filtered.filter { it.id in selectedIds }.sumOf { d ->
            val net = (abs(d.amountCents) - d.refundAmountCents.coerceAtLeast(0L)).coerceAtLeast(0L)
            when (d.detailType) {
                0 -> -net
                1 -> net
                else -> d.amountCents
            }
        }
    }

    val dayGroups = remember(filtered, viewMode) {
        if (viewMode == 0) DetailFilterEngine.groupByDay(filtered, zone) else emptyList()
    }
    val periodGroups = remember(filtered, viewMode) {
        if (viewMode != 0) DetailFilterEngine.groupByMonth(filtered, zone) else emptyList()
    }

    val todayDate = remember { LocalDate.now(zone) }
    val periodLabel = drillTitle ?: when (viewMode) {
        0 -> tr("detail.list.month_title", anchorDate.year, anchorDate.monthValue)
        1 -> tr("detail.list.year_title", anchorDate.year)
        else -> detailCustomRangeLabel(customRange, todayDate, zone)
    }

    val batchBarItems = remember(com.kelsuita.starroad.data.Languages.current) {
        listOf(
            GlassNavigationItem(icon = iconEdit, label = tr("detail.batch.short_edit")),
            GlassNavigationItem(icon = iconBook, label = tr("detail.batch.short_migrate")),
            GlassNavigationItem(icon = iconDelete, label = tr("detail.batch.short_delete")),
            GlassNavigationItem(icon = iconMore, label = tr("common.more")),
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = pageBackground,
        topBar = {
            StarroadTopAppBar(
                title = if (selectionMode) tr("detail.list.selected_count", selectedIds.size) else periodLabel,
                subtitle = if (selectionMode && selectedIds.isNotEmpty()) {
                    Money.format(selectedSummary, baseCode, hidden = amountsHidden)
                } else {
                    ""
                },
                glass = blurActive,
                pageBackground = pageBackground,
                backdrop = pageBackdrop,
                isContentScrolled = isScrolled,
                scrollBehavior = scrollBehavior,
                navigationIcon = {
                    TopBarIconButton(onClick = onBack, icon = iconBack, contentDescription = tr("common.back"))
                },
                actions = {
                    TopBarIconButton(onClick = onOpenSearch, icon = iconSearch, contentDescription = tr("common.search"))
                    TopBarIconButton(
                        onClick = { showFilterSheet = true },
                        icon = iconFilter,
                        contentDescription = tr("common.filter"),
                        tint = if (filterCriteria.activeFilterCount > 0) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurface,
                    )
                },
                showAlternateButtons = selectionMode,
                alternateNavigationIcon = {
                    TopBarIconButton(
                        onClick = { selectionMode = false; selectedIds = emptySet() },
                        icon = iconClose,
                        contentDescription = tr("common.cancel"),
                    )
                },
                alternateActions = {
                    TopBarIconButton(
                        onClick = {
                            val all = filtered.map { it.id }.toSet()
                            selectedIds = if (selectedIds.size == all.size) emptySet() else all
                        },
                        icon = iconSelectAll,
                        contentDescription = tr("common.select_all"),
                    )
                },
            )
        },
        floatingActionButton = {
            if (!selectionMode) {
                FloatingActionButton(
                    onClick = onCreateDetail,
                    modifier = Modifier.fabSafePadding(),
                ) {
                    Icon(iconAdd, tr("home.add_record"), tint = MiuixTheme.colorScheme.onPrimary)
                }
            }
        },
        bottomBar = {
            GlassActionBar(
                items = batchBarItems,
                onAction = { idx ->
                    if (selectedIds.isEmpty()) return@GlassActionBar
                    when (idx) {
                        0 -> {
                            if (selectedIds.size == 1) {
                                val id = selectedIds.first()
                                selectionMode = false
                                selectedIds = emptySet()
                                onEditDetail(id)
                            } else {
                                showBatchEditSheet = true
                            }
                        }
                        1 -> showMoveBookSheet = true
                        2 -> showDeleteConfirm = true
                        3 -> showMoreBatchSheet = true
                    }
                },
                backdrop = if (blurActive) pageBackdrop else null,
                visible = selectionMode && selectedIds.isNotEmpty(),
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
                        bottom = maxOf(innerPadding.calculateBottomPadding(), navBarBottomPadding()) +
                            if (selectionMode) 28.dp else 96.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Date granularity segmented bar + arrows
                    if (drillTitle == null && fixedRange == null) {
                        item(key = "period_bar") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                IconButton(
                                    onClick = {
                                        anchorDate = if (viewMode == 0) anchorDate.minusMonths(1) else anchorDate.minusYears(1)
                                    },
                                    enabled = viewMode != 2,
                                ) {
                                    Icon(
                                        iconBack,
                                        tr("common.back"),
                                        tint = if (viewMode == 2) MiuixTheme.colorScheme.onSurface.copy(alpha = 0.3f) else MiuixTheme.colorScheme.onSurface,
                                    )
                                }
                                Box(Modifier.weight(1f)) {
                                    SegmentedTypeRow(
                                        tabs = listOf(
                                            tr("detail.list.mode_month"),
                                            tr("detail.list.mode_year"),
                                            tr("detail.list.mode_custom"),
                                        ),
                                        selectedIndex = viewMode.coerceIn(0, 2),
                                        onSelect = { idx ->
                                            if (idx == 2) {
                                                showPeriodSheet = true
                                            } else {
                                                customRange = null
                                                viewMode = idx
                                            }
                                        },
                                        insideCard = true,
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        anchorDate = if (viewMode == 0) anchorDate.plusMonths(1) else anchorDate.plusYears(1)
                                    },
                                    enabled = viewMode != 2,
                                ) {
                                    Icon(
                                        iconChevronForward,
                                        tr("common.confirm"),
                                        tint = if (viewMode == 2) MiuixTheme.colorScheme.onSurface.copy(alpha = 0.3f) else MiuixTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }

                    // Three-column summary card
                    item(key = "summary_card") {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = AppCardRadius,
                            insideMargin = PaddingValues(horizontal = 8.dp, vertical = 14.dp),
                        ) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                SummaryCell(tr("detail.list.income_label"), Money.format(summary.incomeCents, baseCode, hidden = amountsHidden), incomeColor(), Modifier.weight(1f))
                                SummaryCell(tr("detail.list.expense_label"), Money.format(summary.expenseCents, baseCode, hidden = amountsHidden), expenseColor(), Modifier.weight(1f))
                                SummaryCell(tr("detail.list.balance_label"), Money.format(summary.balanceCents, baseCode, hidden = amountsHidden), MiuixTheme.colorScheme.onSurface, Modifier.weight(1f))
                            }
                        }
                    }

                    if (filtered.isEmpty()) {
                        item(key = "empty") {
                            Card(Modifier.fillMaxWidth(), cornerRadius = AppCardRadius) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    ColoredSymbolBadge(iconNotes, MiuixTheme.colorScheme.tertiaryContainer, 44, 22, 12, MiuixTheme.colorScheme.onTertiaryContainer)
                                    Text(tr("detail.list.empty_title"), style = MiuixTheme.textStyles.headline2)
                                    Text(tr("detail.list.empty_summary"), style = MiuixTheme.textStyles.body2, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                                }
                            }
                        }
                    } else if (viewMode == 0) {
                        // Monthly view: collapsible day cards matching yearly expandable group style
                        val todayDate = LocalDate.now(zone)
                        val yesterdayDate = todayDate.minusDays(1)
                        val dayHeaderFmt = DateTimeFormatter.ofPattern("MM-dd EEEE", Locale.CHINA)
                        items(dayGroups.size, key = { "day_${dayGroups[it].date}" }) { idx ->
                            val group = dayGroups[idx]
                            val dayKey = "day_${group.date}"
                            val expanded = expandedGroups[dayKey] ?: true
                            val formattedDate = group.date.format(dayHeaderFmt)
                            val dayTitle = if (dataDisplay.shortDate) {
                                when (group.date) {
                                    todayDate -> "${tr("common.today")} · $formattedDate"
                                    yesterdayDate -> "${tr("common.yesterday")} · $formattedDate"
                                    else -> formattedDate
                                }
                            } else {
                                formattedDate
                            }
                            val showDetailDividers = LocalDividerConfig.current.showDetail
                            Card(
                                Modifier.fillMaxWidth(),
                                cornerRadius = AppCardRadius,
                                insideMargin = PaddingValues(0.dp),
                                showDividers = showDetailDividers,
                            ) {
                                BasicComponent(
                                    modifier = Modifier.semantics {
                                        if (expanded) {
                                            collapse {
                                                expandedGroups[dayKey] = false
                                                true
                                            }
                                        } else {
                                            expand {
                                                expandedGroups[dayKey] = true
                                                true
                                            }
                                        }
                                    },
                                    title = dayTitle,
                                    summary = tr(
                                        "detail.list.day_summary",
                                        Money.format(group.incomeCents, baseCode, showSymbol = false, hidden = amountsHidden),
                                        Money.format(group.expenseCents, baseCode, showSymbol = false, hidden = amountsHidden),
                                    ),
                                    onClick = { expandedGroups[dayKey] = !expanded },
                                    endActions = {
                                        MiuixExpandArrow(
                                            expanded = expanded,
                                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                        )
                                    },
                                )
                                MiuixExpandableContent(expanded = expanded, showDividers = showDetailDividers) {
                                    group.items.forEachIndexed { _, d ->
                                        val isLinked = d.linkId > 0L && d.linkId in validLinkIds
                                        DetailListRow(
                                            detail = d,
                                            accountName = accountNames[d.accountId],
                                            account2Name = accountNames[d.account2Id],
                                            memberNames = memberNames,
                                            currencyCode = currencies[d.currencyId]?.code ?: baseCode,
                                            amountsHidden = amountsHidden,
                                            dataDisplay = dataDisplay,
                                            isLinked = isLinked,
                                            showUnreconciledDot = dataDisplay.detailStyle.showCheckState && d.id !in reconciledIds,
                                            selectionMode = selectionMode,
                                            selected = d.id in selectedIds,
                                            onClick = {
                                                if (selectionMode) {
                                                    selectedIds = if (d.id in selectedIds) selectedIds - d.id else selectedIds + d.id
                                                } else if (linkPriorityView && isLinked) {
                                                    onOpenLink(d.linkId, d.id)
                                                } else {
                                                    onEditDetail(d.id)
                                                }
                                            },
                                            onLongClick = {
                                                if (selectionMode) {
                                                    selectedIds = if (d.id in selectedIds) selectedIds - d.id else selectedIds + d.id
                                                } else {
                                                    longPressedDetail = d
                                                }
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        // Year/All view: Miuix expandable groups (first expanded by default per §5.2)
                        items(periodGroups.size, key = { periodGroups[it].key }) { idx ->
                            val group = periodGroups[idx]
                            val expanded = expandedGroups[group.key] ?: (idx == 0)
                            val title = if (group.month != null) {
                                tr("detail.list.group_month_label", group.year, group.month)
                            } else {
                                tr("detail.list.year_title", group.year)
                            }
                            val showDetailDividers = LocalDividerConfig.current.showDetail
                            Card(
                                Modifier.fillMaxWidth(),
                                cornerRadius = AppCardRadius,
                                insideMargin = PaddingValues(0.dp),
                                showDividers = showDetailDividers,
                            ) {
                                BasicComponent(
                                    modifier = Modifier.semantics {
                                        if (expanded) collapse { expandedGroups[group.key] = false; true }
                                        else expand { expandedGroups[group.key] = true; true }
                                    },
                                    title = title,
                                    summary = tr(
                                        "detail.list.day_summary",
                                        Money.format(group.incomeCents, baseCode, showSymbol = false, hidden = amountsHidden),
                                        Money.format(group.expenseCents, baseCode, showSymbol = false, hidden = amountsHidden),
                                    ),
                                    onClick = { expandedGroups[group.key] = !expanded },
                                    endActions = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = Money.format(group.balanceCents, baseCode, hidden = amountsHidden),
                                                style = MiuixTheme.textStyles.body2.copy(fontWeight = FontWeight.Medium),
                                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            MiuixExpandArrow(
                                                expanded = expanded,
                                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                            )
                                        }
                                    },
                                )
                                MiuixExpandableContent(expanded = expanded, showDividers = showDetailDividers) {
                                    group.items.forEachIndexed { _, d ->
                                        val isLinked = d.linkId > 0L && d.linkId in validLinkIds
                                        DetailListRow(
                                            detail = d,
                                            accountName = accountNames[d.accountId],
                                            account2Name = accountNames[d.account2Id],
                                            memberNames = memberNames,
                                            currencyCode = currencies[d.currencyId]?.code ?: baseCode,
                                            amountsHidden = amountsHidden,
                                            dataDisplay = dataDisplay,
                                            isLinked = isLinked,
                                            showUnreconciledDot = dataDisplay.detailStyle.showCheckState && d.id !in reconciledIds,
                                            showDateInRow = true,
                                            selectionMode = selectionMode,
                                            selected = d.id in selectedIds,
                                            onClick = {
                                                if (selectionMode) {
                                                    selectedIds = if (d.id in selectedIds) selectedIds - d.id else selectedIds + d.id
                                                } else if (linkPriorityView && isLinked) {
                                                    onOpenLink(d.linkId, d.id)
                                                } else {
                                                    onEditDetail(d.id)
                                                }
                                            },
                                            onLongClick = {
                                                if (selectionMode) {
                                                    selectedIds = if (d.id in selectedIds) selectedIds - d.id else selectedIds + d.id
                                                } else {
                                                    longPressedDetail = d
                                                }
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

    DetailFilterSheet(
        show = showFilterSheet,
        initial = filterCriteria,
        accounts = accounts,
        smallCategories = smallCategories,
        tags = tags,
        shops = shops,
        onApply = { filterCriteria = it },
        onDismiss = { showFilterSheet = false },
    )

    BookPickerSheet(
        show = showMoveBookSheet,
        books = books,
        currentBookId = currentBook?.id ?: 1L,
        title = tr("detail.list.move_book_title"),
        onSelect = { target ->
            val ids = selectedIds
            scope.launch {
                val result = runCatching { detailRepository.moveDetailsToBook(ids, target.id) }.getOrNull()
                selectionMode = false
                selectedIds = emptySet()
                if (result == null) {
                    onShowNotice(tr("common.moved"))
                } else if (result.failed > 0) {
                    onShowNotice(tr("detail.list.move_book_partial", result.moved, result.failed))
                } else {
                    onShowNotice(tr("detail.list.move_book_success", result.moved))
                }
            }
        },
        onDismiss = { showMoveBookSheet = false },
    )

    AppConfirmDialog(
        show = showDeleteConfirm,
        title = tr("detail.list.delete_confirm_title"),
        summary = tr("detail.list.delete_confirm_message", selectedIds.size),
        confirmText = tr("common.delete"),
        destructive = true,
        onConfirm = {
            showDeleteConfirm = false
            val ids = selectedIds
            scope.launch {
                detailRepository.softDeleteDetails(ids)
                selectionMode = false
                selectedIds = emptySet()
                onShowNotice(tr("common.deleted_count", ids.size))
            }
        },
        onDismissRequest = { showDeleteConfirm = false },
    )

    AppConfirmDialog(
        show = showMergeConfirm,
        title = tr("detail.list.merge_confirm_title"),
        summary = tr("detail.list.merge_confirm_message", (selectedIds.size - 1).coerceAtLeast(0)),
        confirmText = tr("detail.list.action_merge"),
        onConfirm = {
            showMergeConfirm = false
            val ids = selectedIds
            scope.launch {
                val ok = detailRepository.mergeDetails(ids)
                onShowNotice(tr(if (ok) "detail.list.merge_done" else "detail.list.merge_incompatible"))
                if (ok) {
                    selectionMode = false
                    selectedIds = emptySet()
                }
            }
        },
        onDismissRequest = { showMergeConfirm = false },
    )

    AppDialog(
        show = showLinkDialog,
        title = tr("detail.link.create_dialog_title"),
        summary = tr("detail.link.create_dialog_summary", selectedIds.size),
        onDismissRequest = { showLinkDialog = false },
    ) {
        SheetTextField(
            state = linkNameState,
            label = tr("detail.link.create_name_hint"),
            useLabelAsPlaceholder = true,
            lineLimits = TextFieldLineLimits.SingleLine,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))
        DialogActionRow(
            onDismiss = { showLinkDialog = false },
            onConfirm = {
                val ids = selectedIds
                val name = linkNameState.text.toString().trim().ifBlank { tr("detail.link.title") }
                showLinkDialog = false
                scope.launch {
                    val newLinkId = detailRepository.linkDetails(ids, name)
                    if (newLinkId != null) {
                        selectionMode = false
                        selectedIds = emptySet()
                        onShowNotice(tr("detail.list.link_done"))
                        onOpenLink(newLinkId, null)
                    } else {
                        onShowNotice(tr("detail.list.link_failed"))
                    }
                }
            },
        )
    }

    BatchEditSheet(
        show = showBatchEditSheet,
        count = selectedIds.size,
        accounts = accounts.filter { it.isDeleted == 0 },
        tags = tags.filter { it.isDeleted == 0 },
        shops = shops.filter { it.isDeleted == 0 },
        onApply = { accountId, tagId, clearTag, shopId, clearShop, remark, isNotInclude ->
            val ids = selectedIds
            showBatchEditSheet = false
            scope.launch {
                val n = detailRepository.batchUpdateDetails(
                    ids = ids,
                    accountId = accountId,
                    tagId = tagId,
                    clearTag = clearTag,
                    shopId = shopId,
                    clearShop = clearShop,
                    remark = remark,
                    isNotInclude = isNotInclude,
                )
                selectionMode = false
                selectedIds = emptySet()
                onShowNotice(tr("detail.batch.saved_count", n))
            }
        },
        onDismiss = { showBatchEditSheet = false },
    )

    // Xiaoxing-aligned detail row long-press action BottomSheet
    val activeLongDetail = longPressedDetail ?: lastLongPressedDetail
    AppBottomSheet(
        show = longPressedDetail != null && activeLongDetail != null,
        title = activeLongDetail?.let { d ->
            val title = d.smallTypeName ?: d.bigTypeName ?: tr("detail.type.expense")
            val code = currencies[d.currencyId]?.code ?: baseCode
            "$title · ${Money.format(kotlin.math.abs(d.amountCents), code, hidden = amountsHidden)}"
        } ?: "",
        onDismissRequest = { longPressedDetail = null },
    ) { p ->
        val d = activeLongDetail
        if (d != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        top = p.calculateTopPadding() + 8.dp,
                        bottom = p.calculateBottomPadding() + 20.dp,
                    ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SheetCard(insideMargin = PaddingValues(0.dp)) {
                    BasicComponent(
                        title = tr("detail.long_press.batch"),
                        startAction = { ColoredSymbolBadge(iconSelectAll, SettingsAccents.Blue, sizeDp = 30, iconSizeDp = 16, cornerDp = 8) },
                        onClick = {
                            longPressedDetail = null
                            selectionMode = true
                            selectedIds = setOf(d.id)
                        },
                    )
                    if (d.detailType != 4) {
                        BasicComponent(
                            title = tr("detail.long_press.copy"),
                            startAction = { ColoredSymbolBadge(iconCopy, SettingsAccents.Teal, sizeDp = 30, iconSizeDp = 16, cornerDp = 8) },
                            onClick = {
                                longPressedDetail = null
                                scope.launch {
                                    val newId = detailRepository.duplicateDetail(d.id)
                                    if (newId > 0L) onShowNotice(tr("detail.long_press.copied"))
                                }
                            },
                        )
                    }
                    if (d.detailType == 0 && d.isPre == 0 && (d.amountCents - d.refundAmountCents) > 0L) {
                        BasicComponent(
                            title = tr("detail.long_press.refund"),
                            startAction = { ColoredSymbolBadge(iconRefresh, SettingsAccents.Orange, sizeDp = 30, iconSizeDp = 16, cornerDp = 8) },
                            onClick = {
                                longPressedDetail = null
                                onEditDetail(d.id)
                            },
                        )
                    }
                    if (d.linkId > 0L && d.linkId in validLinkIds) {
                        BasicComponent(
                            title = tr("detail.long_press.unlink"),
                            startAction = { ColoredSymbolBadge(iconLink, SettingsAccents.Purple, sizeDp = 30, iconSizeDp = 16, cornerDp = 8) },
                            onClick = {
                                longPressedDetail = null
                                scope.launch {
                                    detailRepository.unlinkDetails(setOf(d.id))
                                    onShowNotice(tr("detail.long_press.unlinked"))
                                }
                            },
                        )
                    }
                    if (d.detailType != 4 && d.bx != 2) {
                        BasicComponent(
                            title = tr("detail.long_press.edit"),
                            startAction = { ColoredSymbolBadge(iconEdit, SettingsAccents.Green, sizeDp = 30, iconSizeDp = 16, cornerDp = 8) },
                            onClick = {
                                longPressedDetail = null
                                onEditDetail(d.id)
                            },
                        )
                    }
                    BasicComponent(
                        title = tr("detail.long_press.delete"),
                        startAction = { ColoredSymbolBadge(iconDelete, SettingsAccents.Red, sizeDp = 30, iconSizeDp = 16, cornerDp = 8) },
                        onClick = {
                            longPressedDetail = null
                            pendingSingleDelete = d
                        },
                    )
                }
            }
        }
    }

    val sheetWeekStartMs = remember(todayDate, zone) { todayDate.atStartOfDay(zone).toInstant().toEpochMilli() }
    val sheetPeriodMode = when {
        !drillTitle.isNullOrEmpty() || fixedRange != null -> ChartPeriodMode.MONTH
        viewMode == 0 && customRange == null -> ChartPeriodMode.MONTH
        viewMode == 1 && customRange == null -> ChartPeriodMode.YEAR
        customRange != null && customRange == DatePeriods.weekRange(sheetWeekStartMs, 1, zone) -> ChartPeriodMode.WEEK
        else -> ChartPeriodMode.ALL
    }
    ChartPeriodPickerSheet(
        show = showPeriodSheet,
        periodMode = sheetPeriodMode,
        anchorDate = anchorDate,
        customRange = customRange,
        today = todayDate,
        zone = zone,
        title = tr("detail.list.custom_title"),
        hidePeriodTabs = true,
        onSelectMonth = { year, month ->
            customRange = null
            anchorDate = if (year == todayDate.year && month == todayDate.monthValue) {
                todayDate
            } else {
                LocalDate.of(year, month, DatePeriods.clampMonthStart(monthStart))
            }
            viewMode = 0
        },
        onSelectYear = { year ->
            customRange = null
            anchorDate = if (year == todayDate.year) {
                todayDate
            } else {
                LocalDate.of(year, 1, DatePeriods.clampMonthStart(monthStart))
            }
            viewMode = 1
        },
        onSelectWeek = {
            customRange = DatePeriods.weekRange(sheetWeekStartMs, 1, zone)
            viewMode = 2
        },
        onSelectAll = {
            customRange = PeriodRange(0L, Long.MAX_VALUE)
            viewMode = 2
        },
        onSelectCustomRange = { range ->
            customRange = range
            viewMode = 2
        },
        onDismiss = { showPeriodSheet = false },
    )

    AppBottomSheet(
        show = showMoreBatchSheet,
        title = tr("detail.batch.more_title"),
        onDismissRequest = { showMoreBatchSheet = false },
    ) { sheetPadding ->
        val canCombine = selectedIds.size >= 2
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = sheetPadding.calculateTopPadding() + 8.dp,
                    bottom = sheetPadding.calculateBottomPadding() + 20.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SheetCard(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(0.dp)) {
                BasicComponent(
                    title = tr("detail.batch.short_merge"),
                    summary = if (canCombine) null else tr("detail.batch.need_two_items"),
                    enabled = canCombine,
                    startAction = {
                        Icon(
                            imageVector = iconMoveBook,
                            contentDescription = null,
                            tint = if (canCombine) MiuixTheme.colorScheme.onSurface else MiuixTheme.colorScheme.disabledOnSecondaryVariant,
                        )
                    },
                    onClick = {
                        showMoreBatchSheet = false
                        showMergeConfirm = true
                    },
                )
                BasicComponent(
                    title = tr("detail.batch.short_link"),
                    summary = if (canCombine) null else tr("detail.batch.need_two_items"),
                    enabled = canCombine,
                    startAction = {
                        Icon(
                            imageVector = iconLink,
                            contentDescription = null,
                            tint = if (canCombine) MiuixTheme.colorScheme.onSurface else MiuixTheme.colorScheme.disabledOnSecondaryVariant,
                        )
                    },
                    onClick = {
                        showMoreBatchSheet = false
                        linkNameState.setTextAndPlaceCursorAtEnd(tr("detail.link.title"))
                        showLinkDialog = true
                    },
                )
                BasicComponent(
                    title = tr("detail.batch.short_reconcile"),
                    summary = tr("detail.batch.reconcile_sub"),
                    enabled = selectedIds.isNotEmpty(),
                    startAction = {
                        Icon(
                            imageVector = iconReconcile,
                            contentDescription = null,
                            tint = MiuixTheme.colorScheme.onSurface,
                        )
                    },
                    onClick = {
                        val ids = selectedIds
                        showMoreBatchSheet = false
                        scope.launch {
                            val count = detailRepository.toggleReconciled(ids)
                            onShowNotice(tr("detail.list.reconcile_done", count))
                            selectionMode = false
                            selectedIds = emptySet()
                        }
                    },
                )
            }
        }
    }

    AppConfirmDialog(
        show = pendingSingleDelete != null,
        title = tr("detail.list.delete_title"),
        summary = tr("detail.list.delete_summary", 1),
        confirmText = tr("common.delete"),
        destructive = true,
        onConfirm = {
            val target = pendingSingleDelete
            pendingSingleDelete = null
            if (target != null) {
                scope.launch {
                    detailRepository.softDeleteDetails(setOf(target.id))
                    onShowNotice(tr("detail.list.deleted_count", 1))
                }
            }
        },
        onDismissRequest = { pendingSingleDelete = null },
    )
}

@Composable
internal fun BatchEditSheet(
    show: Boolean,
    count: Int,
    accounts: List<AccountEntity>,
    tags: List<TagEntity>,
    shops: List<ShopEntity>,
    onApply: (
        accountId: Long?,
        tagId: Long?,
        clearTag: Boolean,
        shopId: Long?,
        clearShop: Boolean,
        remark: String?,
        isNotInclude: Int?,
    ) -> Unit,
    onDismiss: () -> Unit,
) {
    var pickedAccountIdx by remember(show) { mutableIntStateOf(0) } // 0 = no change
    var pickedTagIdx by remember(show) { mutableIntStateOf(0) } // 0 = no change, 1 = clear, 2+ = tag
    var pickedShopIdx by remember(show) { mutableIntStateOf(0) } // 0 = no change, 1 = clear, 2+ = shop
    var pickedIncludeIdx by remember(show) { mutableIntStateOf(0) } // 0 = keep, 1 = not include, 2 = include
    val remarkState = rememberTextFieldState()
    LaunchedEffect(show) {
        if (show) remarkState.setTextAndPlaceCursorAtEnd("")
    }

    val accountItems = remember(accounts, com.kelsuita.starroad.data.Languages.current) { listOf(tr("detail.batch.no_change")) + accounts.map { it.name } }
    val tagItems = remember(tags, com.kelsuita.starroad.data.Languages.current) { listOf(tr("detail.batch.no_change"), tr("detail.batch.clear")) + tags.map { it.name } }
    val shopItems = remember(shops, com.kelsuita.starroad.data.Languages.current) { listOf(tr("detail.batch.no_change"), tr("detail.batch.clear")) + shops.map { it.name } }
    val includeItems = listOf(
        tr("detail.batch.not_include_keep"),
        tr("detail.batch.not_include_yes"),
        tr("detail.batch.not_include_no"),
    )

    AppBottomSheet(
        show = show,
        title = tr("detail.batch.title", count),
        onDismissRequest = onDismiss,
    ) { p ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .sheetMaxHeight(0.75f)
                .verticalScroll(rememberScrollState())
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = p.calculateTopPadding() + 8.dp,
                    bottom = p.calculateBottomPadding() + 20.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SheetCard(insideMargin = PaddingValues(0.dp)) {
                AppDropdownPreference(
                    title = tr("detail.create.account"),
                    items = accountItems,
                    selectedIndex = pickedAccountIdx.coerceIn(0, accountItems.lastIndex),
                    onSelectedIndexChange = { pickedAccountIdx = it },
                )
                AppDropdownPreference(
                    title = tr("detail.create.tag"),
                    items = tagItems,
                    selectedIndex = pickedTagIdx.coerceIn(0, tagItems.lastIndex),
                    onSelectedIndexChange = { pickedTagIdx = it },
                )
                AppDropdownPreference(
                    title = tr("detail.create.shop"),
                    items = shopItems,
                    selectedIndex = pickedShopIdx.coerceIn(0, shopItems.lastIndex),
                    onSelectedIndexChange = { pickedShopIdx = it },
                )
                AppDropdownPreference(
                    title = tr("detail.create.not_include"),
                    items = includeItems,
                    selectedIndex = pickedIncludeIdx.coerceIn(0, includeItems.lastIndex),
                    onSelectedIndexChange = { pickedIncludeIdx = it },
                )
            }
            SheetTextField(
                state = remarkState,
                label = tr("detail.batch.remark_hint"),
                useLabelAsPlaceholder = true,
                lineLimits = TextFieldLineLimits.SingleLine,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = {
                    val accountId = if (pickedAccountIdx > 0) accounts.getOrNull(pickedAccountIdx - 1)?.id else null
                    val clearTag = pickedTagIdx == 1
                    val tagId = if (pickedTagIdx >= 2) tags.getOrNull(pickedTagIdx - 2)?.id else null
                    val clearShop = pickedShopIdx == 1
                    val shopId = if (pickedShopIdx >= 2) shops.getOrNull(pickedShopIdx - 2)?.id else null
                    val remark = remarkState.text.toString().takeIf { it.isNotBlank() }
                    val isNotInclude = when (pickedIncludeIdx) {
                        1 -> 1
                        2 -> 0
                        else -> null
                    }
                    onApply(accountId, tagId, clearTag, shopId, clearShop, remark, isNotInclude)
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColorsPrimary(),
            ) {
                Text(tr("common.save"), color = MiuixTheme.colorScheme.onPrimary)
            }
        }
    }
}

private fun detailCustomRangeLabel(range: PeriodRange?, today: LocalDate, zone: ZoneId): String {
    if (range == null) return tr("detail.list.mode_custom")
    if (range.startMs == 0L && range.endMs == Long.MAX_VALUE) return tr("chart.period.all")
    fun dayRangeOf(start: LocalDate, endExclusive: LocalDate): PeriodRange = PeriodRange(
        start.atStartOfDay(zone).toInstant().toEpochMilli(),
        endExclusive.atStartOfDay(zone).toInstant().toEpochMilli(),
    )
    val todayMs = today.atStartOfDay(zone).toInstant().toEpochMilli()
    if (range == dayRangeOf(today, today.plusDays(1))) return tr("chart.period.today")
    if (range == DatePeriods.weekRange(todayMs, 1, zone)) return tr("chart.period.this_week")
    for (days in longArrayOf(7L, 30L, 90L, 180L, 365L)) {
        if (range == dayRangeOf(today.minusDays(days - 1L), today.plusDays(1))) {
            return when (days) {
                7L -> tr("chart.period.last_7")
                30L -> tr("chart.period.last_30")
                90L -> tr("chart.period.last_90")
                180L -> tr("chart.period.last_180")
                else -> tr("chart.period.last_365")
            }
        }
    }
    val startDate = Instant.ofEpochMilli(range.startMs).atZone(zone).toLocalDate()
    val endDate = Instant.ofEpochMilli(range.endMs - 1L).atZone(zone).toLocalDate()
    val fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.ROOT)
    return if (startDate == endDate) startDate.format(fmt) else "${startDate.format(fmt)} ~ ${endDate.format(fmt)}"
}

@Composable
private fun SummaryCell(label: String, value: String, color: Color, modifier: Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MiuixTheme.textStyles.footnote1, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
        Text(value, style = MiuixTheme.textStyles.body1.copy(fontWeight = FontWeight.SemiBold), color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private val detailRowJson = Json { ignoreUnknownKeys = true }

private fun parseDetailMemberNames(raw: String?, memberNames: Map<Long, String>): List<String> {
    if (raw.isNullOrBlank() || memberNames.isEmpty()) return emptyList()
    return runCatching {
        val el = detailRowJson.parseToJsonElement(raw)
        val arr = when (el) {
            is JsonArray -> el
            is JsonObject -> el["data"] as? JsonArray
            else -> null
        } ?: return emptyList()
        arr.mapNotNull { item ->
            val obj = item as? JsonObject ?: return@mapNotNull null
            val id = (obj["memberId"] as? JsonPrimitive)?.longOrNull ?: return@mapNotNull null
            memberNames[id]?.takeIf { it.isNotBlank() }
        }.distinct()
    }.getOrDefault(emptyList())
}

private fun parseDetailImagePaths(raw: String?): List<String> {
    if (raw.isNullOrBlank()) return emptyList()
    return com.kelsuita.starroad.domain.DetailImageCodec.parse(raw).take(4)
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
internal fun DetailListRow(
    detail: DetailEntity,
    accountName: String?,
    account2Name: String? = null,
    accountRightText: String? = null,
    bookPrefix: String? = null,
    memberNames: Map<Long, String> = emptyMap(),
    currencyCode: String,
    amountsHidden: Boolean,
    dataDisplay: DataDisplayConfig = DataDisplayConfig(),
    isLinked: Boolean = false,
    showUnreconciledDot: Boolean = false,
    showDateInRow: Boolean = false,
    selectionMode: Boolean = false,
    selected: Boolean = false,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
) {
    val style = dataDisplay.detailStyle
    val timeOnlyFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val dateTimeFmt = remember { SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()) }
    val borrowFmt = remember { SimpleDateFormat("MM-dd", Locale.getDefault()) }
    val todayLabel = tr("common.today")
    val yesterdayLabel = tr("common.yesterday")
    val rowTimeText = remember(detail.timeMs, showDateInRow, dataDisplay.shortDate, todayLabel, yesterdayLabel) {
        if (detail.timeMs <= 0L) {
            ""
        } else if (!showDateInRow) {
            timeOnlyFmt.format(Date(detail.timeMs))
        } else if (dataDisplay.shortDate) {
            val z = ZoneId.systemDefault()
            val dDate = Instant.ofEpochMilli(detail.timeMs).atZone(z).toLocalDate()
            val today = LocalDate.now(z)
            when (dDate) {
                today -> "$todayLabel ${timeOnlyFmt.format(Date(detail.timeMs))}"
                today.minusDays(1) -> "$yesterdayLabel ${timeOnlyFmt.format(Date(detail.timeMs))}"
                else -> dateTimeFmt.format(Date(detail.timeMs))
            }
        } else {
            dateTimeFmt.format(Date(detail.timeMs))
        }
    }
    val isExpense = detail.detailType == 0
    val isIncome = detail.detailType == 1
    // Mirrors Xiaoxing TypeIconUtil.i() & DetailEntity.q():
    // Only bx == 0 && isNotInclude == 0 uses vivid category/amount colors; otherwise muted neutral gray.
    val isMuted = detail.bx != 0 || detail.isNotInclude != 0
    val amountColor = when {
        isMuted -> MiuixTheme.colorScheme.onSurfaceVariantSummary
        isExpense -> expenseColor()
        isIncome -> incomeColor()
        else -> MiuixTheme.colorScheme.onSurface
    }
    val baseTitle = detail.smallTypeName?.takeIf { it.isNotBlank() }
        ?: detail.bigTypeName?.takeIf { it.isNotBlank() }
        ?: when (detail.detailType) {
            0 -> tr("detail.type.expense")
            1 -> tr("detail.type.income")
            2 -> tr("detail.type.transfer")
            3 -> tr("detail.type.borrow")
            else -> tr("detail.type.system")
        }
    val catTitle = if (style.showBigCategory && !detail.bigTypeName.isNullOrBlank() && detail.bigTypeName != baseTitle) {
        "${detail.bigTypeName} - $baseTitle"
    } else {
        baseTitle
    }
    val title = if (!bookPrefix.isNullOrBlank()) "[$bookPrefix] $catTitle" else catTitle
    val remarkText = detail.remark?.takeIf { style.showRemark && it.isNotBlank() }
    val resolvedMembers = remember(detail.memberAmount, memberNames, style.showMember) {
        if (style.showMember) parseDetailMemberNames(detail.memberAmount, memberNames) else emptyList()
    }
    val imagePaths = remember(detail.img) { parseDetailImagePaths(detail.img) }
    val tagList = remember(detail.tagName, style.showTag) {
        if (!style.showTag || detail.tagName.isNullOrBlank()) emptyList()
        else detail.tagName.split(",", "、").map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    }

    // Line 2 left: time · member · shop [· inline remark when !remarkSingleLine] (Xiaoxing tv_date)
    val leftMeta = buildList {
        if (dataDisplay.showRecordTime && rowTimeText.isNotEmpty()) add(rowTimeText)
        if (resolvedMembers.isNotEmpty()) add(resolvedMembers.joinToString("、"))
        if (style.showShop && !detail.shopName.isNullOrBlank()) add(detail.shopName)
        if (!style.remarkSingleLine && remarkText != null) add(remarkText)
    }.joinToString(" · ")

    // Line 2 right: account name / transfer "A → B" / custom right label (Xiaoxing tv_account)
    val rightAccount = when {
        !style.showAccount -> null
        !accountRightText.isNullOrBlank() -> accountRightText
        detail.detailType == 2 && !accountName.isNullOrBlank() && !account2Name.isNullOrBlank() ->
            "$accountName → $account2Name"
        !accountName.isNullOrBlank() -> accountName
        else -> null
    }

    val badgeColor = when (detail.detailType) {
        0 -> expenseColor()
        1 -> incomeColor()
        2 -> SettingsAccents.Blue
        3 -> SettingsAccents.Orange
        else -> SettingsAccents.Gray
    }
    val sign = when {
        isExpense -> "-"
        isIncome -> "+"
        else -> ""
    }
    val hasRefund = detail.detailType in 0..1 && detail.refundAmountCents > 0L
    val showRefundPill = isExpense && hasRefund
    val hasPreferential = isExpense && detail.preferentialAmountCents > 0L
    val netCents = if (hasRefund) {
        (abs(detail.amountCents) - detail.refundAmountCents).coerceAtLeast(0L)
    } else {
        abs(detail.amountCents)
    }
    val rawCents = abs(detail.amountCents) + if (hasPreferential) detail.preferentialAmountCents else 0L
    val showRawStrikethrough = !amountsHidden && (hasPreferential || hasRefund) && rawCents > netCents
    val amtText = if (amountsHidden) {
        Money.MASKED
    } else {
        sign + Money.format(
            netCents,
            currencyCode = currencyCode,
            grouping = style.useThousandSeparator,
        )
    }
    val rawAmtText = if (showRawStrikethrough) {
        Money.format(
            rawCents,
            currencyCode = currencyCode,
            showSymbol = false,
            grouping = style.useThousandSeparator,
        )
    } else {
        null
    }

    val showCycleIcon = detail.source == 3
    val showImageMaskIcon = imagePaths.isNotEmpty() && !style.showImage
    val hasBorrowDue = detail.detailType == 3 && detail.borrowDateMs > 0L
    val hasMetaLabels = (!style.tagBesideCategory && tagList.isNotEmpty()) ||
        hasBorrowDue ||
        detail.bx == 1 ||
        detail.bx == 2 ||
        showRefundPill ||
        detail.isNotInclude != 0 ||
        detail.isReimbursement != 0

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = if (style.iconCenterVertical) Alignment.CenterVertically else Alignment.Top,
    ) {
        // Left icon / checkbox slot (matches Xiaoxing 36dp icon + 12dp gap)
        Box(
            modifier = Modifier.size(36.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (selectionMode) {
                Checkbox(
                    checked = selected,
                    onCheckedChange = { onClick() },
                )
            } else {
                ColoredSymbolBadge(
                    icon = CategoryIcons.resolve(null, detail.smallTypeName, detail.bigTypeName, detail.detailType),
                    color = if (isMuted) MiuixTheme.colorScheme.surfaceContainerHigh else badgeColor,
                    tint = if (isMuted) MiuixTheme.colorScheme.onSurfaceVariantSummary else Color.White,
                    sizeDp = 36,
                    iconSizeDp = 19,
                    cornerDp = 10,
                )
                if (showUnreconciledDot) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(MiuixTheme.colorScheme.error),
                    )
                }
            }
        }

        Spacer(Modifier.width(12.dp))

        // Right content column (Lines 1..5 aligned with title start)
        Column(modifier = Modifier.weight(1f)) {
            // Line 1: Title + preferential pill + cycle/image/link icons + raw strikethrough + net amount
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = title,
                        style = MiuixTheme.textStyles.body1.copy(fontWeight = FontWeight.Medium),
                        color = MiuixTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (style.tagBesideCategory) {
                        tagList.forEach { tag ->
                            DetailMetaPill(
                                text = "#$tag",
                                color = MiuixTheme.colorScheme.primary,
                            )
                        }
                    }
                    if (hasPreferential) {
                        DetailMetaPill(
                            text = tr(
                                "detail.list.pill_discount",
                                Money.format(detail.preferentialAmountCents, currencyCode, showSymbol = false, hidden = amountsHidden),
                            ),
                            color = incomeColor(),
                        )
                    }
                    if (showCycleIcon) {
                        Icon(
                            imageVector = iconCycle,
                            contentDescription = null,
                            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                    if (showImageMaskIcon) {
                        Icon(
                            imageVector = iconImage,
                            contentDescription = null,
                            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                    if (isLinked) {
                        Icon(
                            imageVector = iconLink,
                            contentDescription = null,
                            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    if (rawAmtText != null) {
                        Text(
                            text = rawAmtText,
                            style = MiuixTheme.textStyles.footnote1.copy(
                                textDecoration = TextDecoration.LineThrough,
                            ),
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            maxLines = 1,
                        )
                    }
                    Text(
                        text = amtText,
                        style = MiuixTheme.textStyles.body1.copy(fontWeight = FontWeight.Medium),
                        color = amountColor,
                        maxLines = 1,
                    )
                }
            }

            // Line 2: Left (time · member · shop [· remark]) + Right (account name)
            if (leftMeta.isNotEmpty() || !rightAccount.isNullOrBlank()) {
                Spacer(Modifier.height(3.dp))
                DetailMetaAccountRow(
                    leftText = leftMeta,
                    rightText = rightAccount.orEmpty(),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // Line 3: Dedicated remark line (only when remarkSingleLine == true)
            if (style.remarkSingleLine && remarkText != null) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = remarkText,
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // Line 4: Tags (#tag), borrow due date, reimburse, refund, not-include pills (Xiaoxing tv_tag / tv_bx / tv_refund / tv_include)
            if (hasMetaLabels) {
                Spacer(Modifier.height(5.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (hasBorrowDue) {
                        DetailMetaPill(
                            text = tr("detail.list.borrow_due", borrowFmt.format(Date(detail.borrowDateMs))),
                            color = SettingsAccents.Orange,
                        )
                    }
                    if (!style.tagBesideCategory) {
                        tagList.forEach { tag ->
                            DetailMetaPill(
                                text = "#$tag",
                                color = MiuixTheme.colorScheme.primary,
                            )
                        }
                    }
                    if (detail.bx == 1 || detail.bx == 2) {
                        ReimbursementStatusBadge(bx = detail.bx)
                    }
                    if (showRefundPill) {
                        DetailMetaPill(
                            text = tr(
                                "detail.list.pill_refunded",
                                Money.format(detail.refundAmountCents, currencyCode, showSymbol = false, hidden = amountsHidden),
                            ),
                            color = incomeColor(),
                        )
                    }
                    if (detail.isNotInclude != 0 || detail.isReimbursement != 0) {
                        val includeText = when {
                            detail.isNotInclude != 0 && detail.isReimbursement != 0 ->
                                tr("detail.list.pill_not_include_budget")
                            detail.isNotInclude != 0 -> tr("detail.list.pill_not_include")
                            else -> tr("detail.list.pill_not_budget")
                        }
                        DetailMetaPill(
                            text = includeText,
                            color = MiuixTheme.colorScheme.primary,
                        )
                    }
                }
            }

            // Line 5: Inline bill photo thumbnails (up to 4, async downsampled decode)
            if (style.showImage && imagePaths.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                DetailRowImageThumbnails(paths = imagePaths)
            }
        }
    }
}

@Composable
private fun DetailRowImageThumbnails(paths: List<String>) {
    val context = LocalContext.current
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        paths.take(4).forEach { rel ->
            val bitmap by produceState<ImageBitmap?>(initialValue = null, rel) {
                value = withContext(Dispatchers.IO) {
                    val file = if (rel.startsWith("/")) File(rel) else File(context.filesDir, rel)
                    if (!file.isFile) return@withContext null
                    runCatching {
                        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        BitmapFactory.decodeFile(file.absolutePath, bounds)
                        var sample = 1
                        while (maxOf(bounds.outWidth / sample, bounds.outHeight / sample) > 160) {
                            sample *= 2
                        }
                        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                        BitmapFactory.decodeFile(file.absolutePath, opts)?.asImageBitmap()
                    }.getOrNull()
                }
            }
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .squircleClip(8.dp)
                    .background(MiuixTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center,
            ) {
                val bmp = bitmap
                if (bmp != null) {
                    Image(
                        bitmap = bmp,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        imageVector = iconImage,
                        contentDescription = null,
                        tint = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.5f),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailMetaAccountRow(
    leftText: String,
    rightText: String,
    modifier: Modifier = Modifier,
) {
    if (rightText.isEmpty()) {
        Text(
            text = leftText,
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = modifier,
        )
        return
    }
    if (leftText.isEmpty()) {
        Box(modifier = modifier, contentAlignment = Alignment.CenterEnd) {
            Text(
                text = rightText,
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        return
    }
    Layout(
        modifier = modifier,
        content = {
            Text(
                text = leftText,
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = rightText,
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
    ) { measurables, constraints ->
        val totalWidth = constraints.maxWidth
        val gapPx = 8.dp.roundToPx()
        val usableWidth = (totalWidth - gapPx).coerceAtLeast(0)
        val leftMeasurable = measurables[0]
        val rightMeasurable = measurables[1]
        val leftIdeal = leftMeasurable.maxIntrinsicWidth(constraints.maxHeight)
        val rightIdeal = rightMeasurable.maxIntrinsicWidth(constraints.maxHeight)

        val (leftMaxW, rightMaxW) = if (leftIdeal + rightIdeal <= usableWidth) {
            leftIdeal to rightIdeal
        } else {
            // Preserve the leading time/meta (up to 42% of row width) so long transfer account
            // pairs never squeeze out the timestamp, while giving remaining width to the account.
            val leftGuaranteed = minOf(leftIdeal, (usableWidth * 0.42f).toInt())
            val rightBudget = (usableWidth - leftGuaranteed).coerceAtLeast(0)
            val rightActual = minOf(rightIdeal, rightBudget)
            val leftActual = (usableWidth - rightActual).coerceAtLeast(0)
            leftActual to rightActual
        }

        val leftPlaceable = leftMeasurable.measure(
            constraints.copy(minWidth = 0, maxWidth = leftMaxW.coerceAtMost(totalWidth)),
        )
        val rightPlaceable = rightMeasurable.measure(
            constraints.copy(minWidth = 0, maxWidth = rightMaxW.coerceAtMost(totalWidth)),
        )
        val height = maxOf(leftPlaceable.height, rightPlaceable.height)
        layout(totalWidth, height) {
            leftPlaceable.placeRelative(0, (height - leftPlaceable.height) / 2)
            rightPlaceable.placeRelative(
                x = (totalWidth - rightPlaceable.width).coerceAtLeast(leftPlaceable.width + gapPx),
                y = (height - rightPlaceable.height) / 2,
            )
        }
    }
}

@Composable
private fun DetailMetaPill(
    text: String,
    color: Color,
) {
    Box(
        modifier = Modifier
            .squircleClip(5.dp)
            .background(color.copy(alpha = 0.13f))
            .padding(horizontal = 5.dp, vertical = 1.dp),
    ) {
        Text(
            text = text,
            style = MiuixTheme.textStyles.footnote2.copy(
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
            ),
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun ReimbursementStatusBadge(bx: Int) {
    val isPending = bx == 1
    val accent = if (isPending) SettingsAccents.Orange else SettingsAccents.Green
    Box(
        modifier = Modifier
            .squircleClip(5.dp)
            .background(accent.copy(alpha = 0.13f))
            .padding(horizontal = 5.dp, vertical = 1.dp),
    ) {
        Text(
            text = tr(if (isPending) "reimburse.tab_pending" else "reimburse.tab_completed"),
            style = MiuixTheme.textStyles.footnote2.copy(
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
            ),
            color = accent,
            maxLines = 1,
        )
    }
}
