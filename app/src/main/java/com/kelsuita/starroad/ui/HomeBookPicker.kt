package com.kelsuita.starroad.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kelsuita.starroad.data.db.BookEntity
import com.kelsuita.starroad.data.tr
import top.yukonga.miuix.kmp.basic.DropdownImpl
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.ListPopupColumn
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassPopupAnchor
import top.yukonga.miuix.kmp.glass.GlassPopupDefaults
import top.yukonga.miuix.kmp.glass.GlassPopupSizing
import top.yukonga.miuix.kmp.glass.GlassTransformPopup
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ExpandList
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.overlay.OverlayListPopup
import top.yukonga.miuix.kmp.symbol.SymbolWeights
import top.yukonga.miuix.kmp.symbol.rememberSymbolPainter
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.utils.overScrollVertical

/** Ledgers beyond this count open the searchable sheet instead of the anchored glass popup. */
internal const val HOME_BOOK_POPUP_LIMIT = 8

/** Text style shared by the pill trigger and its popup anchor copy. */
@Composable
private fun homeBookPillTextStyle(): TextStyle = MiuixTheme.textStyles.headline1.copy(
    fontWeight = FontWeight.Medium,
)

/**
 * Measures the pill trigger width for the official [top.yukonga.miuix.kmp.glass.GlassIconButton],
 * whose own size is fixed to its diameter unless constraints force a wider measure.
 */
@Composable
internal fun rememberHomeBookPillWidth(
    name: String,
    maxTextWidth: Dp = 180.dp,
): Dp {
    val textStyle = homeBookPillTextStyle()
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val maxTextWidthPx = with(density) { maxTextWidth.roundToPx() }
    val measuredTextWidthPx = remember(name, textStyle, textMeasurer, maxTextWidthPx) {
        textMeasurer.measure(
            text = AnnotatedString(name),
            style = textStyle,
            overflow = TextOverflow.Ellipsis,
            softWrap = false,
            maxLines = 1,
            constraints = Constraints(maxWidth = maxTextWidthPx),
        ).size.width
    }
    return with(density) {
        measuredTextWidthPx.toDp() + 13.dp + 22.dp + 7.dp + 4.dp + 18.dp + 10.dp
    }
}

/**
 * Foreground content of the home top-bar ledger pill: `[badge] 账本名 [chevron]`.
 * The glass surface is supplied by `GlassIconButton` inside a glass top bar.
 */
