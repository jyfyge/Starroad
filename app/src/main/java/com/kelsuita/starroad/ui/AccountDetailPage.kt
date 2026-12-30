package com.kelsuita.starroad.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.kelsuita.starroad.InterceptBack
import com.kelsuita.starroad.data.AccountBalanceAlertConfig
import com.kelsuita.starroad.data.AccountExtrasStore
import com.kelsuita.starroad.data.CreditAnnualFeeConfig
import com.kelsuita.starroad.data.DataDisplayConfig
import com.kelsuita.starroad.data.Languages
import com.kelsuita.starroad.data.db.AccountEntity
import com.kelsuita.starroad.data.db.AccountGroupEntity
import com.kelsuita.starroad.data.db.BookEntity
import com.kelsuita.starroad.data.db.CurrencyEntity
import com.kelsuita.starroad.data.db.CyclePlanEntity
import com.kelsuita.starroad.data.db.DetailEntity
import com.kelsuita.starroad.data.db.MemberEntity
import com.kelsuita.starroad.data.db.ShopEntity
import com.kelsuita.starroad.data.db.TagEntity
import com.kelsuita.starroad.data.repo.DetailRepository
import com.kelsuita.starroad.data.repo.MasterDataRepository
import com.kelsuita.starroad.data.tr
import com.kelsuita.starroad.domain.AccountLinkRules
import com.kelsuita.starroad.domain.CycleEngine
import com.kelsuita.starroad.domain.DatePeriods
import com.kelsuita.starroad.domain.DetailFilterEngine
import com.kelsuita.starroad.domain.Money
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Calendar
import java.util.Date
import java.util.Locale
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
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
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassIconDropdownMenu
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.glass.glassPopupAnchor
import top.yukonga.miuix.kmp.glass.glassPopupAnchorContent
import top.yukonga.miuix.kmp.glass.rememberGlassPopupAnchor
import top.yukonga.miuix.kmp.menu.OverlayIconDropdownMenu
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun AccountDetailPage(
    account: AccountEntity?,
    accountGroups: List<AccountGroupEntity> = emptyList(),
    allAccounts: List<AccountEntity> = emptyList(),
    balances: Map<Long, Long> = emptyMap(),
    reconciledIds: Set<Long> = emptySet(),
    allDetails: List<DetailEntity>,
    books: List<BookEntity> = emptyList(),
    tags: List<TagEntity> = emptyList(),
    shops: List<ShopEntity> = emptyList(),
    members: List<MemberEntity> = emptyList(),
    currencies: Map<Int, CurrencyEntity>,
    cyclePlans: List<CyclePlanEntity> = emptyList(),
    validLinkIds: Set<Long> = emptySet(),
    linkPriorityView: Boolean = true,
    dataDisplay: DataDisplayConfig = DataDisplayConfig(),
    balanceCents: Long,
    currentBookId: Long,
    monthStart: Int,
    amountsHidden: Boolean,
    masterRepo: MasterDataRepository,
    detailRepository: DetailRepository? = null,
    onBack: () -> Unit,
    onEditAccount: (Long) -> Unit,
    onOpenSearch: (Long) -> Unit = {},
    onOpenInstallments: (Long) -> Unit = {},
    onCreateInstallment: () -> Unit = {},
    onQuickRecord: (detailType: Int, accountId: Long?, account2Id: Long?, smallTypeName: String?) -> Unit = { _, _, _, _ -> },
    onEditDetail: (Long) -> Unit,
    onOpenLink: (Long, Long?) -> Unit = { _, _ -> },
    onAddRecord: (Long) -> Unit,
    onShowNotice: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val pageBackground = MiuixTheme.colorScheme.surface
    val blurActive = LocalBlurActive.current
    val pageBackdrop = rememberLayerBackdrop(backgroundColor = pageBackground)
    val contentBackdrop = rememberLayerBackdrop(backgroundColor = pageBackground)
    val moreAnchor = rememberGlassPopupAnchor()
    var showMoreMenu by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val scrollBehavior = MiuixScrollBehavior()
    val isScrolled by remember(listState, scrollBehavior) {
        derivedStateOf { listState.canScrollBackward || scrollBehavior.state.overscrollOffset < -1f }
    }

    val context = LocalContext.current
    var showAdjustDialog by remember { mutableStateOf(false) }
    val adjustInput = rememberTextFieldState()
    var adjustRecordAsIncomeExpense by remember(account?.id) {
        mutableStateOf(account?.let { AccountExtrasStore.loadBalanceEditRecordDelta(context, it.id) } ?: false)
    }
    var reconcileMode by remember { mutableStateOf(false) }
    var showTrendSheet by remember { mutableStateOf(false) }
    var showAlertSheet by remember { mutableStateOf(false) }
    var showFeeSheet by remember { mutableStateOf(false) }
    var showExpireSheet by remember { mutableStateOf(false) }
    var showExpireDatePicker by remember { mutableStateOf(false) }
    var expireDateDraftMs by remember(account?.id) { mutableLongStateOf(account?.expireDateMs ?: 0L) }
    var expireShowOnlyDraft by remember(account?.id) { mutableStateOf((account?.expireShowOnly ?: 0) != 0) }
    var showRepayMarkDialog by remember { mutableStateOf(false) }
    var repayMarkMs by remember(account?.id) {
        mutableLongStateOf(account?.let { AccountExtrasStore.loadRepayMarkMs(context, it.id) } ?: 0L)
    }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showAmountClipboardDialog by remember { mutableStateOf(false) }
    var creditTipDismissed by remember { mutableStateOf(AccountExtrasStore.isCreditTipDismissed(context)) }
    val expandedGroups = remember { mutableStateMapOf<String, Boolean>() }

    // Long-press action sheet & batch multi-select state (aligned with DetailListPage / Xiaoxing)
    var selectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var longPressedDetail by remember { mutableStateOf<DetailEntity?>(null) }
    var lastLongPressedDetail by remember { mutableStateOf<DetailEntity?>(null) }
    LaunchedEffect(longPressedDetail) {
        if (longPressedDetail != null) lastLongPressedDetail = longPressedDetail
    }
    var pendingSingleDelete by remember { mutableStateOf<DetailEntity?>(null) }
    var showBatchDeleteConfirm by remember { mutableStateOf(false) }
    var showMoveBookSheet by remember { mutableStateOf(false) }
    var showBatchEditSheet by remember { mutableStateOf(false) }
    var showMoreBatchSheet by remember { mutableStateOf(false) }
    var showMergeConfirm by remember { mutableStateOf(false) }
    var showLinkDialog by remember { mutableStateOf(false) }
    val linkNameState = rememberTextFieldState()

    InterceptBack(enabled = selectionMode) {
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

    if (account == null) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            containerColor = pageBackground,
            topBar = {
                StarroadTopAppBar(
                    title = tr("account.detail.title"),
                    glass = blurActive,
                    pageBackground = pageBackground,
                    backdrop = pageBackdrop,
                    isContentScrolled = false,
                    scrollBehavior = scrollBehavior,
                    navigationIcon = {
                        TopBarIconButton(onClick = onBack, icon = iconBack, contentDescription = tr("common.back"))
                    },
                )
            },
        ) { }
        return
    }

    val accCode = currencies[account.currencyId]?.code ?: "CNY"
    val accCurrencyName = currencies[account.currencyId]?.name?.takeIf { it.isNotBlank() } ?: accCode
    val accRate = currencies[account.currencyId]?.rate ?: 1.0
    val relatedDetails = remember(allDetails, account.id) {
        allDetails
            .filter { it.isDeleted == 0 && (it.accountId == account.id || it.account2Id == account.id) }
            .sortedWith(compareByDescending<DetailEntity> { it.timeMs }.thenByDescending { it.id })
    }
    val (totalInflowCents, totalOutflowCents) = remember(relatedDetails, account.id) {
        var inflow = 0L
        var outflow = 0L
        for (d in relatedDetails) {
            if (d.isPre != 0) continue
            if (d.detailType == 4) {
                if (d.source == 5 && d.accountId == account.id) {
                    if (d.accountAmountCents >= 0L) inflow += d.accountAmountCents
                    else outflow += -d.accountAmountCents
                }
                continue
            }
            if (d.accountId == account.id) {
                when (d.detailType) {
                    1 -> inflow += d.accountAmountCents
                    0, 2, 3 -> outflow += d.accountAmountCents
                }
            }
            if (d.detailType in 2..3 && d.account2Id == account.id) {
                inflow += d.accountAmount2Cents
            }
        }
        inflow to outflow
    }
    val installmentRemainCents = remember(account.id, account.type, account.currencyId, cyclePlans, currencies) {
        if (account.type != 2) 0L
        else cyclePlans
            .filter { it.isDeleted == 0 && it.accountId == account.id && CycleEngine.isInstallment(it.cycleType) }
            .sumOf { plan ->
                val raw = CycleEngine.remainingCreditCommitmentCents(plan)
                if (raw <= 0L || plan.currencyId == account.currencyId) raw
                else {
                    val pRate = currencies[plan.currencyId]?.rate?.takeIf { it > 0.0 } ?: 1.0
                    Money.convert(raw, pRate, accRate.takeIf { it > 0.0 } ?: 1.0)
                }
            }
    }
    val creditShare = remember(account, allAccounts, balances) {
        AccountLinkRules.computeCreditShare(account, allAccounts, balances)
    }
    fun accountDeltaCents(d: DetailEntity): Long {
        var delta = 0L
        if (d.accountId == account.id) {
            delta += when (d.detailType) {
                1, 4 -> d.accountAmountCents
                0, 2, 3 -> -d.accountAmountCents
                else -> 0L
            }
        }
        if (d.detailType in 2..3 && d.account2Id == account.id) {
            delta += d.accountAmount2Cents
        }
        return delta
    }
    val monthRange = remember(monthStart) { DatePeriods.monthRange(System.currentTimeMillis(), monthStart) }
    val (monthIncomeAccCents, monthExpenseAccCents) = remember(relatedDetails, monthRange, account.id) {
        var inc = 0L
        var exp = 0L
        for (d in relatedDetails) {
            if (!monthRange.contains(d.timeMs) || d.isPre != 0 || d.isNotInclude != 0) continue
            if (d.detailType == 4 && d.source != 5) continue
            val delta = accountDeltaCents(d)
            if (delta > 0L) inc += delta else if (delta < 0L) exp += -delta
        }
        inc to exp
    }
    val yearMonthGroups = remember(relatedDetails) { DetailFilterEngine.groupByMonth(relatedDetails) }
    val memberNames = remember(members) { members.associate { it.id to it.name } }
    val accountNames = rememberAccountNames(allAccounts)
    val selectedSummary = remember(relatedDetails, selectedIds, account.id) {
        if (selectedIds.isEmpty()) 0L
        else relatedDetails.filter { it.id in selectedIds }.sumOf { d -> accountDeltaCents(d) }
    }
    val batchBarItems = remember(Languages.current) {
        listOf(
            GlassNavigationItem(icon = iconEdit, label = tr("detail.batch.short_edit")),
            GlassNavigationItem(icon = iconBook, label = tr("detail.batch.short_migrate")),
            GlassNavigationItem(icon = iconDelete, label = tr("detail.batch.short_delete")),
            GlassNavigationItem(icon = iconMore, label = tr("common.more")),
        )
    }
    val unreconciledCount = remember(relatedDetails, reconciledIds) { relatedDetails.count { it.id !in reconciledIds } }
    val trendPoints = remember(showTrendSheet, account.id, balanceCents, allDetails, currencies, cyclePlans) {
        if (showTrendSheet) {
            AccountExtrasStore.computeAccountMonthlyTrend(
                accountId = account.id,
                currentBalanceCents = balanceCents,
                allDetails = allDetails,
                months = 12,
                accountCurrencyId = account.currencyId,
                currencies = currencies,
                cyclePlans = cyclePlans,
            )
        } else {
            emptyList()
        }
    }
    var alertConfig by remember(account.id) { mutableStateOf(AccountExtrasStore.loadBalanceAlert(context, account.id)) }
    var feeConfig by remember(account.id) { mutableStateOf(AccountExtrasStore.loadCreditFee(context, account.id)) }
    val (yearSwipeCount, yearSwipeCents) = remember(account.id, account.type, allDetails) {
        if (account.type == 2) AccountExtrasStore.currentYearCreditUsage(account.id, allDetails) else (0 to 0L)
    }
    val alertThresholdState = rememberTextFieldState()
    var alertEnabledDraft by remember { mutableStateOf(false) }
    var alertIsGreater by remember { mutableStateOf(true) }
    val feeAmountState = rememberTextFieldState()
    val feeCountState = rememberTextFieldState()
    val feeSpendState = rememberTextFieldState()
    val expireDayFmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()) }

    fun openAdjustBalanceDialog(prefillCents: Long? = null) {
        val displayInitial = prefillCents ?: if (account.type == 2) -balanceCents else balanceCents
        adjustInput.setTextAndPlaceCursorAtEnd(
            Money.format(displayInitial, showSymbol = false, grouping = false),
        )
        adjustRecordAsIncomeExpense = if (account.type == 7) {
            false
        } else {
            AccountExtrasStore.loadBalanceEditRecordDelta(context, account.id)
        }
        showAdjustDialog = true
    }

    fun dismissCreditTipOnce() {
        if (!creditTipDismissed) {
            AccountExtrasStore.dismissCreditTip(context)
            creditTipDismissed = true
        }
    }

    fun openAlertSheet() {
        dismissCreditTipOnce()
        alertEnabledDraft = alertConfig.enabled
        val existingThreshold = alertConfig.thresholdCents
        val legacyThreshold = existingThreshold ?: alertConfig.maxBalanceCents ?: alertConfig.minBalanceCents
        alertIsGreater = if (existingThreshold != null) {
            alertConfig.isGreater
        } else if (alertConfig.maxBalanceCents != null) {
            true
        } else if (alertConfig.minBalanceCents != null) {
            false
        } else {
            alertConfig.isGreater
        }
        alertThresholdState.setTextAndPlaceCursorAtEnd(
            legacyThreshold?.let { Money.format(it, showSymbol = false, grouping = false) }.orEmpty(),
        )
        showAlertSheet = true
    }

    fun openFeeSheet() {
        dismissCreditTipOnce()
        feeAmountState.setTextAndPlaceCursorAtEnd(
            feeConfig.annualFeeCents.takeIf { it > 0L }?.let { Money.format(it, showSymbol = false, grouping = false) }.orEmpty(),
        )
        feeCountState.setTextAndPlaceCursorAtEnd(
            feeConfig.waiveTargetCount.takeIf { it > 0 }?.toString().orEmpty(),
        )
        feeSpendState.setTextAndPlaceCursorAtEnd(
            feeConfig.waiveTargetAmountCents.takeIf { it > 0L }?.let { Money.format(it, showSymbol = false, grouping = false) }.orEmpty(),
        )
        showFeeSheet = true
    }

    fun openExpireSheet() {
        dismissCreditTipOnce()
        expireDateDraftMs = account.expireDateMs
        expireShowOnlyDraft = account.expireShowOnly != 0
        showExpireSheet = true
    }

    val hasRepayMark = account.repayMark != 0 || repayMarkMs > 0L
    val expireDaysLeft = remember(account.expireDateMs) {
        if (account.expireDateMs <= 0L) null
        else {
            val zone = ZoneId.systemDefault()
            val today = LocalDate.now(zone)
            val target = Instant.ofEpochMilli(account.expireDateMs).atZone(zone).toLocalDate()
            ChronoUnit.DAYS.between(today, target)
        }
    }
    val moreEntries = remember(
        account.id,
        account.type,
        account.isHidden,
        account.hideType,
        account.expireDateMs,
        account.expireShowOnly,
        alertConfig,
        feeConfig,
        reconcileMode,
        hasRepayMark,
        com.kelsuita.starroad.data.Languages.current,
    ) {
        buildList {
            add(
                DropdownEntry(
                    listOf(
                        DropdownItem(
                            text = tr("account.detail.menu.search"),
                            onClick = { onOpenSearch(account.id) },
                        ),
                        DropdownItem(
                            text = if (reconcileMode) tr("account.detail.menu.reconcile_exit") else tr("account.detail.reconcile_mode"),
                            selected = reconcileMode,
                            onClick = { reconcileMode = !reconcileMode },
                        ),
                        DropdownItem(
                            text = tr("account.detail.balance_trend"),
                            onClick = { showTrendSheet = true },
                        ),
                    ),
                ),
            )
            add(
                DropdownEntry(
                    buildList {
                        if (account.type != 7) {
                            add(
                                DropdownItem(
                                    text = tr("account.detail.balance_alert_off"),
                                    onClick = ::openAlertSheet,
                                ),
                            )
                        }
                        add(
                            DropdownItem(
                                text = tr("account.detail.menu.expire"),
                                onClick = ::openExpireSheet,
                            ),
                        )
                        if (account.type == 2) {
                            add(
                                DropdownItem(
                                    text = tr("account.detail.menu.credit_fee"),
                                    onClick = ::openFeeSheet,
                                ),
                            )
                            add(
                                DropdownItem(
                                    text = tr("account.detail.menu.installment"),
                                    onClick = { onOpenInstallments(account.id) },
                                ),
                            )
                            add(
                                DropdownItem(
                                    text = tr("account.detail.menu.repay_mark"),
                                    selected = hasRepayMark,
                                    onClick = { showRepayMarkDialog = true },
                                ),
                            )
                        }
                    },
                ),
            )
            add(
                DropdownEntry(
                    buildList {
                        if (account.hideType == 0) {
                            val currentlyHidden = account.isHidden != 0
                            add(
                                DropdownItem(
                                    text = tr(if (currentlyHidden) "account.detail.menu.show" else "account.detail.menu.hide"),
                                    onClick = {
                                        val nextHidden = !currentlyHidden
                                        scope.launch {
                                            masterRepo.setAccountHidden(account.id, nextHidden)
                                            onShowNotice(
                                                tr(if (nextHidden) "account.detail.hidden_done" else "account.detail.shown_done"),
                                            )
                                        }
                                    },
                                ),
                            )
                        }
                        add(
                            DropdownItem(
                                text = tr("common.delete"),
                                onClick = { showDeleteConfirm = true },
                            ),
                        )
                    },
                ),
            )
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .then(if (blurActive) Modifier.layerBackdrop(pageBackdrop) else Modifier),
            containerColor = pageBackground,
            topBar = {
                StarroadTopAppBar(
                    title = if (selectionMode) tr("detail.list.selected_count", selectedIds.size) else account.name,
                    subtitle = when {
                        selectionMode && selectedIds.isNotEmpty() ->
                            Money.format(selectedSummary, accCode, hidden = amountsHidden)
                        selectionMode -> ""
                        else -> account.remark.orEmpty()
                    },
                    glass = blurActive,
                    pageBackground = pageBackground,
                    backdrop = contentBackdrop,
                    isContentScrolled = isScrolled,
                    scrollBehavior = scrollBehavior,
                    navigationIcon = {
                        TopBarIconButton(onClick = onBack, icon = iconBack, contentDescription = tr("common.back"))
                    },
                    actions = {
                        TopBarIconButton(
                            onClick = { onEditAccount(account.id) },
                            icon = iconEdit,
                            contentDescription = tr("account.title_edit"),
                            tint = MiuixTheme.colorScheme.onSurface,
                        )
                        Spacer(Modifier.width(8.dp))
                        val isTopBarGlass = LocalTopBarGlass.current
                        if (isTopBarGlass) {
                            GlassIconButton(
                                onClick = { showMoreMenu = !showMoreMenu },
                                modifier = Modifier.glassPopupAnchor(
                                    anchor = moreAnchor,
                                    cornerRadius = GlassTopAppBarDefaults.ButtonSize / 2,
                                    floating = true,
                                ),
                                content = {
                                    Icon(
                                        imageVector = iconMore,
                                        contentDescription = tr("common.more"),
                                        tint = MiuixTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(28.dp).glassPopupAnchorContent(moreAnchor),
                                    )
                                },
                            )
                        } else {
                            OverlayIconDropdownMenu(
                                entries = moreEntries,
                                collapseOnSelection = true,
                            ) {
                                Icon(
                                    imageVector = iconMore,
                                    contentDescription = tr("common.more"),
                                    tint = MiuixTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                        }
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
                                val all = relatedDetails.map { it.id }.toSet()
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
                        onClick = { onAddRecord(account.id) },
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
                            2 -> showBatchDeleteConfirm = true
                            3 -> showMoreBatchSheet = true
                        }
                    },
                    backdrop = if (blurActive) contentBackdrop else null,
                    visible = selectionMode && selectedIds.isNotEmpty(),
                )
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (blurActive) Modifier.layerBackdrop(contentBackdrop) else Modifier),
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
                    val feeConfigured = account.type == 2 && (feeConfig.waiveTargetCount > 0 || feeConfig.waiveTargetAmountCents > 0L)
                    val feeWaived = feeConfigured && (
                        (feeConfig.waiveTargetCount > 0 && yearSwipeCount >= feeConfig.waiveTargetCount) ||
                            (feeConfig.waiveTargetAmountCents > 0L && yearSwipeCents >= feeConfig.waiveTargetAmountCents)
                        )

                    // 1. Dismissible credit-card tip banner (aligned with Xiaoxing tv_tips)
                    if (account.type == 2 && !creditTipDismissed) {
                        item(key = "credit_tip_banner") {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = AppCardRadius,
                                insideMargin = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = tr("account.detail.credit_tip"),
                                        style = MiuixTheme.textStyles.footnote1,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Icon(
                                        imageVector = iconClose,
                                        contentDescription = tr("common.close"),
                                        tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .clickable { dismissCreditTipOnce() },
                                    )
                                }
                            }
                        }
                    }

                    // 2. Native Miuix main balance banner card (aligned with Xiaoxing account_detail_activity_header)
                    item(key = "header") {
                        val bannerFg = MiuixTheme.colorScheme.onSurface
                        val bannerMuted = MiuixTheme.colorScheme.onSurfaceVariantSummary
                        val bannerSubtleBg = MiuixTheme.colorScheme.secondaryContainer

                        val displayPrimaryCents = when (account.type) {
                            2 -> -balanceCents
                            7 -> kotlin.math.abs(balanceCents)
                            else -> balanceCents
                        }
                        val bannerTitle = when {
                            account.type == 2 && installmentRemainCents > 0L -> {
                                val currentPart = ((-balanceCents) - installmentRemainCents).coerceAtLeast(0L)
                                tr(
                                    "account.detail.banner_credit_debt_split_title",
                                    accCurrencyName,
                                    Money.format(currentPart, accCode, hidden = amountsHidden),
                                    Money.format(installmentRemainCents, accCode, hidden = amountsHidden),
                                )
                            }
                            account.type == 2 -> tr("account.detail.banner_credit_debt_title", accCurrencyName)
                            account.type == 7 && balanceCents >= 0L -> tr("account.detail.banner_borrow_lent_title", accCurrencyName)
                            account.type == 7 -> tr("account.detail.banner_borrow_borrowed_title", accCurrencyName)
                            else -> tr("account.detail.banner_balance_title", accCurrencyName)
                        }
                        val formattedCardNum = remember(account.cardNum) {
                            account.cardNum?.trim()?.takeIf { it.isNotEmpty() }
                                ?.replace(" ", "")?.chunked(4)?.joinToString(" ")
                        }

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = AppCardRadius,
                            insideMargin = PaddingValues(16.dp),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                // Top row: icon + dynamic title (+ optional 已免年费 pill)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    AccountIconBadge(account = account, sizeDp = 32, cornerDp = 9)
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .then(
                                                if (account.type == 2 && installmentRemainCents > 0L) {
                                                    Modifier.clickable { onOpenInstallments(account.id) }
                                                } else {
                                                    Modifier
                                                },
                                            ),
                                    ) {
                                        Text(
                                            text = bannerTitle,
                                            style = MiuixTheme.textStyles.footnote1.copy(fontWeight = FontWeight.Medium),
                                            color = bannerMuted,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = accountTypeLabel(account.type, accountGroups),
                                            style = MiuixTheme.textStyles.footnote2,
                                            color = bannerMuted.copy(alpha = 0.80f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    if (feeWaived) {
                                        Box(
                                            modifier = Modifier
                                                .squircleSurface(MiuixTheme.colorScheme.tertiaryContainer, 10.dp)
                                                .clickable { openFeeSheet() }
                                                .padding(horizontal = 8.dp, vertical = 4.dp),
                                        ) {
                                            Text(
                                                text = tr("account.detail.banner_fee_waived_badge"),
                                                style = MiuixTheme.textStyles.footnote2.copy(fontWeight = FontWeight.SemiBold),
                                                color = MiuixTheme.colorScheme.onTertiaryContainer,
                                            )
                                        }
                                    }
                                }

                                // Primary split integer/decimal amount (tap = adjust balance, long-press = copy/paste)
                                Row(
                                    modifier = Modifier
                                        .squircleClip(10.dp)
                                        .combinedClickable(
                                            onClick = { openAdjustBalanceDialog() },
                                            onLongClick = { showAmountClipboardDialog = true },
                                        )
                                        .padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    CoverPrimaryAmount(
                                        text = Money.format(displayPrimaryCents, accCode, hidden = amountsHidden),
                                        color = bannerFg,
                                    )
                                    Icon(
                                        imageVector = iconEdit,
                                        contentDescription = tr("account.detail.adjust_balance"),
                                        tint = bannerMuted,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }

                                if (account.currencyId != 0 && !amountsHidden) {
                                    Text(
                                        text = tr(
                                            "detail.create.converted_hint",
                                            Money.format(Money.convertToBaseCents(displayPrimaryCents, accRate), "CNY"),
                                        ),
                                        style = MiuixTheme.textStyles.footnote2,
                                        color = bannerMuted,
                                    )
                                }

                                // Bottom metrics row
                                if (account.type == 2) {
                                    val (billDateStr, repayDateStr) = remember(account.billingDate, account.repayDate, account.repayDayType) {
                                        computeCreditCycleDates(account.billingDate, account.repayDate, account.repayDayType)
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    ) {
                                        if (billDateStr != null) {
                                            BannerMetricColumn(
                                                label = tr("account.detail.banner_billing_date"),
                                                value = billDateStr,
                                                labelColor = bannerMuted,
                                                valueColor = bannerFg,
                                            )
                                        }
                                        if (repayDateStr != null) {
                                            BannerMetricColumn(
                                                label = tr("account.detail.banner_repay_date"),
                                                value = repayDateStr,
                                                labelColor = bannerMuted,
                                                valueColor = bannerFg,
                                            )
                                        }
                                        if (creditShare != null && creditShare.effectiveLimitCents > 0L) {
                                            BannerMetricColumn(
                                                label = tr("account.detail.banner_available_limit"),
                                                value = Money.format(creditShare.availableLimitCents, accCode, hidden = amountsHidden),
                                                labelColor = bannerMuted,
                                                valueColor = bannerFg,
                                            )
                                        }
                                    }
                                    if (creditShare != null && creditShare.isShared && creditShare.partnerNames.isNotEmpty()) {
                                        Text(
                                            text = tr(
                                                "account.detail.credit_shared_with",
                                                creditShare.partnerNames.joinToString("、"),
                                            ),
                                            style = MiuixTheme.textStyles.footnote2,
                                            color = bannerMuted,
                                        )
                                    }
                                    if (account.maxLimitCents > 0L) {
                                        Text(
                                            text = tr(
                                                "account.detail.max_limit",
                                                Money.format(account.maxLimitCents, accCode, hidden = amountsHidden),
                                            ),
                                            style = MiuixTheme.textStyles.footnote2,
                                            color = bannerMuted,
                                        )
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                                    ) {
                                        BannerMetricColumn(
                                            label = tr("account.detail.banner_inflow"),
                                            value = Money.format(totalInflowCents, accCode, hidden = amountsHidden),
                                            labelColor = bannerMuted,
                                            valueColor = bannerFg,
                                        )
                                        BannerMetricColumn(
                                            label = tr("account.detail.banner_outflow"),
                                            value = Money.format(totalOutflowCents, accCode, hidden = amountsHidden),
                                            labelColor = bannerMuted,
                                            valueColor = bannerFg,
                                        )
                                    }
                                }

                                // Card number row with 4-digit spacing + one-tap copy
                                if (account.type != 0 && formattedCardNum != null) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .squircleSurface(bannerSubtleBg, 10.dp)
                                            .clickable {
                                                val raw = account.cardNum?.trim().orEmpty()
                                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                cm?.setPrimaryClip(ClipData.newPlainText("card_num", raw))
                                                onShowNotice(tr("account.detail.banner_card_copied"))
                                            }
                                            .padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Text(
                                                text = tr("account.detail.banner_card_num"),
                                                style = MiuixTheme.textStyles.footnote2,
                                                color = bannerMuted,
                                            )
                                            Text(
                                                text = formattedCardNum,
                                                style = MiuixTheme.textStyles.footnote1.copy(fontWeight = FontWeight.Medium),
                                                color = bannerFg,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        Icon(
                                            imageVector = iconCopy,
                                            contentDescription = tr("account.detail.banner_card_copied"),
                                            tint = bannerMuted,
                                            modifier = Modifier.size(15.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 3. Repayment / Debt action banner card (aligned with Xiaoxing layout_repay)
                    val creditDueCents = if (account.type == 2 && !hasRepayMark) (-balanceCents).coerceAtLeast(0L) else 0L
                    val showCreditRepayCard = account.type == 2 && creditDueCents > 0L
                    val showBorrowActionCard = account.type == 7 && balanceCents != 0L
                    if (showCreditRepayCard || showBorrowActionCard) {
                        item(key = "repay_action_banner") {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = AppCardRadius,
                                insideMargin = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (showBorrowActionCard && balanceCents > 0L) {
                                                tr("account.detail.repay_card_receivable")
                                            } else {
                                                tr("account.detail.repay_card_due")
                                            },
                                            style = MiuixTheme.textStyles.footnote1,
                                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                        )
                                        Text(
                                            text = Money.format(
                                                if (showCreditRepayCard) creditDueCents else kotlin.math.abs(balanceCents),
                                                accCode,
                                                hidden = amountsHidden,
                                            ),
                                            style = MiuixTheme.textStyles.headline2.copy(fontWeight = FontWeight.SemiBold),
                                            color = MiuixTheme.colorScheme.onSurface,
                                        )
                                    }
                                    if (showCreditRepayCard) {
                                        TextButton(
                                            text = tr("account.detail.repay_action_installment"),
                                            onClick = onCreateInstallment,
                                            minHeight = 36.dp,
                                            insideMargin = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                        )
                                        Button(
                                            onClick = { onQuickRecord(2, null, account.id, "信用还款") },
                                            colors = ButtonDefaults.buttonColorsPrimary(),
                                            minHeight = 36.dp,
                                            insideMargin = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                        ) {
                                            Text(
                                                text = tr("account.detail.repay_action_repay"),
                                                style = MiuixTheme.textStyles.body2.copy(fontWeight = FontWeight.Medium),
                                                color = MiuixTheme.colorScheme.onPrimary,
                                            )
                                        }
                                    } else if (balanceCents > 0L) {
                                        TextButton(
                                            text = tr("account.detail.repay_action_bad_debt"),
                                            onClick = { onQuickRecord(0, account.id, null, null) },
                                            minHeight = 36.dp,
                                            insideMargin = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                        )
                                        Button(
                                            onClick = { onQuickRecord(3, account.id, null, "收款") },
                                            colors = ButtonDefaults.buttonColorsPrimary(),
                                            minHeight = 36.dp,
                                            insideMargin = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                        ) {
                                            Text(
                                                text = tr("account.detail.repay_action_collect"),
                                                style = MiuixTheme.textStyles.body2.copy(fontWeight = FontWeight.Medium),
                                                color = MiuixTheme.colorScheme.onPrimary,
                                            )
                                        }
                                    } else {
                                        TextButton(
                                            text = tr("account.detail.repay_action_waive"),
                                            onClick = { onQuickRecord(1, account.id, null, null) },
                                            minHeight = 36.dp,
                                            insideMargin = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                        )
                                        Button(
                                            onClick = { onQuickRecord(3, null, account.id, "还款") },
                                            colors = ButtonDefaults.buttonColorsPrimary(),
                                            minHeight = 36.dp,
                                            insideMargin = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                        ) {
                                            Text(
                                                text = tr("account.detail.repay_action_repay"),
                                                style = MiuixTheme.textStyles.body2.copy(fontWeight = FontWeight.Medium),
                                                color = MiuixTheme.colorScheme.onPrimary,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 4. Expiry reminder banner card (aligned with Xiaoxing layout_expire)
                    if (expireDaysLeft != null && (account.expireShowOnly == 0 || expireDaysLeft < 100L)) {
                        item(key = "expire_reminder_banner") {
                            val expireDateStr = expireDayFmt.format(Date(account.expireDateMs))
                            val expireText = when {
                                expireDaysLeft > 0L -> tr("account.detail.expire_remaining_days", expireDateStr, expireDaysLeft)
                                expireDaysLeft == 0L -> tr("account.detail.expire_today", expireDateStr)
                                else -> tr("account.detail.expire_overdue_days", expireDateStr, -expireDaysLeft)
                            }
                            val expireColor = when {
                                expireDaysLeft <= 0L -> SettingsAccents.Red
                                expireDaysLeft <= 30L -> SettingsAccents.Orange
                                else -> MiuixTheme.colorScheme.primary
                            }
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = AppCardRadius,
                                insideMargin = PaddingValues(0.dp),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(onClick = ::openExpireSheet)
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = tr("account.detail.menu.expire"),
                                            style = MiuixTheme.textStyles.headline1,
                                            color = MiuixTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = expireText,
                                            style = MiuixTheme.textStyles.body2,
                                            color = expireColor,
                                        )
                                    }
                                    Icon(
                                        imageVector = iconChevronForward,
                                        contentDescription = null,
                                        tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }

                    // 5. Credit annual-fee progress banner card (aligned with Xiaoxing layout_credit_fee)
                    if (feeConfigured && !feeWaived) {
                        item(key = "credit_fee_progress_banner") {
                            val remainCount = (feeConfig.waiveTargetCount - yearSwipeCount).coerceAtLeast(0)
                            val remainAmount = (feeConfig.waiveTargetAmountCents - yearSwipeCents).coerceAtLeast(0L)
                            val feeProgressText = when {
                                feeConfig.waiveTargetCount > 0 && feeConfig.waiveTargetAmountCents > 0L ->
                                    tr(
                                        "account.detail.fee_progress_both",
                                        remainCount,
                                        Money.format(remainAmount, accCode, hidden = amountsHidden),
                                    )
                                feeConfig.waiveTargetCount > 0 ->
                                    tr("account.detail.fee_progress_count", remainCount)
                                else ->
                                    tr(
                                        "account.detail.fee_progress_amount",
                                        Money.format(remainAmount, accCode, hidden = amountsHidden),
                                    )
                            }
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = AppCardRadius,
                                insideMargin = PaddingValues(0.dp),
                            ) {
                                BasicComponent(
                                    title = tr("account.detail.menu.credit_fee"),
                                    summary = feeProgressText,
                                    endActions = {
                                        Icon(
                                            imageVector = iconChevronForward,
                                            contentDescription = null,
                                            tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                    onClick = ::openFeeSheet,
                                )
                            }
                        }
                    }

                    if (reconcileMode) {
                        item(key = "reconcile_bar") {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = AppCardRadius,
                                insideMargin = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(tr("account.detail.reconcile_hint"), style = MiuixTheme.textStyles.body2.copy(fontWeight = FontWeight.Medium))
                                        Text(tr("account.detail.unreconciled_count", unreconciledCount), style = MiuixTheme.textStyles.footnote1, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                                    }
                                    if (unreconciledCount > 0) {
                                        TextButton(
                                            text = tr("account.detail.reconcile_all"),
                                            onClick = {
                                                scope.launch {
                                                    val n = masterRepo.markAccountReconciled(account.id)
                                                    onShowNotice(tr("account.detail.reconcile_marked", n))
                                                }
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item(key = "month_sum") {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = AppCardRadius,
                            insideMargin = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(tr("account.detail.month_summary"), style = MiuixTheme.textStyles.body2)
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text(
                                        text = "+${Money.format(monthIncomeAccCents, accCode, showSymbol = false, hidden = amountsHidden)}",
                                        color = incomeColor(),
                                        style = MiuixTheme.textStyles.body2.copy(fontWeight = FontWeight.Medium),
                                    )
                                    Text(
                                        text = "-${Money.format(monthExpenseAccCents, accCode, showSymbol = false, hidden = amountsHidden)}",
                                        color = expenseColor(),
                                        style = MiuixTheme.textStyles.body2.copy(fontWeight = FontWeight.Medium),
                                    )
                                }
                            }
                        }
                    }

                    if (yearMonthGroups.isEmpty()) {
                        item(key = "empty") {
                            Card(modifier = Modifier.fillMaxWidth(), cornerRadius = AppCardRadius) {
                                Box(Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                                    Text(
                                        tr("account.detail.empty_details"),
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    )
                                }
                            }
                        }
                    } else {
                        items(yearMonthGroups.size, key = { yearMonthGroups[it].key }) { idx ->
                            val group = yearMonthGroups[idx]
                            val expanded = expandedGroups[group.key] ?: (idx == 0)
                            val showDetailDividers = LocalDividerConfig.current.showDetail
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = AppCardRadius,
                                insideMargin = PaddingValues(0.dp),
                                showDividers = showDetailDividers,
                            ) {
                                val (groupAccInc, groupAccExp) = remember(group.items, account.id) {
                                    var inc = 0L
                                    var exp = 0L
                                    for (d in group.items) {
                                        if (d.isPre != 0 || d.isNotInclude != 0) continue
                                        if (d.detailType == 4 && d.source != 5) continue
                                        val delta = accountDeltaCents(d)
                                        if (delta > 0L) inc += delta else if (delta < 0L) exp += -delta
                                    }
                                    inc to exp
                                }
                                BasicComponent(
                                    modifier = Modifier.semantics {
                                        if (expanded) collapse { expandedGroups[group.key] = false; true }
                                        else expand { expandedGroups[group.key] = true; true }
                                    },
                                    title = tr("detail.list.group_month_label", group.year, group.month ?: 1),
                                    summary = tr(
                                        "detail.list.day_summary",
                                        Money.format(groupAccInc, accCode, showSymbol = false, hidden = amountsHidden),
                                        Money.format(groupAccExp, accCode, showSymbol = false, hidden = amountsHidden),
                                    ),
                                    onClick = { expandedGroups[group.key] = !expanded },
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
                                            accountName = accountNames[d.accountId] ?: account.name,
                                            account2Name = accountNames[d.account2Id],
                                            accountRightText = if (reconcileMode) {
                                                if (d.id in reconciledIds) {
                                                    tr("account.detail.reconciled_item", account.name)
                                                } else {
                                                    tr("account.detail.unreconciled_item", account.name)
                                                }
                                            } else {
                                                null
                                            },
                                            memberNames = memberNames,
                                            currencyCode = currencies[d.currencyId]?.code ?: accCode,
                                            amountsHidden = amountsHidden,
                                            dataDisplay = dataDisplay,
                                            isLinked = isLinked,
                                            selectionMode = selectionMode,
                                            selected = d.id in selectedIds,
                                            showUnreconciledDot = (reconcileMode || dataDisplay.detailStyle.showCheckState) && d.id !in reconciledIds,
                                            showDateInRow = true,
                                            onClick = {
                                                if (selectionMode) {
                                                    selectedIds = if (d.id in selectedIds) selectedIds - d.id else selectedIds + d.id
                                                } else if (reconcileMode) {
                                                    scope.launch { masterRepo.toggleDetailReconciled(d.id) }
                                                } else if (linkPriorityView && isLinked) {
                                                    onOpenLink(d.linkId, d.id)
                                                } else {
                                                    onEditDetail(d.id)
                                                }
                                            },
                                            onLongClick = {
                                                if (selectionMode) {
                                                    selectedIds = if (d.id in selectedIds) selectedIds - d.id else selectedIds + d.id
                                                } else if (detailRepository != null) {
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
        if (blurActive) {
            GlassIconDropdownMenu(
                show = showMoreMenu,
                onDismissRequest = { showMoreMenu = false },
                anchor = moreAnchor,
                anchorContent = {
                    Icon(iconMore, contentDescription = null, modifier = Modifier.size(28.dp))
                },
                entries = moreEntries,
                backdrop = pageBackdrop,
                collapseOnSelection = true,
            )
        }
    }

    // Balance adjustment dialog (aligned with Xiaoxing: credit sign inversion + record delta as income/expense)
    val isCreditAccount = account.type == 2
    val isBorrowAccount = account.type == 7
    val displayOldBalance = if (isCreditAccount) -balanceCents else balanceCents
    val parsedAdjustInput = Money.yuanStringToCents(adjustInput.text.toString())
    val resolvedTargetCents = parsedAdjustInput?.let { if (isCreditAccount) -it else it }
    val previewDeltaCents = resolvedTargetCents?.let { it - balanceCents } ?: 0L
    AppDialog(
        show = showAdjustDialog,
        title = tr("account.detail.adjust_balance"),
        summary = tr(
            if (isCreditAccount) "account.detail.adjust_old_debt" else "account.detail.adjust_old_balance",
            Money.format(displayOldBalance, accCode, hidden = false),
        ),
        onDismissRequest = { showAdjustDialog = false },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SheetTextField(
                state = adjustInput,
                label = tr(if (isCreditAccount) "account.detail.target_debt" else "account.detail.target_balance"),
                useLabelAsPlaceholder = true,
                lineLimits = TextFieldLineLimits.SingleLine,
                modifier = Modifier.fillMaxWidth(),
            )
            if (!isBorrowAccount) {
                SheetCard(insideMargin = PaddingValues(0.dp)) {
                    SwitchPreference(
                        title = tr("account.detail.record_delta_as_io"),
                        summary = tr("account.detail.record_delta_as_io_sub"),
                        checked = adjustRecordAsIncomeExpense,
                        onCheckedChange = { adjustRecordAsIncomeExpense = it },
                    )
                }
            }
            if (previewDeltaCents != 0L) {
                val previewText = if (!isBorrowAccount && adjustRecordAsIncomeExpense) {
                    val absStr = Money.format(kotlin.math.abs(previewDeltaCents), accCode, hidden = false)
                    if (previewDeltaCents < 0L) {
                        tr("account.detail.adjust_preview_expense", absStr)
                    } else {
                        tr("account.detail.adjust_preview_income", absStr)
                    }
                } else {
                    tr("account.detail.adjust_preview_system")
                }
                Text(
                    text = previewText,
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        DialogActionRow(
            onDismiss = { showAdjustDialog = false },
            onConfirm = {
                val parsed = Money.yuanStringToCents(adjustInput.text.toString())
                if (parsed != null) {
                    val target = if (isCreditAccount) -parsed else parsed
                    val recordDelta = !isBorrowAccount && adjustRecordAsIncomeExpense
                    if (!isBorrowAccount) {
                        AccountExtrasStore.saveBalanceEditRecordDelta(context, account.id, recordDelta)
                    }
                    scope.launch {
                        masterRepo.adjustAccountBalance(
                            accountId = account.id,
                            currencyId = account.currencyId,
                            targetCents = target,
                            currentCents = balanceCents,
                            bookId = currentBookId,
                            recordAsIncomeExpense = recordDelta,
                        )
                        showAdjustDialog = false
                        onShowNotice(tr("common.saved"))
                    }
                }
            },
        )
    }

    AppBottomSheet(
        show = showTrendSheet,
        title = tr("account.detail.trend_title", account.name),
        onDismissRequest = { showTrendSheet = false },
    ) { p ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = p.calculateTopPadding() + 8.dp, bottom = p.calculateBottomPadding() + 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            BalanceTrendLineChart(
                points = trendPoints,
                lineColor = MiuixTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth().height(220.dp),
            )
            Text(
                text = tr("account.detail.current_balance", Money.format(balanceCents, accCode, hidden = amountsHidden)),
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
    }

    AppBottomSheet(
        show = showAlertSheet,
        title = tr("account.detail.alert_title"),
        onDismissRequest = { showAlertSheet = false },
    ) { p ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .sheetMaxHeight(0.75f)
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = p.calculateTopPadding() + 8.dp, bottom = p.calculateBottomPadding() + 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SheetCard(insideMargin = PaddingValues(0.dp)) {
                SwitchPreference(
                    title = tr("account.detail.alert_enable"),
                    checked = alertEnabledDraft,
                    onCheckedChange = { alertEnabledDraft = it },
                )
            }
            SegmentedTypeRow(
                tabs = listOf(tr("account.detail.alert_greater"), tr("account.detail.alert_less")),
                selectedIndex = if (alertIsGreater) 0 else 1,
                onSelect = { alertIsGreater = it == 0 },
                primaryFallback = true,
            )
            SheetTextField(
                state = alertThresholdState,
                label = tr("account.detail.alert_threshold"),
                useLabelAsPlaceholder = true,
                lineLimits = TextFieldLineLimits.SingleLine,
                modifier = Modifier.fillMaxWidth(),
            )
            val thresholdPreviewCents = Money.yuanStringToCents(alertThresholdState.text.toString())
            if (thresholdPreviewCents != null && thresholdPreviewCents > 0L) {
                val amountText = Money.format(thresholdPreviewCents, accCode, hidden = amountsHidden)
                Text(
                    text = when {
                        account.type == 2 && alertIsGreater -> tr("account.detail.alert_preview_credit_greater", account.name, amountText)
                        account.type == 2 -> tr("account.detail.alert_preview_credit_less", account.name, amountText)
                        alertIsGreater -> tr("account.detail.alert_preview_greater", account.name, amountText)
                        else -> tr("account.detail.alert_preview_less", account.name, amountText)
                    },
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
            Button(
                onClick = {
                    val next = AccountBalanceAlertConfig(
                        enabled = alertEnabledDraft,
                        minBalanceCents = null,
                        maxBalanceCents = null,
                        thresholdCents = thresholdPreviewCents,
                        isGreater = alertIsGreater,
                    )
                    AccountExtrasStore.saveBalanceAlert(context, account.id, next)
                    alertConfig = next
                    showAlertSheet = false
                    onShowNotice(tr("common.saved"))
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColorsPrimary(),
            ) {
                Text(tr("common.save"), color = MiuixTheme.colorScheme.onPrimary)
            }
        }
    }

    AppBottomSheet(
        show = showFeeSheet,
        title = tr("account.detail.fee_title"),
        onDismissRequest = { showFeeSheet = false },
    ) { p ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .sheetMaxHeight(0.75f)
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = p.calculateTopPadding() + 8.dp, bottom = p.calculateBottomPadding() + 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SheetTextField(
                state = feeAmountState,
                label = tr("account.detail.fee_amount"),
                useLabelAsPlaceholder = true,
                lineLimits = TextFieldLineLimits.SingleLine,
                modifier = Modifier.fillMaxWidth(),
            )
            SheetTextField(
                state = feeCountState,
                label = tr("account.detail.fee_count"),
                useLabelAsPlaceholder = true,
                lineLimits = TextFieldLineLimits.SingleLine,
                modifier = Modifier.fillMaxWidth(),
            )
            SheetTextField(
                state = feeSpendState,
                label = tr("account.detail.fee_spend"),
                useLabelAsPlaceholder = true,
                lineLimits = TextFieldLineLimits.SingleLine,
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = {
                    val next = CreditAnnualFeeConfig(
                        annualFeeCents = Money.yuanStringToCents(feeAmountState.text.toString()) ?: 0L,
                        waiveTargetCount = feeCountState.text.toString().toIntOrNull()?.coerceAtLeast(0) ?: 0,
                        waiveTargetAmountCents = Money.yuanStringToCents(feeSpendState.text.toString()) ?: 0L,
                    )
                    AccountExtrasStore.saveCreditFee(context, account.id, next)
                    feeConfig = next
                    showFeeSheet = false
                    onShowNotice(tr("common.saved"))
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColorsPrimary(),
            ) {
                Text(tr("common.save"), color = MiuixTheme.colorScheme.onPrimary)
            }
        }
    }

    // Expire reminder sheet (aligned with Xiaoxing AccountExpireNotifyActivity)
    AppBottomSheet(
        show = showExpireSheet,
        title = tr("account.detail.menu.expire"),
        onDismissRequest = { showExpireSheet = false },
    ) { p ->
        fun shiftExpire(field: Int, amount: Int) {
            val cal = Calendar.getInstance().apply {
                timeInMillis = if (expireDateDraftMs > 0L) expireDateDraftMs else System.currentTimeMillis()
                add(field, amount)
            }
            expireDateDraftMs = cal.timeInMillis
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .sheetMaxHeight(0.75f)
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = p.calculateTopPadding() + 8.dp, bottom = p.calculateBottomPadding() + 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SheetCard(insideMargin = PaddingValues(0.dp)) {
                ArrowPreference(
                    title = tr("account.edit.expire_date"),
                    summary = tr("account.edit.expire_date_summary"),
                    endActions = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = if (expireDateDraftMs > 0L) expireDayFmt.format(Date(expireDateDraftMs)) else tr("account.edit.not_set"),
                                style = MiuixTheme.textStyles.body2,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                            if (expireDateDraftMs > 0L) {
                                TextButton(
                                    text = tr("common.clear"),
                                    onClick = { expireDateDraftMs = 0L },
                                )
                            }
                        }
                    },
                    onClick = { showExpireDatePicker = true },
                )
                SwitchPreference(
                    title = tr("account.detail.expire_show_only_100"),
                    summary = tr("account.detail.expire_show_only_100_sub"),
                    checked = expireShowOnlyDraft,
                    onCheckedChange = { expireShowOnlyDraft = it },
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TextButton(text = tr("account.detail.shift_month_minus"), onClick = { shiftExpire(Calendar.MONTH, -1) }, modifier = Modifier.weight(1f))
                TextButton(text = tr("account.detail.shift_month_plus"), onClick = { shiftExpire(Calendar.MONTH, 1) }, modifier = Modifier.weight(1f))
                TextButton(text = tr("account.detail.shift_year_minus"), onClick = { shiftExpire(Calendar.YEAR, -1) }, modifier = Modifier.weight(1f))
                TextButton(text = tr("account.detail.shift_year_plus"), onClick = { shiftExpire(Calendar.YEAR, 1) }, modifier = Modifier.weight(1f))
            }
            Button(
                onClick = {
                    scope.launch {
                        masterRepo.updateAccountExpire(account.id, expireDateDraftMs, expireShowOnlyDraft)
                        com.kelsuita.starroad.sync.ReminderScheduler.sync(
                            context,
                            com.kelsuita.starroad.data.PreferencesStore(context).reminderSettings(),
                        )
                        showExpireSheet = false
                        onShowNotice(tr("common.saved"))
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColorsPrimary(),
            ) {
                Text(tr("common.save"), color = MiuixTheme.colorScheme.onPrimary)
            }
        }
    }

    DateTimePickerSheet(
        show = showExpireDatePicker,
        initialTimeMs = if (expireDateDraftMs > 0L) expireDateDraftMs else System.currentTimeMillis(),
        initialTab = 0,
        onConfirm = { picked -> expireDateDraftMs = picked },
        onDismiss = { showExpireDatePicker = false },
    )

    // Credit card mark-as-repaid dialog (aligned with Xiaoxing action_mask)
    AppDialog(
        show = showRepayMarkDialog,
        title = tr("account.detail.menu.repay_mark"),
        summary = if (hasRepayMark && repayMarkMs > 0L) {
            tr("account.detail.repay_mark_marked_at", expireDayFmt.format(Date(repayMarkMs)))
        } else {
            tr("account.detail.repay_mark_msg")
        },
        onDismissRequest = { showRepayMarkDialog = false },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (hasRepayMark) {
                DialogTextButton(
                    text = tr("account.detail.repay_mark_clear"),
                    onClick = {
                        AccountExtrasStore.saveRepayMarkMs(context, account.id, 0L)
                        repayMarkMs = 0L
                        scope.launch {
                            masterRepo.setAccountRepayMark(account.id, 0)
                            showRepayMarkDialog = false
                            onShowNotice(tr("account.detail.repay_mark_cleared"))
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            DialogActionRow(
                onDismiss = { showRepayMarkDialog = false },
                confirmText = tr("account.detail.menu.repay_mark"),
                onConfirm = {
                    val now = System.currentTimeMillis()
                    AccountExtrasStore.saveRepayMarkMs(context, account.id, now)
                    repayMarkMs = now
                    scope.launch {
                        masterRepo.setAccountRepayMark(account.id, 1)
                        showRepayMarkDialog = false
                        onShowNotice(tr("account.detail.repay_mark_done"))
                    }
                },
            )
        }
    }

    AppConfirmDialog(
        show = showDeleteConfirm,
        title = tr("account.edit.delete"),
        summary = tr("account.edit.delete_confirm"),
        confirmText = tr("common.delete"),
        destructive = true,
        onConfirm = {
            showDeleteConfirm = false
            scope.launch {
                masterRepo.softDeleteAccount(account.id)
                onShowNotice(tr("common.deleted"))
                onBack()
            }
        },
        onDismissRequest = { showDeleteConfirm = false },
    )

    // Long-press balance Copy / Paste dialog (aligned with Xiaoxing DetailAmountPasteView)
    AppDialog(
        show = showAmountClipboardDialog,
        title = account.name,
        onDismissRequest = { showAmountClipboardDialog = false },
    ) {
        SheetCard(insideMargin = PaddingValues(0.dp)) {
            BasicComponent(
                title = tr("account.detail.banner_copy_amount"),
                onClick = {
                    val copyAmt = if (account.type == 2) -balanceCents else balanceCents
                    val raw = Money.format(copyAmt, showSymbol = false, grouping = false)
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText("account_balance", raw))
                    showAmountClipboardDialog = false
                    onShowNotice(tr("account.detail.banner_amount_copied"))
                },
            )
            BasicComponent(
                title = tr("account.detail.banner_paste_amount"),
                onClick = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    val clip = cm?.primaryClip
                    val clipText = if (clip != null && clip.itemCount > 0) {
                        clip.getItemAt(0)?.coerceToText(context)?.toString()?.trim().orEmpty()
                    } else {
                        ""
                    }
                    val cleaned = clipText.replace(",", "").replace("¥", "").replace("￥", "").trim()
                    val parsed = Money.yuanStringToCents(cleaned)
                    showAmountClipboardDialog = false
                    if (parsed != null) {
                        openAdjustBalanceDialog(prefillCents = parsed)
                    } else {
                        onShowNotice(tr("account.detail.banner_clipboard_invalid"))
                    }
                },
            )
        }
    }

    if (detailRepository != null) {
        // Xiaoxing-aligned detail row long-press action BottomSheet
        val activeLongDetail = longPressedDetail ?: lastLongPressedDetail
        AppBottomSheet(
            show = longPressedDetail != null && activeLongDetail != null,
            title = activeLongDetail?.let { d ->
                val title = d.smallTypeName ?: d.bigTypeName ?: tr("detail.type.expense")
                val code = currencies[d.currencyId]?.code ?: accCode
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
                                reconcileMode = false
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

        BookPickerSheet(
            show = showMoveBookSheet,
            books = books,
            currentBookId = currentBookId,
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
            show = showBatchDeleteConfirm,
            title = tr("detail.list.delete_confirm_title"),
            summary = tr("detail.list.delete_confirm_message", selectedIds.size),
            confirmText = tr("common.delete"),
            destructive = true,
            onConfirm = {
                showBatchDeleteConfirm = false
                val ids = selectedIds
                scope.launch {
                    detailRepository.softDeleteDetails(ids)
                    selectionMode = false
                    selectedIds = emptySet()
                    onShowNotice(tr("common.deleted_count", ids.size))
                }
            },
            onDismissRequest = { showBatchDeleteConfirm = false },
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
            accounts = allAccounts.filter { it.isDeleted == 0 },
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
}

@Composable
private fun BannerMetricColumn(
    label: String,
    value: String,
    labelColor: Color,
    valueColor: Color,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MiuixTheme.textStyles.footnote2,
            color = labelColor,
            maxLines = 1,
        )
        Text(
            text = value,
            style = MiuixTheme.textStyles.body2.copy(fontWeight = FontWeight.SemiBold),
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun computeCreditCycleDates(
    billingDay: Int,
    repayDay: Int,
    repayDayType: Int,
    today: LocalDate = LocalDate.now(),
): Pair<String?, String?> {
    fun clampDate(ym: YearMonth, day: Int): LocalDate =
        ym.atDay(day.coerceIn(1, ym.lengthOfMonth()))

    val billDate = if (billingDay in 1..31) {
        val thisMonth = clampDate(YearMonth.from(today), billingDay)
        if (!thisMonth.isBefore(today)) thisMonth else clampDate(YearMonth.from(today).plusMonths(1), billingDay)
    } else null

    val repayDate = when {
        repayDayType == 1 && repayDay > 0 && billingDay in 1..31 -> {
            val thisMonthBill = clampDate(YearMonth.from(today), billingDay)
            val prevBill = if (!thisMonthBill.isAfter(today)) {
                thisMonthBill
            } else {
                clampDate(YearMonth.from(today).minusMonths(1), billingDay)
            }
            val candidate = prevBill.plusDays(repayDay.toLong())
            if (!candidate.isBefore(today)) candidate else billDate?.plusDays(repayDay.toLong())
        }
        repayDay in 1..31 -> {
            val thisMonth = clampDate(YearMonth.from(today), repayDay)
            if (!thisMonth.isBefore(today)) thisMonth else clampDate(YearMonth.from(today).plusMonths(1), repayDay)
        }
        else -> null
    }
    fun fmt(d: LocalDate?): String? = d?.let { "${it.monthValue}月${it.dayOfMonth}日" }
    return fmt(billDate) to fmt(repayDate)
}

@Composable
internal fun BalanceTrendLineChart(
    points: List<Pair<String, Long>>,
    lineColor: Color,
    modifier: Modifier = Modifier,
) {
    val textColor = MiuixTheme.colorScheme.onSurfaceVariantSummary.toArgb()
    val gridColor = MiuixTheme.colorScheme.dividerLine.toArgb()
    val lineArgb = lineColor.toArgb()
    val renderKey = remember(points, textColor, gridColor, lineArgb) {
        listOf(points, textColor, gridColor, lineArgb)
    }
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            LineChart(ctx).apply {
                description.isEnabled = false
                legend.isEnabled = false
                setTouchEnabled(true)
                setScaleEnabled(false)
                axisRight.isEnabled = false
                xAxis.position = XAxis.XAxisPosition.BOTTOM
                xAxis.setDrawGridLines(false)
                xAxis.granularity = 1f
                axisLeft.setDrawGridLines(true)
            }
        },
        update = { chart ->
            if (chart.tag == renderKey) return@AndroidView
            chart.tag = renderKey
            chart.setNoDataTextColor(textColor)
            chart.xAxis.textColor = textColor
            chart.axisLeft.textColor = textColor
            chart.axisLeft.gridColor = gridColor
            chart.xAxis.valueFormatter = IndexAxisValueFormatter(points.map { it.first })
            val entries = points.mapIndexed { i, (_, cents) -> Entry(i.toFloat(), cents / 100f) }
            val ds = LineDataSet(entries, "").apply {
                color = lineArgb
                setCircleColor(lineArgb)
                lineWidth = 2.2f
                circleRadius = 3.2f
                setDrawValues(false)
                mode = LineDataSet.Mode.CUBIC_BEZIER
                setDrawFilled(true)
                fillColor = lineArgb
                fillAlpha = 35
            }
            chart.data = LineData(ds)
            chart.invalidate()
        },
    )
}
