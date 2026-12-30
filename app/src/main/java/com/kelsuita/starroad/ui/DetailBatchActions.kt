package com.kelsuita.starroad.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kelsuita.starroad.InterceptBack
import com.kelsuita.starroad.data.DetailBatchBarIds
import com.kelsuita.starroad.data.Languages
import com.kelsuita.starroad.data.db.AccountEntity
import com.kelsuita.starroad.data.db.BookEntity
import com.kelsuita.starroad.data.db.CurrencyEntity
import com.kelsuita.starroad.data.db.DetailEntity
import com.kelsuita.starroad.data.db.ShopEntity
import com.kelsuita.starroad.data.db.TagEntity
import com.kelsuita.starroad.data.repo.DetailRepository
import com.kelsuita.starroad.data.tr
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassDropdownPopup
import top.yukonga.miuix.kmp.glass.GlassNavigationBarDefaults
import top.yukonga.miuix.kmp.glass.GlassPopupDefaults
import top.yukonga.miuix.kmp.glass.GlassPopupItem
import top.yukonga.miuix.kmp.glass.GlassPopupSizing
import top.yukonga.miuix.kmp.glass.glassPanel
import top.yukonga.miuix.kmp.glass.glassPress
import top.yukonga.miuix.kmp.material.GlassShadows
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.MiuixPopupUtils.Companion.PopupLayout

private const val DETAIL_BATCH_MORE_ID = "more"
private const val DETAIL_BATCH_BAR_MAX_WIDTH_DP = 500f
private const val DETAIL_BATCH_BAR_MAX_ITEM_WIDTH_DP = 72f
private const val DETAIL_BATCH_BAR_MIN_WIDTH_DP = 120f
private const val DETAIL_BATCH_BAR_OUTER_HORIZONTAL_DP = 40f
private const val DETAIL_BATCH_BAR_INNER_HORIZONTAL_DP = 12f
private const val DETAIL_BATCH_BAR_MIN_ITEM_DP = 54f

/**
 * 按悬浮底栏实际可用宽度（已扣除左右 20dp 外边距）计算最多可常驻的操作数量。
 * 宽屏/横屏/平板下底栏最多可扩展到 500dp，因此可容纳更多常驻项；同时始终预留 1 格给「更多」。
 */
internal fun detailBatchMaxPinnedCountForAvailableWidth(barAvailableWidth: Dp): Int {
    val barWidth = minOf(barAvailableWidth.value, DETAIL_BATCH_BAR_MAX_WIDTH_DP).coerceAtLeast(0f)
    val slots = ((barWidth - DETAIL_BATCH_BAR_INNER_HORIZONTAL_DP) / DETAIL_BATCH_BAR_MIN_ITEM_DP).toInt()
    return (slots - 1).coerceAtLeast(1)
}

@Stable
internal class DetailBatchSelectionState(
    val linkNameState: TextFieldState,
) {
    var selectionMode by mutableStateOf(false)
    var selectedIds by mutableStateOf<Set<Long>>(emptySet())
    var showBatchEditSheet by mutableStateOf(false)
    var showDeleteConfirm by mutableStateOf(false)
    var showMergeConfirm by mutableStateOf(false)
    var showLinkDialog by mutableStateOf(false)

    fun enter(id: Long) {
        selectionMode = true
        selectedIds = setOf(id)
    }

    fun toggle(id: Long) {
        selectedIds = if (id in selectedIds) selectedIds - id else selectedIds + id
    }

    fun selectAll(ids: Collection<Long>) {
        val all = ids.toSet()
        selectedIds = if (all.isNotEmpty() && selectedIds.containsAll(all)) emptySet() else all
    }

    fun exit() {
        selectionMode = false
        selectedIds = emptySet()
        showBatchEditSheet = false
        showDeleteConfirm = false
        showMergeConfirm = false
        showLinkDialog = false
    }
}

@Composable
internal fun rememberDetailBatchSelectionState(): DetailBatchSelectionState {
    val linkNameState = rememberTextFieldState()
    return remember(linkNameState) { DetailBatchSelectionState(linkNameState) }
}

