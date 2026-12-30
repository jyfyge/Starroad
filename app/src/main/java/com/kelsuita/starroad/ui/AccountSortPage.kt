package com.kelsuita.starroad.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import com.kelsuita.starroad.data.AccountPageModuleIds
import com.kelsuita.starroad.data.AccountingSettings
import com.kelsuita.starroad.data.db.AccountEntity
import com.kelsuita.starroad.data.db.AccountGroupEntity
import com.kelsuita.starroad.data.repo.MasterDataRepository
import com.kelsuita.starroad.data.tr
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

private data class AccountSortModule(
    val id: String,
    val title: String,
    val summary: String? = null,
    val group: AccountGroupEntity? = null,
    val enabled: Boolean = true,
)

@Composable
internal fun AccountSortPage(
    accounts: List<AccountEntity>,
    groups: List<AccountGroupEntity>,
    settings: AccountingSettings,
    onUpdateSettings: (AccountingSettings) -> Unit,
    masterRepo: MasterDataRepository,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val pageBackground = MiuixTheme.colorScheme.surface
    val blurActive = LocalBlurActive.current
    val pageBackdrop = rememberLayerBackdrop(backgroundColor = pageBackground)
    var isDragging by remember { mutableStateOf(false) }
    val scrollController = rememberLazyScrollController(canScroll = { !isDragging })

    val activeAccounts = remember(accounts) {
        accounts.filter { it.isDeleted == 0 }
    }
    val visibleAccounts = remember(activeAccounts) {
        activeAccounts.filter { it.isHidden == 0 }
    }
    val hiddenAccounts = remember(activeAccounts) {
        activeAccounts
            .filter { it.isHidden != 0 }
            .sortedWith(compareBy<AccountEntity> { it.sortOrder }.thenBy { it.id })
    }
    val groupedVisible = remember(visibleAccounts, groups, com.kelsuita.starroad.data.Languages.current) {
        val persistedMap = groups.associateBy { it.id }
        val byType = visibleAccounts.groupBy { it.type }
        byType.keys.map { type ->
            val key = accountGroupKeyForType(type)
            val groupEntity = persistedMap[key] ?: AccountGroupEntity(
                id = key,
                name = accountTypeLabel(type, groups),
                sortOrder = type.toLong() + 1000L,
            )
            val items = byType[type].orEmpty()
                .sortedWith(compareBy<AccountEntity> { it.sortOrder }.thenBy { it.id })
            groupEntity to items
        }.sortedWith(compareBy<Pair<AccountGroupEntity, List<AccountEntity>>> { it.first.sortOrder }.thenBy { it.first.id })
    }
    val effectiveGroups = remember(groupedVisible) { groupedVisible.map { it.first } }
    val orderedGroupModules = remember(
        effectiveGroups,
        groupedVisible,
        settings.accountModuleOrder,
        settings.accountListDisplay.showCover,
        settings.reimburseShowOnAccount,
        com.kelsuita.starroad.data.Languages.current,
    ) {
        AccountPageModuleIds.normalize(settings.accountModuleOrder, effectiveGroups.map { it.id })
            .mapNotNull { id ->
            when (id) {
                AccountPageModuleIds.COVER -> AccountSortModule(
                    id = id,
                    title = tr("account.sort.module_cover"),
                    summary = tr("account.sort.module_cover_summary"),
                    enabled = settings.accountListDisplay.showCover,
                )
                AccountPageModuleIds.REIMBURSE -> AccountSortModule(
                    id = id,
                    title = tr("account.sort.module_reimburse"),
                    summary = tr("account.sort.module_reimburse_summary"),
                    enabled = settings.reimburseShowOnAccount,
                )
                else -> AccountPageModuleIds.groupId(id)?.let { gid ->
                    effectiveGroups.firstOrNull { it.id == gid }?.let { g ->
                        val count = groupedVisible.firstOrNull { it.first.id == g.id }?.second?.size ?: 0
                        AccountSortModule(
                            id = id,
                            title = g.name,
                            summary = tr("account.sort.group_count", count),
                            group = g,
                        )
                    }
                }
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = pageBackground,
        topBar = {
            StarroadTopAppBar(
                title = tr("account.sort.title"),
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
                    item(key = "sort_mode_card") {
                        Card(Modifier.fillMaxWidth(), cornerRadius = AppCardRadius, insideMargin = PaddingValues(0.dp)) {
                            AppDropdownPreference(
                                title = tr("account.sort.mode"),
                                items = listOf(
                                    tr("account.sort.mode_custom"),
                                    tr("account.sort.mode_balance_desc"),
                                    tr("account.sort.mode_balance_asc"),
                                ),
                                selectedIndex = settings.accountSortMode,
                                onSelectedIndexChange = { onUpdateSettings(settings.copy(accountSortMode = it)) },
                            )
                            SwitchPreference(
                                title = tr("account.sort.credit_auto"),
                                checked = settings.creditCardAutoSort,
                                onCheckedChange = { onUpdateSettings(settings.copy(creditCardAutoSort = it)) },
                            )
                        }
                    }

                    if (orderedGroupModules.isNotEmpty()) {
                        item(key = "sort_groups") {
                            CardSection(tr("account.sort.groups_section")) {
                                DragReorderCard(
                                    items = orderedGroupModules,
                                    itemKey = { it.id },
                                    showDividers = LocalDividerConfig.current.showAccount,
                                    onDraggingChange = { isDragging = it },
                                    onReorder = { ordered ->
                                        val nextOrder = AccountPageModuleIds.mergeVisibleReorder(
                                            previousOrder = settings.accountModuleOrder,
                                            reorderedVisible = ordered.map { it.id },
                                        )
                                        onUpdateSettings(settings.copy(accountModuleOrder = nextOrder))
                                        val orderedGroups = ordered.mapNotNull { it.group }
                                        if (orderedGroups.isNotEmpty()) {
                                            scope.launch { masterRepo.reorderAccountGroups(orderedGroups) }
                                        }
                                    },
                                ) { module, _ ->
                                    BasicComponent(
                                        title = module.title,
                                        summary = module.summary,
                                        endActions = {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                if (!module.enabled) {
                                                    Text(
                                                        text = tr("custom_home.mod_state_off"),
                                                        style = MiuixTheme.textStyles.footnote1,
                                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                                    )
                                                }
                                                Icon(iconDragHandle, null, tint = MiuixTheme.colorScheme.onSurfaceVariantActions)
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }

                    item(key = "sort_accounts_grouped") {
                        MiuixExpandableContent(expanded = settings.accountSortMode == 0 && (groupedVisible.isNotEmpty() || hiddenAccounts.isNotEmpty())) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                groupedVisible.forEach { (group, groupAccounts) ->
                                    if (groupAccounts.isNotEmpty()) {
                                        CardSection("${group.name} · ${tr("master.drag_hint")}") {
                                            DragReorderCard(
                                                items = groupAccounts,
                                                itemKey = { it.id },
                                                showDividers = LocalDividerConfig.current.showAccount,
                                                onDraggingChange = { isDragging = it },
                                                onReorder = { ordered ->
                                                    scope.launch { masterRepo.reorderAccounts(ordered.map { it.id }) }
                                                },
                                            ) { acc, _ ->
                                                BasicComponent(
                                                    title = acc.name,
                                                    startAction = {
                                                        AccountIconBadge(
                                                            account = acc,
                                                            sizeDp = 30,
                                                            cornerDp = 8,
                                                        )
                                                    },
                                                    endActions = {
                                                        Icon(iconDragHandle, null, tint = MiuixTheme.colorScheme.onSurfaceVariantActions)
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }
                                if (hiddenAccounts.isNotEmpty()) {
                                    CardSection("${tr("accounts.hidden_group")} · ${tr("master.drag_hint")}") {
                                        DragReorderCard(
                                            items = hiddenAccounts,
                                            itemKey = { it.id },
                                            showDividers = LocalDividerConfig.current.showAccount,
                                            onDraggingChange = { isDragging = it },
                                            onReorder = { ordered ->
                                                scope.launch { masterRepo.reorderAccounts(ordered.map { it.id }) }
                                            },
                                        ) { acc, _ ->
                                            BasicComponent(
                                                title = acc.name,
                                                summary = accountTypeLabel(acc.type, groups),
                                                startAction = {
                                                    AccountIconBadge(
                                                        account = acc,
                                                        sizeDp = 30,
                                                        cornerDp = 8,
                                                    )
                                                },
                                                endActions = {
                                                    Icon(iconDragHandle, null, tint = MiuixTheme.colorScheme.onSurfaceVariantActions)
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
    }
}
