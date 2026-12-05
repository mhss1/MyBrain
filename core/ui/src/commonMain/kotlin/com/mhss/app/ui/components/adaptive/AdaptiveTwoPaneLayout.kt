package com.mhss.app.ui.components.adaptive

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun AdaptiveTwoPaneLayout(
    first: @Composable () -> Unit,
    second: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    twoPaneMinWidth: Dp = TWO_PANE_MIN_WIDTH.dp,
    spacing: Dp = 16.dp,
) {
    Layout(
        modifier = modifier,
        content = {
            Box { first() }
            Box { second() }
        }
    ) { (firstPane, secondPane), constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val gap = spacing.roundToPx()

        if (width >= twoPaneMinWidth.roundToPx()) {
            val firstWidth = (width - gap) / 2
            val firstPlaceable = firstPane.measure(Constraints(firstWidth, firstWidth, 0, height))
            val secondPlaceable = secondPane.measure(Constraints.fixed(width - firstWidth - gap, height))
            layout(width, height) {
                firstPlaceable.placeRelative(0, 0)
                secondPlaceable.placeRelative(firstWidth + gap, 0)
            }
        } else {
            val firstPlaceable = firstPane.measure(Constraints(width, width, 0, height))
            val secondHeight = (height - firstPlaceable.height - gap).coerceAtLeast(0)
            val secondPlaceable = secondPane.measure(Constraints.fixed(width, secondHeight))
            layout(width, height) {
                firstPlaceable.placeRelative(0, 0)
                secondPlaceable.placeRelative(0, firstPlaceable.height + gap)
            }
        }
    }
}
