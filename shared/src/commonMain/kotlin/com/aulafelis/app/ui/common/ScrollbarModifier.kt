package com.aulafelis.app.ui.common

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aulafelis.app.ui.theme.AulaFelisScrollbar

fun Modifier.verticalScrollbar(
    state: LazyListState,
    width: Dp = 4.dp,
    color: Color = AulaFelisScrollbar
): Modifier = this.drawWithContent {
    drawContent()
    val info = state.layoutInfo
    val totalItems = info.totalItemsCount
    if (totalItems == 0) return@drawWithContent
    val visibleItems = info.visibleItemsInfo
    if (visibleItems.isEmpty()) return@drawWithContent

    val viewportHeight = info.viewportEndOffset - info.viewportStartOffset
    val firstVisible = visibleItems.first()
    val itemHeight = visibleItems.sumOf { it.size } / visibleItems.size.toFloat()
    val totalHeight = totalItems * itemHeight

    val thumbHeightRatio = (viewportHeight / totalHeight).coerceIn(0.1f, 1f)
    val thumbHeight = viewportHeight * thumbHeightRatio

    val scrollOffset = (-firstVisible.offset + firstVisible.index * itemHeight)
    val scrollFraction = (scrollOffset / (totalHeight - viewportHeight)).coerceIn(0f, 1f)
    val thumbTop = scrollFraction * (viewportHeight - thumbHeight)

    val barWidth = width.toPx()
    drawRoundRect(
        color = color,
        topLeft = Offset(size.width - barWidth - 2.dp.toPx(), thumbTop),
        size = Size(barWidth, thumbHeight),
        cornerRadius = CornerRadius(barWidth / 2)
    )
}