@Composable
internal fun HomeBookPillContent(
    name: String,
    modifier: Modifier = Modifier,
    maxTextWidth: Dp = 180.dp,
) {
    val isDark = MiuixTheme.colorScheme.surface.luminance() < 0.5f
    val chevronColor = MiuixTheme.colorScheme.onSurface.copy(alpha = if (isDark) 0.46f else 0.42f)
    Row(
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.padding(start = 13.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
    ) {
        ColoredSymbolBadge(
            icon = iconBook,
            color = MiuixTheme.colorScheme.primary,
            sizeDp = 22,
            iconSizeDp = 14,
            cornerDp = 6,
            tint = MiuixTheme.colorScheme.onPrimary,
        )
        Spacer(modifier = Modifier.width(7.dp))
        Text(
            text = name,
            style = homeBookPillTextStyle(),
            color = MiuixTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = maxTextWidth),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Icon(
            painter = rememberSymbolPainter(MiuixIcons.Symbol.ExpandList),
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = chevronColor,
        )
    }
}

/**
 * Home top-bar ledger pill used when blur is off (classic non-glass top bar).
 * Press feedback and click handling live on the caller's Box.
 */
@Composable
internal fun HomeBookPill(
    name: String,
    modifier: Modifier = Modifier,
    maxTextWidth: Dp = 180.dp,
) {
    Box(
        modifier = modifier.height(44.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        HomeBookPillContent(name = name, maxTextWidth = maxTextWidth)
    }
}

/**
 * Anchored glass popup listing the ledgers, used when there are at most [HOME_BOOK_POPUP_LIMIT] books.
 * Mirrors Eta's model switcher: the trigger pill morphs into a panel, the selected row turns primary
 * with a trailing checkmark, and the panel closes right after the checkmark visibly moves.
 */
@Composable
internal fun BoxScope.HomeBookPopup(
    show: Boolean,
    books: List<BookEntity>,
    currentBookId: Long,
    pendingBookId: Long?,
    anchor: GlassPopupAnchor,
    backdrop: Backdrop?,
    anchorContent: @Composable () -> Unit,
    onDismiss: () -> Unit,
    onSelect: (BookEntity) -> Unit,
) {
    GlassTransformPopup(
        show = show,
        onDismissRequest = onDismiss,
        anchor = anchor,
        backdrop = backdrop,
        anchorContent = anchorContent,
        sizing = GlassPopupSizing(
            minWidth = 248.dp,
            maxWidth = 300.dp,
            maxHeight = 380.dp,
        ),
        horizontalAlignment = Alignment.Start,
        cornerRadius = GlassPopupDefaults.CornerRadius,
        gap = 0.dp,
    ) {
        val selectedId = pendingBookId ?: currentBookId
        books.forEach { book ->
            BookPopupRow(
                name = book.name,
                selected = book.id == selectedId,
                onClick = { onSelect(book) },
            )
        }
    }
}

/**
 * Non-glass ledger menu used when blur is off: the official [OverlayListPopup] dropdown anchored
 * to the pill, so it plays Miuix's regular scale/clip reveal instead of the glass morph animation.
 */
@Composable
internal fun HomeBookDropdownPopup(
    show: Boolean,
    books: List<BookEntity>,
    currentBookId: Long,
    pendingBookId: Long?,
    onDismiss: () -> Unit,
    onSelect: (BookEntity) -> Unit,
) {
    val selectedId = pendingBookId ?: currentBookId
    OverlayListPopup(
        show = show,
        onDismissRequest = onDismiss,
        maxHeight = 380.dp,
    ) {
        ListPopupColumn {
            books.forEachIndexed { index, book ->
                val selected = book.id == selectedId
                key(book.id) {
                    DropdownImpl(
                        item = DropdownItem(
                            text = book.name,
                            icon = { iconModifier ->
                                // Apply the official icon cell modifier (26dp min cell + 12dp end gap).
                                Box(
                                    modifier = iconModifier,
                                    contentAlignment = Alignment.CenterStart,
                                ) {
                                    BookPickerBadge(
                                        selected = selected,
                                        sizeDp = 22,
                                        iconSizeDp = 13,
                                        cornerDp = 7,
                                    )
                                }
                            },
                        ),
                        optionSize = books.size,
                        isSelected = selected,
                        index = index,
                        onSelectedIndexChange = { onSelect(book) },
                    )
                }
            }
        }
    }
}

@Composable
internal fun BookPopupRow(
    name: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressedColor = GlassPopupDefaults.itemPressedColor()
    val pressFill by animateColorAsState(
        targetValue = if (pressed) pressedColor else Color.Transparent,
        animationSpec = if (pressed) snap() else tween(durationMillis = 150),
        label = "bookPopupRowPress",
    )
    val accent = MiuixTheme.colorScheme.primary
    val textColor = if (selected) accent else MiuixTheme.colorScheme.onSurfaceContainer
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = GlassPopupDefaults.ItemMinHeight)
            .padding(horizontal = GlassPopupDefaults.ItemPressInset)
            .drawBehind {
                drawRoundRect(
                    color = pressFill,
                    cornerRadius = CornerRadius(GlassPopupDefaults.ItemPressRadius.toPx()),
                )
            }
            .selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(
                horizontal = GlassPopupDefaults.ItemPaddingHorizontal - GlassPopupDefaults.ItemPressInset,
                vertical = GlassPopupDefaults.ItemPaddingVertical,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BookPickerBadge(selected = selected, sizeDp = 22, iconSizeDp = 13, cornerDp = 7)
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = name,
            fontSize = MiuixTheme.textStyles.body1.fontSize,
            fontWeight = FontWeight.Medium,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Icon(
            painter = rememberSymbolPainter(MiuixIcons.Symbol.Ok, weight = SymbolWeights.Max),
            contentDescription = null,
            modifier = Modifier
                .padding(start = GlassPopupDefaults.ItemIconGap)
                .size(GlassPopupDefaults.ItemTickSize),
            tint = if (selected) accent else Color.Transparent,
        )
    }
}

/**
 * Searchable ledger sheet used when the home page has more ledgers than [HOME_BOOK_POPUP_LIMIT],
 * styled after Eta's model picker sheet: search field on top, selected row tinted primary with a check.
 */
@Composable
internal fun HomeBookPickerSheet(
    show: Boolean,
    books: List<BookEntity>,
    currentBookId: Long,
    pendingBookId: Long?,
    onSelect: (BookEntity) -> Unit,
    onDismiss: () -> Unit,
) {
    val searchState = rememberTextFieldState()
    LaunchedEffect(show) {
        if (show) searchState.setTextAndPlaceCursorAtEnd("")
    }
    val query = searchState.text.toString().trim().lowercase()
    val filtered = remember(books, query) {
        if (query.isEmpty()) books else books.filter { it.name.lowercase().contains(query) }
    }
    AppBottomSheet(
        show = show,
        title = tr("picker.book.title"),
        progressiveBlur = false,
        onDismissRequest = onDismiss,
    ) { sheetPadding ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .sheetMaxHeight(0.62f)
                .padding(
                    top = sheetPadding.calculateTopPadding() + 4.dp,
                    bottom = sheetPadding.calculateBottomPadding() + 12.dp,
                    start = 12.dp,
                    end = 12.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SheetTextField(
                state = searchState,
                label = tr("picker.search_hint"),
                useLabelAsPlaceholder = true,
                lineLimits = TextFieldLineLimits.SingleLine,
                modifier = Modifier.fillMaxWidth(),
            )
            LazyColumn(
                overscrollEffect = null,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .overScrollVertical(),
            ) {
                val selectedId = pendingBookId ?: currentBookId
                items(filtered, key = { it.id }) { book ->
                    BookSheetRow(
                        name = book.name,
                        selected = book.id == selectedId,
                        onClick = { onSelect(book) },
                    )
                }
                if (filtered.isEmpty()) {
                    item(key = "home_book_sheet_empty") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = tr("picker.empty"),
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BookSheetRow(
    name: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val isDark = MiuixTheme.colorScheme.background.luminance() < 0.5f
    val containerColor = if (selected) {
        MiuixTheme.colorScheme.primary.copy(alpha = if (isDark) 0.16f else 0.08f)
    } else {
        Color.Transparent
    }
    val accent = MiuixTheme.colorScheme.primary
    val contentColor = if (selected) accent else MiuixTheme.colorScheme.onSurface
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp)
            .then(
                if (selected) {
                    Modifier.squircleSurface(color = containerColor, cornerRadius = 14.dp)
                } else {
                    Modifier.squircleClip(14.dp)
                },
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BookPickerBadge(selected = selected, sizeDp = 22, iconSizeDp = 13, cornerDp = 7)
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = name,
            style = MiuixTheme.textStyles.body1,
            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (selected) {
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                painter = rememberSymbolPainter(MiuixIcons.Symbol.Ok),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = contentColor,
            )
        }
    }
}

@Composable
internal fun BookPickerBadge(
    selected: Boolean,
    sizeDp: Int,
    iconSizeDp: Int,
    cornerDp: Int,
) {
    ColoredSymbolBadge(
        icon = iconBook,
        color = if (selected) MiuixTheme.colorScheme.primary else SettingsAccents.Gray,
        sizeDp = sizeDp,
        iconSizeDp = iconSizeDp,
        cornerDp = cornerDp,
        tint = if (selected) MiuixTheme.colorScheme.onPrimary else Color.White,
    )
}