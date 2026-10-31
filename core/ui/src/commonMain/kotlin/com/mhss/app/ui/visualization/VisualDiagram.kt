package com.mhss.app.ui.visualization

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mhss.app.ui.Res
import com.mhss.app.ui.no_data_yet
import com.mhss.app.visualization.VisualComponent
import com.mhss.app.visualization.VisualInteraction
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun VisualTimeline(component: VisualComponent, modifier: Modifier) {
    val context = LocalVisualizationContext.current
    val items = context.data[component.id]?.items ?: component.items
    val itemKind = component.source?.itemKind
    val lineColor = MaterialTheme.colorScheme.primary
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(VisualSpacing)) {
        VisualHeading(component.text)
        if (items.isEmpty()) VisualSupportingText(stringResource(Res.string.no_data_yet))
        Column {
            items.forEachIndexed { index, item ->
                val isFirst = index == 0
                val isLast = index == items.lastIndex
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Canvas(Modifier.width(16.dp).fillMaxHeight()) {
                        val center = size.width / 2
                        val dotY = 12.dp.toPx()
                        if (!(isFirst && isLast)) {
                            drawLine(
                                color = lineColor.copy(alpha = 0.3f),
                                start = Offset(center, if (isFirst) dotY else 0f),
                                end = Offset(center, if (isLast) dotY else size.height),
                                strokeWidth = 2.dp.toPx()
                            )
                        }
                        drawCircle(lineColor.copy(alpha = 0.2f), 7.dp.toPx(), Offset(center, dotY))
                        drawCircle(lineColor, 4.dp.toPx(), Offset(center, dotY))
                    }
                    Column(
                        Modifier
                            .weight(1f)
                            .padding(bottom = if (isLast) 0.dp else 8.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .then(
                                if (itemKind != null && item.id.isNotBlank()) {
                                    Modifier.clickable {
                                        context.onInteraction(VisualInteraction.OpenItem(itemKind, item.id))
                                    }
                                } else {
                                    Modifier
                                }
                            )
                            .padding(start = 4.dp, end = 4.dp, top = 2.dp, bottom = 8.dp)
                    ) {
                        Text(item.title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium))
                        VisualSupportingText(item.detail)
                    }
                }
            }
        }
    }
}

@Composable
internal fun VisualDiagram(component: VisualComponent, modifier: Modifier) {
    val color = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
    val nodeIndices = remember(component) { component.items.withIndex().associate { (index, item) -> item.id to index } }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(VisualSpacing)) {
        VisualHeading(component.text)
        if (component.items.isEmpty()) {
            VisualSupportingText(stringResource(Res.string.no_data_yet))
            return@Column
        }
        Box(Modifier.fillMaxWidth()) {
            Canvas(Modifier.matchParentSize()) {
                val slot = (DIAGRAM_NODE_HEIGHT + DIAGRAM_NODE_SPACING).dp.toPx()
                val nodeHeight = DIAGRAM_NODE_HEIGHT.dp.toPx()
                val arrowSize = 6.dp.toPx()
                val stroke = 2.dp.toPx()
                component.edges.forEachIndexed { edgeIndex, edge ->
                    val from = nodeIndices.getValue(edge.from)
                    val to = nodeIndices.getValue(edge.to)
                    val start = Offset(size.width / 2, from * slot + nodeHeight)
                    val end = Offset(size.width / 2, to * slot)
                    val path = Path().apply {
                        moveTo(start.x, start.y)
                        if (to == from + 1) {
                            lineTo(end.x, end.y)
                        } else {
                            val side = if (edgeIndex % 2 == 0) 8.dp.toPx() else size.width - 8.dp.toPx()
                            cubicTo(side, start.y, side, end.y, end.x, end.y)
                        }
                    }
                    drawPath(path, color, style = Stroke(stroke, cap = StrokeCap.Round))
                    drawLine(color, end, Offset(end.x - arrowSize, end.y - arrowSize), stroke, StrokeCap.Round)
                    drawLine(color, end, Offset(end.x + arrowSize, end.y - arrowSize), stroke, StrokeCap.Round)
                }
            }
            Column(
                Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(DIAGRAM_NODE_SPACING.dp)
            ) {
                component.items.forEach { node ->
                    VisualTile(
                        Modifier.fillMaxWidth(DIAGRAM_NODE_WIDTH_FRACTION).height(DIAGRAM_NODE_HEIGHT.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Column(Modifier.fillMaxHeight(), verticalArrangement = Arrangement.Center) {
                            Text(
                                text = node.title,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (node.detail.isNotBlank()) {
                                Text(
                                    text = node.detail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
        component.edges.filter { it.label.isNotBlank() }.forEach { edge ->
            val from = component.items[nodeIndices.getValue(edge.from)].title
            val to = component.items[nodeIndices.getValue(edge.to)].title
            VisualSupportingText("$from → $to: ${edge.label}")
        }
    }
}

private const val DIAGRAM_NODE_HEIGHT = 64
private const val DIAGRAM_NODE_SPACING = 32
private const val DIAGRAM_NODE_WIDTH_FRACTION = 0.76f
