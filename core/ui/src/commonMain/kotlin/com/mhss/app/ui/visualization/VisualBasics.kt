package com.mhss.app.ui.visualization

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mhss.app.ui.Res
import com.mhss.app.ui.visualization_undefined
import com.mhss.app.visualization.VisualComponent
import com.mhss.app.visualization.VisualInteraction
import com.mhss.app.visualization.VisualStyle
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun VisualCard(component: VisualComponent, modifier: Modifier) {
    VisualTile(modifier.fillMaxWidth()) {
        component.children.forEach { VisualNode(it) }
    }
}

@Composable
internal fun VisualColumn(component: VisualComponent, modifier: Modifier) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(VisualSpacing)) {
        component.children.forEach { VisualNode(it) }
    }
}

@Composable
internal fun VisualRow(component: VisualComponent, modifier: Modifier) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val itemCount = component.children.size.coerceAtLeast(1)
        val itemWidth = (maxWidth - VisualSpacing * (itemCount - 1)) / itemCount
        if (itemWidth < MIN_ROW_ITEM_WIDTH.dp) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(VisualSpacing)) {
                component.children.forEach { VisualNode(it) }
            }
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(VisualSpacing)) {
                component.children.forEach { VisualNode(it, Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
internal fun VisualText(component: VisualComponent, modifier: Modifier) {
    val repeatsTitle = LocalVisualizationContext.current.repeatsTitle(component.text)
    if (repeatsTitle && component.subtitle.isBlank()) return
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        if (!repeatsTitle) {
            Text(
                text = component.text,
                color = component.contentColor(),
                style = if (component.style == VisualStyle.Primary) {
                    MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                } else {
                    MaterialTheme.typography.bodyMedium
                }
            )
        }
        VisualSupportingText(component.subtitle)
    }
}

@Composable
internal fun VisualButton(component: VisualComponent, modifier: Modifier) {
    val context = LocalVisualizationContext.current
    val action = component.action ?: return
    Surface(
        onClick = { context.onInteraction(VisualInteraction.Navigate(action)) },
        modifier = modifier,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
        contentColor = MaterialTheme.colorScheme.primary
    ) {
        Text(
            text = component.text,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
        )
    }
}

@Composable
internal fun VisualMetric(component: VisualComponent, modifier: Modifier) {
    val value = component.resolvedValue()
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = component.text,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value?.visualNumber() ?: stringResource(Res.string.visualization_undefined),
            style = if (value != null) {
                MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold)
            } else {
                MaterialTheme.typography.bodyMedium
            },
            color = if (component.style == VisualStyle.Default) MaterialTheme.colorScheme.primary else component.contentColor()
        )
        VisualSupportingText(component.subtitle)
    }
}

@Composable
internal fun VisualProgress(component: VisualComponent, modifier: Modifier) {
    val value = component.resolvedValue()
    val max = LocalVisualizationContext.current.data[component.id]?.max ?: component.max
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = component.text,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
            )
            Text(
                text = value?.let { "${it.visualNumber()} / ${max.visualNumber()}" }
                    ?: stringResource(Res.string.visualization_undefined),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        val fraction = if (value != null && max > component.min) {
            ((value - component.min) / (max - component.min)).toFloat().coerceIn(0f, 1f)
        } else {
            0f
        }
        VisualProgressBar(fraction)
    }
}

@Composable
private fun VisualProgressBar(fraction: Float) {
    val animatedFraction by animateFloatAsState(fraction, label = "visualProgress")
    val primary = MaterialTheme.colorScheme.primary
    Box(
        Modifier
            .fillMaxWidth()
            .height(10.dp)
            .clip(CircleShape)
            .background(primary.copy(alpha = 0.14f))
    ) {
        Box(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth(animatedFraction)
                .clip(CircleShape)
                .background(Brush.horizontalGradient(listOf(primary.copy(alpha = 0.7f), primary)))
        )
    }
}

@Composable
private fun VisualComponent.resolvedValue(): Double? {
    val context = LocalVisualizationContext.current
    if (calculation != null) return context.calculatedValue(id)
    return context.data[id]?.value ?: value
}

private const val MIN_ROW_ITEM_WIDTH = 96
