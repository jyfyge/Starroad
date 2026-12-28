package com.kelsuita.starroad.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import com.kelsuita.starroad.InterceptBack
import com.kelsuita.starroad.data.DataDisplayConfig
import com.kelsuita.starroad.data.db.AccountEntity
import com.kelsuita.starroad.data.db.BookEntity
import com.kelsuita.starroad.data.db.CurrencyEntity
import com.kelsuita.starroad.data.db.DetailEntity
import com.kelsuita.starroad.data.db.MemberEntity
import com.kelsuita.starroad.data.repo.MasterDataRepository
import com.kelsuita.starroad.data.tr
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun RecycleBinPage(
    deletedDetails: List<DetailEntity>,
    deletedAccounts: List<AccountEntity>,
    deletedBooks: List<BookEntity>,
    accounts: List<AccountEntity> = emptyList(),
    books: List<BookEntity> = emptyList(),
    members: List<MemberEntity> = emptyList(),
    currencies: Map<Int, CurrencyEntity>,
    dataDisplay: DataDisplayConfig = DataDisplayConfig(),
    masterRepo: MasterDataRepository,
    onBack: () -> Unit,
    onShowNotice: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val pageBackground = MiuixTheme.colorScheme.surface
    val blurActive = LocalBlurActive.current
    val pageBackdrop = rememberLayerBackdrop(backgroundColor = pageBackground)
    val scrollController = rememberLazyScrollController()
    var tab by remember { mutableIntStateOf(0) } // 0 details, 1 accounts, 2 books
    var selectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var showRestoreConfirm by remember { mutableStateOf(false) }
    var showHardDeleteConfirm by remember { mutableStateOf(false) }

    val localAccountNames = LocalAccountNames.current
    val accountNames = remember(accounts, deletedAccounts, localAccountNames) {
        localAccountNames + (accounts + deletedAccounts).associate { it.id to it.name }
    }
    val bookNames = remember(books, deletedBooks) {
        (books + deletedBooks).associate { it.id to it.name }
    }
    val memberNames = remember(members) { members.associate { it.id to it.name } }

    val currentIds = remember(tab, deletedDetails, deletedAccounts, deletedBooks) {
        when (tab) {
            0 -> deletedDetails.map { it.id }.toSet()
            1 -> deletedAccounts.map { it.id }.toSet()
            else -> deletedBooks.map { it.id }.toSet()
        }
    }
    val allSelected = currentIds.isNotEmpty() && selectedIds.size == currentIds.size

    fun exitSelection() {
        selectionMode = false
        selectedIds = emptySet()
    }

    fun enterSelection(id: Long) {
        selectionMode = true
        selectedIds = setOf(id)
    }

    fun toggleSelection(id: Long) {
        selectedIds = if (id in selectedIds) selectedIds - id else selectedIds + id
    }

    fun handleRowTap(id: Long) {
        if (selectionMode) toggleSelection(id) else enterSelection(id)
    }

    fun handleRowLongPress(id: Long) {
        if (selectionMode) toggleSelection(id) else enterSelection(id)
    }

    AppBackHandler(enabled = selectionMode) { exitSelection() }
    InterceptBack(enabled = selectionMode) { exitSelection() }

    fun executeRestore(ids: List<Long>) {
        if (ids.isEmpty()) return
        val targetTab = tab
        scope.launch {
            when (targetTab) {
                0 -> masterRepo.restoreDetails(ids)
                1 -> masterRepo.restoreAccounts(ids)
                else -> masterRepo.restoreBooks(ids)
            }
            exitSelection()
            onShowNotice(tr("recycle.restored_count", ids.size))
        }
    }

    fun executeHardDelete(ids: List<Long>) {
        if (ids.isEmpty()) return
        val targetTab = tab
        scope.launch {
            when (targetTab) {
                0 -> masterRepo.hardDeleteDetails(ids)
                1 -> masterRepo.hardDeleteAccounts(ids)
                else -> masterRepo.hardDeleteBooks(ids)
            }
            exitSelection()
            onShowNotice(tr("common.deleted_count", ids.size))
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = pageBackground,
        topBar = {
            if (selectionMode) {
                StarroadTopAppBar(
                    title = tr("recycle.selected_count", selectedIds.size),
                    expandable = false,
                    glass = blurActive,
                    pageBackground = pageBackground,
                    backdrop = pageBackdrop,
                    isContentScrolled = scrollController.isScrolled,
                    scrollBehavior = scrollController.scrollBehavior,
                    navigationIcon = {
                        TopBarIconButton(
                            onClick = { exitSelection() },
                            icon = iconClose,
                            contentDescription = tr("common.cancel"),
                        )
                    },
                    actions = {
                        TopBarIconButton(
                            onClick = {
                                selectedIds = if (allSelected) emptySet() else currentIds
                            },
                            icon = iconSelectAll,
                            contentDescription = tr(if (allSelected) "common.deselect_all" else "common.select_all"),
                        )
                    },
                )
            } else {
                StarroadTopAppBar(
                    title = tr("more.recycle"),
                    glass = blurActive,
                    pageBackground = pageBackground,
                    backdrop = pageBackdrop,
                    isContentScrolled = scrollController.isScrolled,
                    scrollBehavior = scrollController.scrollBehavior,
                    navigationIcon = {
                        TopBarIconButton(onClick = onBack, icon = iconBack, contentDescription = tr("common.back"))
                    },
                    actions = {
                        if (currentIds.isNotEmpty()) {
                            TopBarIconButton(
                                onClick = {
                                    selectionMode = true
                                    selectedIds = emptySet()
                                },
                                icon = iconSelectAll,
                                contentDescription = tr("recycle.multi_select"),
                            )
                        }
                    },
                )
            }
        },
        bottomBar = {
            if (selectionMode) {
                val hasSelection = selectedIds.isNotEmpty()
                Surface(
                    color = MiuixTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(
                            onClick = { showRestoreConfirm = true },
                            enabled = hasSelection,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColorsPrimary(),
                        ) {
                            Icon(
                                imageVector = iconRefresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = tr("recycle.restore"),
                                maxLines = 1,
                            )
                        }
                        Button(
                            onClick = { showHardDeleteConfirm = true },
                            enabled = hasSelection,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                color = MiuixTheme.colorScheme.error,
                                contentColor = MiuixTheme.colorScheme.onError,
                            ),
                        ) {
                            Icon(
                                imageVector = iconDelete,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = tr("recycle.hard_delete"),
                                maxLines = 1,
                            )
                        }
                    }
                }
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
                        bottom = pageBottomPadding(innerPadding, 28.dp),
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item(key = "recycle_tabs") {
                        SegmentedTypeRow(
                            tabs = listOf(
                                tr("recycle.tab_details"),
                                tr("recycle.tab_accounts"),
                                tr("recycle.tab_books"),
                            ),
                            selectedIndex = tab,
                            onSelect = { next ->
                                if (next != tab) {
                                    tab = next
                                    exitSelection()
                                }
                            },
                        )
                    }

                    val isEmpty = when (tab) {
                        0 -> deletedDetails.isEmpty()
                        1 -> deletedAccounts.isEmpty()
                        else -> deletedBooks.isEmpty()
                    }
                    if (isEmpty) {
                        item(key = "recycle_empty") {
                            Card(Modifier.fillMaxWidth(), cornerRadius = AppCardRadius) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(28.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    ColoredSymbolBadge(
                                        icon = iconDelete,
                                        color = MiuixTheme.colorScheme.tertiaryContainer,
                                        tint = MiuixTheme.colorScheme.onTertiaryContainer,
                                        sizeDp = 44,
                                        iconSizeDp = 24,
                                        cornerDp = 12,
                                    )
                                    Text(
                                        text = tr("recycle.empty"),
                                        style = MiuixTheme.textStyles.body2,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    )
                                }
                            }
                        }
                    } else {
                        when (tab) {
                            0 -> items(deletedDetails.size, key = { "detail_${deletedDetails[it].id}" }) { idx ->
                                val d = deletedDetails[idx]
                                val code = currencies[d.currencyId]?.code ?: "CNY"
                                val selected = d.id in selectedIds
                                Card(Modifier.fillMaxWidth(), cornerRadius = AppCardRadius, insideMargin = PaddingValues(0.dp)) {
                                    DetailListRow(
                                        detail = d,
                                        accountName = accountNames[d.accountId],
                                        account2Name = accountNames[d.account2Id],
                                        bookPrefix = bookNames[d.bookId],
                                        memberNames = memberNames,
                                        currencyCode = code,
                                        amountsHidden = false,
                                        dataDisplay = dataDisplay,
                                        showDateInRow = true,
                                        selectionMode = selectionMode,
                                        selected = selected,
                                        onClick = { handleRowTap(d.id) },
                                        onLongClick = { handleRowLongPress(d.id) },
                                    )
                                }
                            }
                            1 -> items(deletedAccounts.size, key = { "account_${deletedAccounts[it].id}" }) { idx ->
                                val a = deletedAccounts[idx]
                                val selected = a.id in selectedIds
                                Card(Modifier.fillMaxWidth(), cornerRadius = AppCardRadius, insideMargin = PaddingValues(0.dp)) {
                                    RecycleSelectableRow(
                                        title = a.name,
                                        summary = currencies[a.currencyId]?.code ?: "CNY",
                                        selectionMode = selectionMode,
                                        selected = selected,
                                        onClick = { handleRowTap(a.id) },
                                        onLongClick = { handleRowLongPress(a.id) },
                                    )
                                }
                            }
                            else -> items(deletedBooks.size, key = { "book_${deletedBooks[it].id}" }) { idx ->
                                val b = deletedBooks[idx]
                                val selected = b.id in selectedIds
                                Card(Modifier.fillMaxWidth(), cornerRadius = AppCardRadius, insideMargin = PaddingValues(0.dp)) {
                                    RecycleSelectableRow(
                                        title = b.name,
                                        summary = currencies[b.currencyId]?.code ?: "CNY",
                                        selectionMode = selectionMode,
                                        selected = selected,
                                        onClick = { handleRowTap(b.id) },
                                        onLongClick = { handleRowLongPress(b.id) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    AppConfirmDialog(
        show = showRestoreConfirm,
        title = tr("recycle.restore_confirm_title"),
        summary = tr("recycle.restore_confirm_summary", selectedIds.size),
        confirmText = tr("recycle.restore"),
        destructive = false,
        onConfirm = {
            showRestoreConfirm = false
            executeRestore(selectedIds.toList())
        },
        onDismissRequest = { showRestoreConfirm = false },
    )

    AppConfirmDialog(
        show = showHardDeleteConfirm,
        title = tr("recycle.hard_delete_title"),
        summary = tr("recycle.hard_delete_batch_summary", selectedIds.size),
        confirmText = tr("recycle.hard_delete"),
        destructive = true,
        onConfirm = {
            showHardDeleteConfirm = false
            executeHardDelete(selectedIds.toList())
        },
        onDismissRequest = { showHardDeleteConfirm = false },
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RecycleSelectableRow(
    title: String,
    summary: String,
    selectionMode: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            ),
    ) {
        BasicComponent(
            title = title,
            summary = summary,
            startAction = if (selectionMode) {
                {
                    Checkbox(
                        state = ToggleableState(selected),
                        onClick = onClick,
                    )
                }
            } else {
                null
            },
            onClick = null,
        )
    }
}