@Composable
internal fun DetailBatchBackHandler(state: DetailBatchSelectionState) {
    InterceptBack(enabled = state.selectionMode) { state.exit() }
    AppBackHandler(enabled = state.selectionMode) { state.exit() }
}

internal data class DetailBatchActionItem(
    val id: String,
    val title: String,
    val icon: ImageVector,
    val enabled: Boolean,
    val badgeColor: Color,
    val summary: String? = null,
    val onClick: () -> Unit,
)

internal data class DetailBatchActionSet(
    val barItems: List<DetailBatchActionItem>,
    val moreItems: List<DetailBatchActionItem>,
)

@Composable
internal fun rememberDetailBatchActionSet(
    state: DetailBatchSelectionState,
    detailRepository: DetailRepository?,
    selectedDetails: List<DetailEntity>,
    validLinkIds: Set<Long>,
    pinnedActions: List<String>,
    onEditSingle: (Long) -> Unit,
    onShowNotice: (String) -> Unit,
    extraMoreActions: List<DetailBatchActionItem> = emptyList(),
    includeMerge: Boolean = true,
    includeLink: Boolean = true,
    includeReconcile: Boolean = true,
    includeUnlink: Boolean = true,
): DetailBatchActionSet {
    val scope = rememberCoroutineScope()
    val selected = selectedDetails
    val single = selected.singleOrNull()
    val count = selected.size
    // Read the language state so action labels recompose when the user switches language.
    val language = Languages.current
    @Suppress("UNUSED_VARIABLE")
    val languageRead = language

    val singleOnly = tr("detail.batch.single_only")
    val editEnabled = count > 0
    val copyEnabled = count == 1 && single != null && single.detailType != 4
    val refundEnabled = count == 1 && single != null && single.detailType == 0 && single.isPre == 0 &&
        (single.amountCents - single.refundAmountCents) > 0L
    val deleteEnabled = count > 0

    val editAction = DetailBatchActionItem(
        id = DetailBatchBarIds.EDIT,
        title = tr("detail.batch.short_edit"),
        icon = iconEdit,
        enabled = editEnabled,
        badgeColor = SettingsAccents.Green,
        onClick = {
            if (count == 1 && single != null) {
                val id = single.id
                state.exit()
                onEditSingle(id)
            } else {
                state.showBatchEditSheet = true
            }
        },
    )
    val copyAction = DetailBatchActionItem(
        id = DetailBatchBarIds.COPY,
        title = tr("detail.long_press.copy"),
        icon = iconCopy,
        enabled = copyEnabled,
        badgeColor = SettingsAccents.Teal,
        summary = if (copyEnabled) null else if (count != 1) singleOnly else null,
        onClick = {
            val d = single
            if (d != null && detailRepository != null) {
                scope.launch {
                    val newId = detailRepository.duplicateDetail(d.id)
                    if (newId > 0L) {
                        onShowNotice(tr("detail.long_press.copied"))
                        state.exit()
                    }
                }
            }
        },
    )
    val refundAction = DetailBatchActionItem(
        id = DetailBatchBarIds.REFUND,
        title = tr("detail.long_press.refund"),
        icon = iconRefresh,
        enabled = refundEnabled,
        badgeColor = SettingsAccents.Orange,
        summary = if (refundEnabled) null else if (count != 1) singleOnly else tr("detail.batch.refund_unavailable"),
        onClick = {
            if (refundEnabled && single != null) {
                val id = single.id
                state.exit()
                onEditSingle(id)
            }
        },
    )
    val deleteAction = DetailBatchActionItem(
        id = DetailBatchBarIds.DELETE,
        title = tr("detail.batch.short_delete"),
        icon = iconDelete,
        enabled = deleteEnabled,
        badgeColor = SettingsAccents.Red,
        onClick = { state.showDeleteConfirm = true },
    )

    val mergeAction = if (includeMerge) {
        val canCombine = count >= 2
        DetailBatchActionItem(
            id = DetailBatchBarIds.MERGE,
            title = tr("detail.batch.short_merge"),
            icon = iconMoveBook,
            enabled = canCombine,
            badgeColor = SettingsAccents.Blue,
            summary = if (canCombine) null else tr("detail.batch.need_two_items"),
            onClick = { state.showMergeConfirm = true },
        )
    } else {
        null
    }
    val linkAction = if (includeLink) {
        val canCombine = count >= 2
        DetailBatchActionItem(
            id = DetailBatchBarIds.LINK,
            title = tr("detail.batch.short_link"),
            icon = iconLink,
            enabled = canCombine,
            badgeColor = SettingsAccents.Purple,
            summary = if (canCombine) null else tr("detail.batch.need_two_items"),
            onClick = {
                state.linkNameState.setTextAndPlaceCursorAtEnd(tr("detail.link.title"))
                state.showLinkDialog = true
            },
        )
    } else {
        null
    }
    val reconcileAction = if (includeReconcile) {
        val canReconcile = count >= 1
        DetailBatchActionItem(
            id = DetailBatchBarIds.RECONCILE,
            title = tr("detail.batch.short_reconcile"),
            icon = iconReconcile,
            enabled = canReconcile,
            badgeColor = SettingsAccents.Teal,
            summary = if (canReconcile) tr("detail.batch.reconcile_sub") else singleOnly,
            onClick = {
                if (detailRepository != null && selected.isNotEmpty()) {
                    val ids = selected.map { it.id }
                    scope.launch {
                        val updated = detailRepository.toggleReconciled(ids)
                        state.exit()
                        onShowNotice(tr("detail.list.reconcile_done", updated))
                    }
                }
            },
        )
    } else {
        null
    }
    val unlinkAction = if (includeUnlink) {
        val linked = single != null && single.linkId > 0L && single.linkId in validLinkIds
        val unlinkEnabled = count == 1 && linked
        DetailBatchActionItem(
            id = DetailBatchBarIds.UNLINK,
            title = tr("detail.long_press.unlink"),
            icon = iconLink,
            enabled = unlinkEnabled,
            badgeColor = SettingsAccents.Purple,
            summary = if (unlinkEnabled) null else if (count != 1) singleOnly else tr("detail.batch.unlink_unavailable"),
            onClick = {
                if (unlinkEnabled && single != null && detailRepository != null) {
                    scope.launch {
                        detailRepository.unlinkDetails(setOf(single.id))
                        state.exit()
                        onShowNotice(tr("detail.long_press.unlinked"))
                    }
                }
            },
        )
    } else {
        null
    }

    val availableActions = linkedMapOf(
        DetailBatchBarIds.EDIT to editAction,
        DetailBatchBarIds.COPY to copyAction,
        DetailBatchBarIds.REFUND to refundAction,
        DetailBatchBarIds.DELETE to deleteAction,
    ).apply {
        mergeAction?.let { put(it.id, it) }
        linkAction?.let { put(it.id, it) }
        reconcileAction?.let { put(it.id, it) }
        extraMoreActions.forEach { put(it.id, it) }
        unlinkAction?.let { put(it.id, it) }
    }
    val pinnedSet = pinnedActions.toSet()
    val barPinned = pinnedActions.mapNotNull { availableActions[it] }
    val moreActions = availableActions.values.filter { it.id !in pinnedSet }

    val moreItem = DetailBatchActionItem(
        id = DETAIL_BATCH_MORE_ID,
        title = tr("common.more"),
        icon = iconMoreCircle,
        enabled = true,
        badgeColor = SettingsAccents.Gray,
        onClick = {},
    )

    return DetailBatchActionSet(
        barItems = if (moreActions.isEmpty()) barPinned else barPinned + moreItem,
        moreItems = moreActions,
    )
}

