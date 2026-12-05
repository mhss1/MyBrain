@file:OptIn(ExperimentalLayoutApi::class)

package com.mhss.app.ui.visualization

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.mhss.app.visualization.VisualComponent
import kotlin.math.round

@Composable
internal fun VisualToggle(component: VisualComponent, modifier: Modifier) {
    val controls = LocalVisualizationContext.current.controls
    val checked = (controls[component.id] ?: component.value) != 0.0
    Row(
        modifier
            .fillMaxWidth()
            .clip(VisualTileShape)
            .toggleable(value = checked, role = Role.Switch) { controls[component.id] = if (it) 1.0 else 0.0 }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(component.text, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        VisualSwitch(checked)
    }
}

@Composable
private fun VisualSwitch(checked: Boolean) {
    val trackColor by animateColorAsState(
        if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
        label = "visualSwitchTrack"
    )
    val thumbOffset by animateDpAsState(if (checked) SWITCH_THUMB_TRAVEL.dp else 0.dp, label = "visualSwitchThumb")
    Box(
        Modifier
            .size(width = 46.dp, height = 28.dp)
            .clip(CircleShape)
            .background(trackColor)
            .padding(3.dp)
    ) {
        Box(
            Modifier
                .offset(x = thumbOffset)
                .size(22.dp)
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}

@Composable
internal fun VisualSlider(component: VisualComponent, modifier: Modifier) {
    val controls = LocalVisualizationContext.current.controls
    val current = (controls[component.id] ?: component.value).coerceIn(component.min, component.max)
    val primary = MaterialTheme.colorScheme.primary
    Column(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(component.text, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            Text(
                text = current.visualNumber(),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = primary
            )
        }
        Slider(
            value = current.toFloat(),
            onValueChange = { controls[component.id] = component.snapToStep(it.toDouble()) },
            valueRange = component.min.toFloat()..component.max.toFloat(),
            thumb = { VisualSliderThumb(primary) },
            track = { state -> VisualSliderTrack(state.coercedValueAsFraction, primary) }
        )
    }
}

@Composable
private fun VisualSliderThumb(color: Color) {
    Box(
        Modifier
            .size(22.dp)
            .dropShadow(CircleShape) {
                alpha = 0.18f
                radius = 12f
            }
            .clip(CircleShape)
            .background(Color.White)
            .border(4.dp, color, CircleShape)
    )
}

@Composable
private fun VisualSliderTrack(fraction: Float, color: Color) {
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(8.dp)
    ) {
        val cornerRadius = CornerRadius(size.height / 2)
        drawRoundRect(color.copy(alpha = 0.15f), cornerRadius = cornerRadius)
        val activeWidth = size.width * fraction
        val start = if (layoutDirection == LayoutDirection.Rtl) size.width - activeWidth else 0f
        drawRoundRect(
            color = color,
            topLeft = Offset(start, 0f),
            size = Size(activeWidth, size.height),
            cornerRadius = cornerRadius
        )
    }
}

@Composable
internal fun VisualSelect(component: VisualComponent, modifier: Modifier) {
    val controls = LocalVisualizationContext.current.controls
    val selectedIndex = (controls[component.id] ?: component.value).toInt()
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        VisualHeading(component.text)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            component.labels.forEachIndexed { index, label ->
                VisualOptionPill(
                    label = label,
                    selected = index == selectedIndex,
                    onClick = { controls[component.id] = index.toDouble() }
                )
            }
        }
    }
}

@Composable
private fun VisualOptionPill(label: String, selected: Boolean, onClick: () -> Unit) {
    val background by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.primary else visualTileColor(),
        label = "visualOptionBackground"
    )
    val content by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        label = "visualOptionContent"
    )
    Text(
        text = label,
        modifier = Modifier
            .clip(CircleShape)
            .background(background)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        style = MaterialTheme.typography.labelLarge,
        color = content
    )
}

private fun VisualComponent.snapToStep(value: Double) =
    (min + round((value - min) / step) * step).coerceIn(min, max)

private const val SWITCH_THUMB_TRAVEL = 18
