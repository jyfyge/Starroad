package com.kelsuita.starroad.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.basic.Text

/**
 * Banner content layout that vertically centers [primaryAmount] on the banner's midpoint
 * (aligning it with the right-side eye button) while keeping [bottomMetrics] pinned to the bottom.
 * The banner still grows beyond [minHeight] when large font scales require more room.
 */
@Composable
internal fun CoverBannerContent(
    minHeight: Dp,
    modifier: Modifier = Modifier,
    primaryLabel: @Composable () -> Unit,
    primaryAmount: @Composable () -> Unit,
    bottomMetrics: @Composable () -> Unit,
) {
    Layout(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = minHeight),
        content = {
            Box { primaryLabel() }
            Box(modifier = Modifier.fillMaxWidth()) { primaryAmount() }
            Box(modifier = Modifier.fillMaxWidth()) { bottomMetrics() }
        },
    ) { measurables, constraints ->
        val startPad = 16.dp.roundToPx()
        val endPad = 56.dp.roundToPx()
        val topPad = 12.dp.roundToPx()
        val bottomPad = 12.dp.roundToPx()
        val labelGap = 2.dp.roundToPx()
        val minMetricGap = 8.dp.roundToPx()
        val contentWidth = (constraints.maxWidth - startPad - endPad).coerceAtLeast(0)

        val labelPlaceable = measurables[0].measure(
            Constraints(
                minWidth = 0,
                maxWidth = contentWidth,
                minHeight = 0,
                maxHeight = Constraints.Infinity,
            ),
        )
        val amountPlaceable = measurables[1].measure(
            Constraints(
                minWidth = contentWidth,
                maxWidth = contentWidth,
                minHeight = 0,
                maxHeight = Constraints.Infinity,
            ),
        )
        val bottomPlaceable = measurables[2].measure(
            Constraints(
                minWidth = contentWidth,
                maxWidth = contentWidth,
                minHeight = 0,
                maxHeight = Constraints.Infinity,
            ),
        )

        val labelReq = amountPlaceable.height + 2 * (topPad + labelPlaceable.height + labelGap)
        val bottomReq = amountPlaceable.height + 2 * (bottomPad + bottomPlaceable.height + minMetricGap)
        val desiredHeight = maxOf(constraints.minHeight, labelReq, bottomReq)
        val layoutHeight = if (constraints.hasBoundedHeight) {
            desiredHeight.coerceAtMost(constraints.maxHeight)
        } else {
            desiredHeight
        }

        val amountY = (layoutHeight - amountPlaceable.height) / 2
        val labelY = (amountY - labelGap - labelPlaceable.height).coerceAtLeast(0)
        val bottomY = (layoutHeight - bottomPad - bottomPlaceable.height).coerceAtLeast(0)

        layout(constraints.maxWidth, layoutHeight) {
            labelPlaceable.placeRelative(startPad, labelY)
            amountPlaceable.placeRelative(startPad, amountY)
            bottomPlaceable.placeRelative(startPad, bottomY)
        }
    }
}

@Composable
internal fun CoverPrimaryAmount(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val dotIndex = text.indexOf('.')
    val integerPart = if (dotIndex >= 0) text.substring(0, dotIndex) else text
    val decimalPart = if (dotIndex >= 0) text.substring(dotIndex) else ""
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.Bottom,
    ) {
        Text(
            text = integerPart,
            fontSize = 26.sp,
            fontWeight = FontWeight.Medium,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f, fill = false)
                .alignByBaseline(),
        )
        if (decimalPart.isNotEmpty()) {
            Text(
                text = decimalPart,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = color,
                maxLines = 1,
                modifier = Modifier.alignByBaseline(),
            )
        }
    }
}
