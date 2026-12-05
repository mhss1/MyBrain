package com.mhss.app.ui.visualization

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mhss.app.ui.theme.Blue
import com.mhss.app.ui.theme.Green
import com.mhss.app.ui.theme.Orange
import com.mhss.app.ui.theme.Purple
import com.mhss.app.ui.theme.Red
import com.mhss.app.visualization.VisualComponent
import com.mhss.app.visualization.VisualStyle
import kotlin.math.abs
import kotlin.math.round

internal val VisualTileShape = RoundedCornerShape(20.dp)
internal val VisualSpacing = 10.dp

@Composable
@ReadOnlyComposable
internal fun visualTileColor(): Color = MaterialTheme.colorScheme.onSurfaceVariant
    .copy(alpha = 0.07f)
    .compositeOver(MaterialTheme.colorScheme.surfaceVariant)

@Composable
@ReadOnlyComposable
internal fun visualPalette(): List<Color> = listOf(MaterialTheme.colorScheme.primary, Purple, Orange, Green, Blue, Red)

@Composable
@ReadOnlyComposable
internal fun VisualComponent.contentColor(): Color = when (style) {
    VisualStyle.Primary -> MaterialTheme.colorScheme.primary
    VisualStyle.Muted -> MaterialTheme.colorScheme.onSurfaceVariant
    VisualStyle.Default -> MaterialTheme.colorScheme.onSurface
}

@Composable
internal fun VisualTile(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(10.dp),
    spacing: Dp = VisualSpacing,
    content: @Composable ColumnScope.() -> Unit
) {
    val highlight = MaterialTheme.colorScheme.onSurface
    Column(
        modifier = modifier
            .clip(VisualTileShape)
            .background(visualTileColor())
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(listOf(highlight.copy(alpha = 0.10f), highlight.copy(alpha = 0.02f))),
                shape = VisualTileShape
            )
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(spacing),
        content = content
    )
}

@Composable
internal fun VisualHeading(text: String, modifier: Modifier = Modifier) {
    if (text.isNotBlank() && !LocalVisualizationContext.current.repeatsTitle(text)) {
        Text(
            text = text,
            modifier = modifier,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
        )
    }
}

@Composable
internal fun VisualSupportingText(text: String, modifier: Modifier = Modifier) {
    if (text.isNotBlank()) {
        Text(
            text = text,
            modifier = modifier,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

internal fun Double.visualNumber(): String {
    if (abs(this) < MAX_EXACT_LONG && this == round(this)) return toLong().toString()
    return (round(this * 100) / 100).toString()
}

private const val MAX_EXACT_LONG = 1e15