@Composable
internal fun DetailBatchActionBar(
    items: List<DetailBatchActionItem>,
    moreItems: List<DetailBatchActionItem> = emptyList(),
    backdrop: Backdrop?,
    visible: Boolean,
    modifier: Modifier = Modifier,
    bottomOffset: Dp = 0.dp,
) {
    var showMoreMenu by remember { mutableStateOf(false) }
    var moreAnchorBounds by remember { mutableStateOf(Rect.Zero) }
    val density = LocalDensity.current
    val morePopupMounted = remember { mutableStateOf(false) }
    LaunchedEffect(visible) {
        if (!visible) showMoreMenu = false
    }
    LaunchedEffect(showMoreMenu) {
        if (showMoreMenu) {
            morePopupMounted.value = true
        } else if (morePopupMounted.value) {
            delay(350)
            if (!showMoreMenu) morePopupMounted.value = false
        }
    }
    LaunchedEffect(morePopupMounted.value) {
        if (!morePopupMounted.value) showMoreMenu = false
    }

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val barAvailableWidth = (maxWidth - DETAIL_BATCH_BAR_OUTER_HORIZONTAL_DP.dp).coerceAtLeast(0.dp)
        val maxPinned = detailBatchMaxPinnedCountForAvailableWidth(barAvailableWidth)
        val pinnedItems = items.filter { it.id != DETAIL_BATCH_MORE_ID }
        val overflowPinned = pinnedItems.drop(maxPinned)
        val moreTemplate = items.firstOrNull { it.id == DETAIL_BATCH_MORE_ID }
        val effectivePinned = pinnedItems.take(maxPinned)
        val hasMore = moreTemplate != null || overflowPinned.isNotEmpty()
        val moreButton = moreTemplate ?: DetailBatchActionItem(
            id = DETAIL_BATCH_MORE_ID,
            title = tr("common.more"),
            icon = iconMoreCircle,
            enabled = true,
            badgeColor = SettingsAccents.Gray,
            onClick = {},
        )
        val effectiveItems = if (hasMore) effectivePinned + moreButton else effectivePinned
        val effectiveMoreItems = (overflowPinned + moreItems).distinctBy { it.id }
        val desiredWidth = minOf(
            barAvailableWidth,
            DETAIL_BATCH_BAR_MAX_WIDTH_DP.dp,
            maxOf(
                (DETAIL_BATCH_BAR_INNER_HORIZONTAL_DP + effectiveItems.size * DETAIL_BATCH_BAR_MAX_ITEM_WIDTH_DP).dp,
                DETAIL_BATCH_BAR_MIN_WIDTH_DP.dp,
            ),
        )
        LaunchedEffect(hasMore) {
            if (!hasMore) showMoreMenu = false
        }

        AnimatedVisibility(
            visible = visible && effectiveItems.isNotEmpty(),
            enter = slideInVertically(animationSpec = tween(DETAIL_BATCH_BAR_ANIM_MS)) { it / 2 } +
                fadeIn(animationSpec = tween(DETAIL_BATCH_BAR_ANIM_MS)),
            exit = slideOutVertically(animationSpec = tween(DETAIL_BATCH_BAR_ANIM_MS)) { it / 2 } +
                fadeOut(animationSpec = tween(DETAIL_BATCH_BAR_ANIM_MS)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(
                        start = (DETAIL_BATCH_BAR_OUTER_HORIZONTAL_DP / 2).dp,
                        end = (DETAIL_BATCH_BAR_OUTER_HORIZONTAL_DP / 2).dp,
                        bottom = 10.dp + bottomOffset,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                val shape = GlassNavigationBarDefaults.shape()
                val material = GlassNavigationBarDefaults.material()
                val stroke = GlassNavigationBarDefaults.stroke()
                val fallback = Modifier.squircleSurface(MiuixTheme.colorScheme.surfaceContainer, 27.dp)
                Box(
                    modifier = Modifier
                        .width(desiredWidth)
                        .height(54.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .then(
                                if (backdrop != null) {
                                    Modifier.glassPanel(
                                        backdrop = backdrop,
                                        shape = shape,
                                        material = material,
                                        stroke = stroke,
                                        shadow = GlassShadows.Float,
                                        shading = true,
                                        fallback = fallback,
                                    )
                                } else {
                                    fallback
                                },
                            ),
                    )
                    Row(
                        modifier = Modifier
                            .matchParentSize()
                            .padding(horizontal = (DETAIL_BATCH_BAR_INNER_HORIZONTAL_DP / 2).dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        effectiveItems.forEach { item ->
                            if (item.id == DETAIL_BATCH_MORE_ID) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                ) {
                                    val interaction = remember { MutableInteractionSource() }
                                    DetailBatchBarButton(
                                        item = item,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .onGloballyPositioned { coordinates ->
                                                moreAnchorBounds = coordinates.boundsInWindow()
                                            },
                                        interaction = interaction,
                                        onClick = { showMoreMenu = !showMoreMenu },
                                    )
                                }
                            } else {
                                val interaction = remember(item.id) { MutableInteractionSource() }
                                DetailBatchBarButton(
                                    item = item,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                    interaction = interaction,
                                    onClick = item.onClick,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (morePopupMounted.value && moreAnchorBounds != Rect.Zero) {
            val gap = with(density) { 8.dp.toPx() }
            val popupBottom = (moreAnchorBounds.top - gap).coerceAtLeast(0f)
            // Miuix 的弹窗定位会把面板底边贴到锚点底边（从而覆盖底部操作栏）。
            // 这里把锚点收窄到操作栏上方 12dp，并把 top 放到栏底，强制面板完整展开在操作栏上方。
            val popupAnchorBounds = Rect(
                left = moreAnchorBounds.left,
                top = moreAnchorBounds.bottom,
                right = moreAnchorBounds.right,
                bottom = popupBottom,
            )
            PopupLayout(
                visible = morePopupMounted,
                enableWindowDim = false,
                enableBackHandler = false,
                enterTransition = EnterTransition.None,
                exitTransition = ExitTransition.None,
            ) {
                Box(Modifier.fillMaxSize()) {
                    GlassDropdownPopup(
                        show = showMoreMenu,
                        onDismissRequest = { showMoreMenu = false },
                        anchorBounds = popupAnchorBounds,
                        backdrop = backdrop,
                    ) {
                        effectiveMoreItems.forEach { menuItem ->
                            GlassPopupItem(
                                text = menuItem.title,
                                summary = menuItem.summary,
                                icon = menuItem.icon,
                                enabled = menuItem.enabled,
                                onClick = {
                                    showMoreMenu = false
                                    menuItem.onClick()
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

internal const val DETAIL_BATCH_BAR_ANIM_MS = 220

/** 批量操作栏完全退场后再淡入并缩放显示 FAB，避免与收回中的悬浮底栏重叠。 */
@Composable
internal fun DetailBatchFabReveal(
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    var shown by remember { mutableStateOf(visible) }
    LaunchedEffect(visible) {
        if (!visible) {
            shown = false
        } else {
            if (!shown) delay((DETAIL_BATCH_BAR_ANIM_MS + 20).toLong())
            shown = true
        }
    }
    AnimatedVisibility(
        visible = shown,
        enter = fadeIn(animationSpec = tween(220)) +
            scaleIn(initialScale = 0.82f, animationSpec = tween(220)),
        exit = fadeOut(animationSpec = tween(90)) +
            scaleOut(targetScale = 0.82f, animationSpec = tween(90)),
        modifier = modifier,
    ) {
        content()
    }
}

@Composable
private fun DetailBatchBarButton(
    item: DetailBatchActionItem,
    modifier: Modifier,
    interaction: MutableInteractionSource,
    onClick: () -> Unit,
    iconModifier: Modifier = Modifier,
) {
    val contentColor = if (item.enabled) {
        MiuixTheme.colorScheme.onSurface
    } else {
        MiuixTheme.colorScheme.disabledOnSecondaryVariant
    }
    Column(
        modifier = modifier
            .clip(CircleShape)
            .glassPress(interaction, enabled = item.enabled)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = item.enabled,
                role = Role.Button,
                onClick = onClick,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = item.icon,
            contentDescription = item.title,
            tint = contentColor,
            modifier = Modifier
                .size(25.dp)
                .then(iconModifier),
        )
        Text(
            text = item.title,
            style = MiuixTheme.textStyles.footnote2.copy(fontWeight = FontWeight.Medium),
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Clip,
        )
    }
}

@Composable
private fun DetailBatchBarItemContent(
    item: DetailBatchActionItem,
    modifier: Modifier = Modifier,
) {
    val contentColor = if (item.enabled) {
        MiuixTheme.colorScheme.onSurface
    } else {
        MiuixTheme.colorScheme.disabledOnSecondaryVariant
    }
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = item.icon,
            contentDescription = item.title,
            tint = contentColor,
            modifier = Modifier.size(25.dp),
        )
        Text(
            text = item.title,
            style = MiuixTheme.textStyles.footnote2.copy(fontWeight = FontWeight.Medium),
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Clip,
        )
    }
}

@Composable
private fun DetailBatchMoreMenuItem(
    item: DetailBatchActionItem,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressedColor = GlassPopupDefaults.itemPressedColor()
    val pressFill by animateColorAsState(
        targetValue = if (pressed) pressedColor else Color.Transparent,
        animationSpec = if (pressed) snap() else tween(durationMillis = 150),
        label = "batchMoreItemPress",
    )
    val contentColor = if (item.enabled) {
        MiuixTheme.colorScheme.onSurfaceContainer
    } else {
        MiuixTheme.colorScheme.disabledOnSecondaryVariant
    }
    val summaryColor = if (item.enabled) {
        MiuixTheme.colorScheme.onSurfaceContainerVariant
    } else {
        MiuixTheme.colorScheme.disabledOnSecondaryVariant
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = GlassPopupDefaults.ItemMinHeight)
            .padding(horizontal = GlassPopupDefaults.ItemPressInset)
            .squircleClip(GlassPopupDefaults.ItemPressRadius)
            .drawBehind {
                drawRoundRect(
                    color = pressFill,
                    cornerRadius = CornerRadius(GlassPopupDefaults.ItemPressRadius.toPx()),
                )
            }
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = item.enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(
                horizontal = GlassPopupDefaults.ItemPaddingHorizontal - GlassPopupDefaults.ItemPressInset,
                vertical = GlassPopupDefaults.ItemPaddingVertical,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ColoredSymbolBadge(
            icon = item.icon,
            color = if (item.enabled) item.badgeColor else SettingsAccents.Gray,
            sizeDp = 24,
            iconSizeDp = 13,
            cornerDp = 7,
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                fontSize = MiuixTheme.textStyles.body1.fontSize,
                fontWeight = FontWeight.Medium,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (item.summary != null) {
                Text(
                    text = item.summary,
                    style = MiuixTheme.textStyles.body2,
                    color = summaryColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
internal fun DetailBatchOverlays(
    state: DetailBatchSelectionState,
    actionSet: DetailBatchActionSet,
    detailRepository: DetailRepository?,
    books: List<BookEntity>,
    accounts: List<AccountEntity>,
    tags: List<TagEntity>,
    shops: List<ShopEntity>,
    currentBookId: Long,
    onShowNotice: (String) -> Unit,
    onOpenLink: (Long, Long?) -> Unit,
) {
    val scope = rememberCoroutineScope()

    AppConfirmDialog(
        show = state.showDeleteConfirm,
        title = tr("detail.list.delete_confirm_title"),
        summary = tr("detail.list.delete_confirm_message", state.selectedIds.size),
        confirmText = tr("common.delete"),
        destructive = true,
        onConfirm = {
            state.showDeleteConfirm = false
            val ids = state.selectedIds
            if (detailRepository != null && ids.isNotEmpty()) {
                scope.launch {
                    detailRepository.softDeleteDetails(ids)
                    state.exit()
                    onShowNotice(tr("common.deleted_count", ids.size))
                }
            }
        },
        onDismissRequest = { state.showDeleteConfirm = false },
    )

    AppConfirmDialog(
        show = state.showMergeConfirm,
        title = tr("detail.list.merge_confirm_title"),
        summary = tr("detail.list.merge_confirm_message", (state.selectedIds.size - 1).coerceAtLeast(0)),
        confirmText = tr("detail.list.action_merge"),
        onConfirm = {
            state.showMergeConfirm = false
            val ids = state.selectedIds
            if (detailRepository != null && ids.size >= 2) {
                scope.launch {
                    val ok = detailRepository.mergeDetails(ids)
                    onShowNotice(tr(if (ok) "detail.list.merge_done" else "detail.list.merge_incompatible"))
                    if (ok) state.exit()
                }
            }
        },
        onDismissRequest = { state.showMergeConfirm = false },
    )

    AppDialog(
        show = state.showLinkDialog,
        title = tr("detail.link.create_dialog_title"),
        summary = tr("detail.link.create_dialog_summary", state.selectedIds.size),
        onDismissRequest = { state.showLinkDialog = false },
    ) {
        SheetTextField(
            state = state.linkNameState,
            label = tr("detail.link.create_name_hint"),
            useLabelAsPlaceholder = true,
            lineLimits = TextFieldLineLimits.SingleLine,
            modifier = Modifier.fillMaxWidth(),
        )
        androidx.compose.foundation.layout.Spacer(Modifier.height(12.dp))
        DialogActionRow(
            onDismiss = { state.showLinkDialog = false },
            onConfirm = {
                val ids = state.selectedIds
                val name = state.linkNameState.text.toString().trim().ifBlank { tr("detail.link.title") }
                state.showLinkDialog = false
                if (detailRepository != null && ids.isNotEmpty()) {
                    scope.launch {
                        val newLinkId = detailRepository.linkDetails(ids, name)
                        if (newLinkId != null) {
                            state.exit()
                            onShowNotice(tr("detail.list.link_done"))
                            onOpenLink(newLinkId, null)
                        } else {
                            onShowNotice(tr("detail.list.link_failed"))
                        }
                    }
                }
            },
        )
    }

    BatchEditSheet(
        show = state.showBatchEditSheet,
        count = state.selectedIds.size,
        accounts = accounts.filter { it.isDeleted == 0 },
        tags = tags.filter { it.isDeleted == 0 },
        shops = shops.filter { it.isDeleted == 0 },
        books = books.filter { it.isDeleted == 0 },
        currentBookId = currentBookId,
        onApply = { accountId, tagId, clearTag, shopId, clearShop, remark, isNotInclude, targetBookId ->
            val ids = state.selectedIds
            state.showBatchEditSheet = false
            if (detailRepository != null && ids.isNotEmpty()) {
                scope.launch {
                    val hasFieldChanges = accountId != null || tagId != null || clearTag ||
                        shopId != null || clearShop || remark != null || isNotInclude != null
                    val updated = if (hasFieldChanges) {
                        detailRepository.batchUpdateDetails(
                            ids = ids,
                            accountId = accountId,
                            tagId = tagId,
                            clearTag = clearTag,
                            shopId = shopId,
                            clearShop = clearShop,
                            remark = remark,
                            isNotInclude = isNotInclude,
                        )
                    } else {
                        0
                    }
                    var notice = tr("detail.batch.saved_count", updated)
                    if (targetBookId != null) {
                        val result = detailRepository.moveDetailsToBook(ids, targetBookId)
                        notice = when {
                            result.failed > 0 -> tr("detail.list.move_book_partial", result.moved, result.failed)
                            result.moved > 0 -> tr("detail.list.move_book_success", result.moved)
                            else -> tr("detail.batch.saved_count", updated)
                        }
                    }
                    state.exit()
                    onShowNotice(notice)
                }
            }
        },
        onDismiss = { state.showBatchEditSheet = false },
    )
}