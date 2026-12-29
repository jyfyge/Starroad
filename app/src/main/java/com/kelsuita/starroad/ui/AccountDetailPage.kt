package com.kelsuita.starroad.ui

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.kelsuita.starroad.data.AccountBalanceAlertConfig
import com.kelsuita.starroad.data.AccountExtrasStore
import com.kelsuita.starroad.data.CreditAnnualFeeConfig
import com.kelsuita.starroad.data.DataDisplayConfig
import com.kelsuita.starroad.data.db.AccountEntity
import com.kelsuita.starroad.data.db.AccountGroupEntity
import com.kelsuita.starroad.data.db.CurrencyEntity
import com.kelsuita.starroad.data.db.CyclePlanEntity
import com.kelsuita.starroad.data.db.DetailEntity
import com.kelsuita.starroad.data.db.MemberEntity
import com.kelsuita.starroad.data.repo.MasterDataRepository
import com.kelsuita.starroad.data.tr
import com.kelsuita.starroad.domain.AccountLinkRules
import com.kelsuita.starroad.domain.DatePeriods
import com.kelsuita.starroad.domain.DetailFilterEngine
import com.kelsuita.starroad.domain.Money
import top.yukonga.miuix.kmp.preference.SwitchPreference
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.FloatingActionButton
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassDialog
import top.yukonga.miuix.kmp.glass.GlassDialogButton
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.glass.GlassTextField
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@Composable
internal fun AccountDetailPage(
    account: AccountEntity?,
    accountGroups: List<AccountGroupEntity> = emptyList(),
    allAccounts: List<AccountEntity> = emptyList(),
    balances: Map<Long, Long> = emptyMap(),
    reconciledIds: Set<Long> = emptySet(),
    allDetails: List<DetailEntity>,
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
    onBack: () -> Unit,
    onEditAccount: (Long) -> Unit,
    onEditDetail: (Long) -> Unit,
    onOpenLink: (Long, Long?) -> Unit = { _, _ -> },
    onAddRecord: (Long) -> Unit,
    onShowNotice: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val pageBackground = MiuixTheme.colorScheme.surface
    val blurActive = LocalBlurActive.current
    val modalBackdrop = LocalModalBackdrop.current
    val pageBackdrop = rememberLayerBackdrop(backgroundColor = pageBackground)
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
    val expandedGroups = remember { mutableStateMapOf<String, Boolean>() }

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
    val accRate = currencies[account.currencyId]?.rate ?: 1.0
    val relatedDetails = remember(allDetails, account.id) {
        allDetails
            .filter { it.isDeleted == 0 && (it.accountId == account.id || it.account2Id == account.id) }
            .sortedWith(compareByDescending<DetailEntity> { it.timeMs }.thenByDescending { it.id })
    }
    val monthRange = remember(monthStart) { DatePeriods.monthRange(System.currentTimeMillis(), monthStart) }
    val monthSummary = remember(relatedDetails, monthRange) {
        DetailFilterEngine.summarize(relatedDetails.filter { monthRange.contains(it.timeMs) })
    }
    val yearMonthGroups = remember(relatedDetails) { DetailFilterEngine.groupByMonth(relatedDetails) }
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

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = pageBackground,
        topBar = {
            StarroadTopAppBar(
                title = account.name,
                glass = blurActive,
                pageBackground = pageBackground,
                backdrop = pageBackdrop,
                isContentScrolled = isScrolled,
                scrollBehavior = scrollBehavior,
                navigationIcon = {
                    TopBarIconButton(onClick = onBack, icon = iconBack, contentDescription = tr("common.back"))
                },
                actions = {
                    TopBarIconButton(
                        onClick = { showTrendSheet = true },
                        icon = iconChart,
                        contentDescription = tr("account.detail.balance_trend"),
                        tint = MiuixTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.width(8.dp))
                    TopBarIconButton(
                        onClick = { reconcileMode = !reconcileMode },
                        icon = iconReconcile,
                        contentDescription = tr("account.detail.reconcile_mode"),
                        tint = if (reconcileMode) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.width(8.dp))
                    TopBarIconButton(onClick = { onEditAccount(account.id) }, icon = iconEdit, contentDescription = tr("account.title_edit"), tint = MiuixTheme.colorScheme.onSurface)
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onAddRecord(account.id) },
                modifier = Modifier.fabSafePadding(),
            ) {
                Icon(iconAdd, tr("home.add_record"), tint = MiuixTheme.colorScheme.onPrimary)
            }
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
                        bottom = 96.dp + navBarBottomPadding(),
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item(key = "header") {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = AppCardRadius,
                            insideMargin = PaddingValues(16.dp),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    AccountIconBadge(account = account, sizeDp = 34, cornerDp = 10)
                                    Text(
                                        text = accountTypeLabel(account.type, accountGroups),
                                        style = MiuixTheme.textStyles.body2,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    )
                                }
                                Text(
                                    text = Money.format(balanceCents, accCode, hidden = amountsHidden),
                                    fontSize = 30.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MiuixTheme.colorScheme.onSurface,
                                )
                                if (account.currencyId != 0 && !amountsHidden) {
                                    Text(
                                        text = tr(
                                            "detail.create.converted_hint",
                                            Money.format(Money.convertToBaseCents(balanceCents, accRate), "CNY"),
                                        ),
                                        style = MiuixTheme.textStyles.footnote1,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    )
                                }
                                val creditShare = remember(account, allAccounts, balances) {
                                    AccountLinkRules.computeCreditShare(account, allAccounts, balances)
                                }
                                if (creditShare != null && creditShare.effectiveLimitCents > 0L) {
                                    Text(
                                        text = tr(
                                            "account.detail.credit_limit_available",
                                            Money.format(creditShare.effectiveLimitCents, accCode, hidden = amountsHidden),
                                            Money.format(creditShare.availableLimitCents, accCode, hidden = amountsHidden),
                                        ),
                                        style = MiuixTheme.textStyles.footnote1,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    )
                                    if (creditShare.isShared && creditShare.partnerNames.isNotEmpty()) {
                                        Text(
                                            text = tr(
                                                "account.detail.credit_shared_with",
                                                creditShare.partnerNames.joinToString("、"),
                                            ),
                                            style = MiuixTheme.textStyles.footnote1,
                                            color = MiuixTheme.colorScheme.primary,
                                        )
                                    }
                                }
                                if (account.type == 2 && (account.billingDate > 0 || account.repayDate > 0)) {
                                    Text(
                                        text = tr("account.detail.billing_repay", account.billingDate, account.repayDate),
                                        style = MiuixTheme.textStyles.footnote1,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    )
                                }
                                if (account.type == 2 && account.maxLimitCents > 0L) {
                                    Text(
                                        text = tr(
                                            "account.detail.max_limit",
                                            Money.format(account.maxLimitCents, accCode, hidden = amountsHidden),
                                        ),
                                        style = MiuixTheme.textStyles.footnote1,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    )
                                }
                                Spacer(Modifier.height(2.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    TextButton(
                                        text = tr("account.detail.adjust_balance"),
                                        onClick = {
                                            val displayInitial = if (account.type == 2) -balanceCents else balanceCents
                                            adjustInput.setTextAndPlaceCursorAtEnd(
                                                Money.format(displayInitial, showSymbol = false, grouping = false),
                                            )
                                            adjustRecordAsIncomeExpense = if (account.type == 7) {
                                                false
                                            } else {
                                                AccountExtrasStore.loadBalanceEditRecordDelta(context, account.id)
                                            }
                                            showAdjustDialog = true
                                        },
                                        modifier = Modifier.weight(1f),
                                    )
                                    TextButton(
                                        text = tr("account.title_edit"),
                                        onClick = { onEditAccount(account.id) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    TextButton(
                                        text = if (alertConfig.enabled) tr("account.detail.balance_alert_on") else tr("account.detail.balance_alert_off"),
                                        onClick = {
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
                                        },
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (account.type == 2) {
                                        TextButton(
                                            text = tr("account.detail.annual_fee"),
                                            onClick = {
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
                                            },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                                if (account.type == 2 && (feeConfig.waiveTargetCount > 0 || feeConfig.waiveTargetAmountCents > 0L)) {
                                    val countPart = if (feeConfig.waiveTargetCount > 0) tr("account.detail.year_swipe_count", yearSwipeCount, feeConfig.waiveTargetCount) else null
                                    val amtPart = if (feeConfig.waiveTargetAmountCents > 0L) {
                                        tr(
                                            "account.detail.year_swipe_amount",
                                            Money.format(yearSwipeCents, accCode, hidden = amountsHidden),
                                            Money.format(feeConfig.waiveTargetAmountCents, accCode, hidden = amountsHidden),
                                        )
                                    } else null
                                    val waived = (feeConfig.waiveTargetCount > 0 && yearSwipeCount >= feeConfig.waiveTargetCount) ||
                                        (feeConfig.waiveTargetAmountCents > 0L && yearSwipeCents >= feeConfig.waiveTargetAmountCents)
                                    Text(
                                        text = listOfNotNull(
                                            tr("account.detail.annual_fee"),
                                            countPart,
                                            amtPart,
                                            if (waived) tr("account.detail.annual_fee_waived") else null,
                                        ).joinToString(" · "),
                                        style = MiuixTheme.textStyles.footnote1,
                                        color = if (waived) SettingsAccents.Green else MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    )
                                }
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
                                        text = "+${Money.format(monthSummary.incomeCents, accCode, showSymbol = false, hidden = amountsHidden)}",
                                        color = incomeColor(),
                                        style = MiuixTheme.textStyles.body2.copy(fontWeight = FontWeight.Medium),
                                    )
                                    Text(
                                        text = "-${Money.format(monthSummary.expenseCents, accCode, showSymbol = false, hidden = amountsHidden)}",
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
                                BasicComponent(
                                    modifier = Modifier.semantics {
                                        if (expanded) collapse { expandedGroups[group.key] = false; true }
                                        else expand { expandedGroups[group.key] = true; true }
                                    },
                                    title = tr("detail.list.group_month_label", group.year, group.month ?: 1),
                                    summary = tr(
                                        "detail.list.day_summary",
                                        Money.format(group.incomeCents, accCode, showSymbol = false, hidden = amountsHidden),
                                        Money.format(group.expenseCents, accCode, showSymbol = false, hidden = amountsHidden),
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
                                    val memberNames = remember(members) { members.associate { it.id to it.name } }
                                    val accountNames = rememberAccountNames(allAccounts)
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
                                            showUnreconciledDot = (reconcileMode || dataDisplay.detailStyle.showCheckState) && d.id !in reconciledIds,
                                            showDateInRow = true,
                                            onClick = {
                                                if (reconcileMode) {
                                                    scope.launch { masterRepo.toggleDetailReconciled(d.id) }
                                                } else if (linkPriorityView && isLinked) {
                                                    onOpenLink(d.linkId, d.id)
                                                } else {
                                                    onEditDetail(d.id)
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
            SheetCard {
                SheetTextField(
                    state = adjustInput,
                    label = tr(if (isCreditAccount) "account.detail.target_debt" else "account.detail.target_balance"),
                    useLabelAsPlaceholder = true,
                    lineLimits = TextFieldLineLimits.SingleLine,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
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
