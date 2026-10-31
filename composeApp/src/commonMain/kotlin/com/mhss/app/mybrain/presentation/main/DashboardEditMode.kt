package com.mhss.app.mybrain.presentation.main

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mhss.app.domain.model.DashboardWidgetSize
import com.mhss.app.ui.Res
import com.mhss.app.ui.components.common.frostedGlass
import com.mhss.app.ui.delete_widget
import com.mhss.app.ui.done
import com.mhss.app.ui.ic_add
import com.mhss.app.ui.ic_check
import com.mhss.app.ui.ic_collapse_width
import com.mhss.app.ui.ic_delete
import com.mhss.app.ui.ic_expand_width
import com.mhss.app.ui.make_widget_compact
import com.mhss.app.ui.make_widget_wide
import com.mhss.app.ui.new_widget
import com.mhss.app.ui.widget_visible
import io.github.fletchmckee.liquid.LiquidState
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import sh.calvin.reorderable.ReorderableCollectionItemScope

@Composable
fun ReorderableCollectionItemScope.EditableDashboardWidget(
    title: String,
    visible: Boolean,
    deletable: Boolean,
    size: DashboardWidgetSize,
    isDragging: Boolean,
    onVisibilityChange: (Boolean) -> Unit,
    onResize: ((DashboardWidgetSize) -> Unit)?,
    onDelete: () -> Unit,
    onDragStopped: () -> Unit,
    content: @Composable () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val scale by animateFloatAsState(if (isDragging) 1.03f else 0.96f, label = "editableWidgetScale")
    val contentAlpha by animateFloatAsState(if (visible) 1f else 0.4f, label = "editableWidgetAlpha")
    Box(
        Modifier.graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
    ) {
        Box(Modifier.graphicsLayer { alpha = contentAlpha }) { content() }
        Box(
            Modifier
                .matchParentSize()
                .longPressDraggableHandle(
                    onDragStarted = { haptics.performHapticFeedback(HapticFeedbackType.LongPress) },
                    onDragStopped = onDragStopped
                )
        )
        Row(
            Modifier
                .align(Alignment.TopEnd)
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (deletable) {
                WidgetControlButton(
                    painter = painterResource(Res.drawable.ic_delete),
                    contentDescription = stringResource(Res.string.delete_widget),
                    tint = MaterialTheme.colorScheme.error,
                    onClick = onDelete
                )
            }
            if (onResize != null) {
                val isCompact = size == DashboardWidgetSize.Compact
                WidgetControlButton(
                    painter = painterResource(if (isCompact) Res.drawable.ic_expand_width else Res.drawable.ic_collapse_width),
                    contentDescription = stringResource(if (isCompact) Res.string.make_widget_wide else Res.string.make_widget_compact),
                    tint = MaterialTheme.colorScheme.onSurface,
                    onClick = { onResize(if (isCompact) DashboardWidgetSize.Wide else DashboardWidgetSize.Compact) }
                )
            }
            WidgetVisibilityToggle(title = title, visible = visible, onVisibilityChange = onVisibilityChange)
        }
    }
}

@Composable
private fun WidgetVisibilityToggle(title: String, visible: Boolean, onVisibilityChange: (Boolean) -> Unit) {
    val background by animateColorAsState(
        if (visible) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
        label = "widgetVisibilityBackground"
    )
    val description = stringResource(Res.string.widget_visible, title)
    Surface(
        onClick = { onVisibilityChange(!visible) },
        modifier = Modifier
            .size(32.dp)
            .controlShadow()
            .semantics {
                contentDescription = description
                toggleableState = ToggleableState(visible)
            },
        shape = CircleShape,
        color = background,
        border = if (visible) null else BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        if (visible) {
            Icon(
                painter = painterResource(Res.drawable.ic_check),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.padding(8.dp)
            )
        }
    }
}

@Composable
private fun WidgetControlButton(
    painter: Painter,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .size(32.dp)
            .controlShadow(),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    ) {
        Icon(
            painter = painter,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.padding(8.dp)
        )
    }
}

@Composable
fun DashboardEditToolbar(
    liquidState: LiquidState,
    onNewWidget: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .controlShadow()
            .frostedGlass(
                liquidState = liquidState,
                shape = CircleShape,
                tint = MaterialTheme.colorScheme.surface.copy(alpha = 0.35f)
            )
            .padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ToolbarPill(
            painter = painterResource(Res.drawable.ic_add),
            text = stringResource(Res.string.new_widget),
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onSurface,
            onClick = onNewWidget
        )
        ToolbarPill(
            painter = painterResource(Res.drawable.ic_check),
            text = stringResource(Res.string.done),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            onClick = onDone
        )
    }
}

@Composable
private fun ToolbarPill(
    painter: Painter,
    text: String,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor
    ) {
        Row(
            Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(painter = painter, contentDescription = null, modifier = Modifier.size(16.dp))
            Text(text = text, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold))
        }
    }
}

private fun Modifier.controlShadow() = dropShadow(CircleShape) {
    alpha = 0.08f
    spread = 4f
    radius = 24f
}
