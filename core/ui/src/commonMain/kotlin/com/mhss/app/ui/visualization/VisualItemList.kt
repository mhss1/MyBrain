package com.mhss.app.ui.visualization

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mhss.app.ui.Res
import com.mhss.app.ui.components.tasks.TaskCheckBox
import com.mhss.app.ui.due_date
import com.mhss.app.ui.ic_alarm
import com.mhss.app.ui.no_data_yet
import com.mhss.app.visualization.VisualComponent
import com.mhss.app.visualization.VisualInteraction
import com.mhss.app.visualization.VisualItem
import com.mhss.app.visualization.VisualItemKind
import com.mhss.app.visualization.VisualType
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun VisualItemList(component: VisualComponent, modifier: Modifier) {
    val context = LocalVisualizationContext.current
    val items = (context.data[component.id]?.items ?: component.items).take(component.limit)
    val itemKind = component.source?.itemKind
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(VisualSpacing)) {
        VisualHeading(component.text)
        if (items.isEmpty()) {
            VisualSupportingText(stringResource(Res.string.no_data_yet))
            return@Column
        }
        VisualListContainer(isInsideCard = component.id in context.cardLayout.insideCardIds) {
            items.forEach { item ->
                val onClick = itemKind?.takeIf { item.id.isNotBlank() }?.let { kind ->
                    { context.onInteraction(VisualInteraction.OpenItem(kind, item.id)) }
                }
                when (component.type) {
                    VisualType.TaskList -> VisualTaskCard(
                        item = item,
                        interactive = itemKind == VisualItemKind.Task,
                        onClick = onClick,
                        onComplete = { context.onInteraction(VisualInteraction.CompleteTask(item.id, !item.checked)) }
                    )
                    VisualType.EventList -> VisualEventCard(item, onClick)
                    VisualType.BookmarkList -> VisualBookmarkCard(item, onClick)
                    else -> VisualNoteCard(item, onClick)
                }
            }
        }
    }
}

@Composable
private fun VisualListContainer(isInsideCard: Boolean, content: @Composable () -> Unit) {
    val modifier = Modifier.fillMaxWidth()
    if (isInsideCard) {
        Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
    } else {
        VisualTile(modifier, contentPadding = PaddingValues(8.dp), spacing = 8.dp) { content() }
    }
}

@Composable
private fun VisualTaskCard(
    item: VisualItem,
    interactive: Boolean,
    onClick: (() -> Unit)?,
    onComplete: () -> Unit
) {
    VisualItemCard(shape = RoundedCornerShape(16.dp), onClick = onClick) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            TaskCheckBox(
                isComplete = item.checked,
                borderColor = MaterialTheme.colorScheme.primary,
                onComplete = { if (interactive) onComplete() }
            )
            Column(Modifier.padding(start = 8.dp)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textDecoration = if (item.checked) TextDecoration.LineThrough else TextDecoration.None
                )
                if (item.detail.isNotBlank()) {
                    Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (interactive) {
                            Icon(
                                painter = painterResource(Res.drawable.ic_alarm),
                                contentDescription = stringResource(Res.string.due_date),
                                modifier = Modifier.size(10.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = item.detail,
                            modifier = Modifier.padding(start = if (interactive) 4.dp else 0.dp),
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

@Composable
private fun VisualNoteCard(item: VisualItem, onClick: (() -> Unit)?) {
    VisualItemCard(shape = RoundedCornerShape(20.dp), onClick = onClick) {
        Column(Modifier.padding(12.dp)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (item.detail.isNotBlank()) {
                Text(
                    text = item.detail,
                    modifier = Modifier.padding(top = 6.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun VisualBookmarkCard(item: VisualItem, onClick: (() -> Unit)?) {
    VisualItemCard(shape = RoundedCornerShape(20.dp), onClick = onClick) {
        Column(Modifier.padding(12.dp)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (item.detail.isNotBlank()) {
                Text(
                    text = item.detail,
                    modifier = Modifier.padding(top = 2.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun VisualEventCard(item: VisualItem, onClick: (() -> Unit)?) {
    VisualItemCard(shape = RoundedCornerShape(20.dp), onClick = onClick) {
        Row(Modifier.padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .width(8.dp)
                    .height(34.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(MaterialTheme.colorScheme.primary)
            )
            Column(Modifier.padding(start = 12.dp, top = 12.dp, bottom = 12.dp, end = 6.dp)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (item.detail.isNotBlank()) {
                    Text(
                        text = item.detail,
                        modifier = Modifier.padding(top = 2.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun VisualItemCard(
    shape: RoundedCornerShape,
    onClick: (() -> Unit)?,
    content: @Composable () -> Unit
) {
    val modifier = Modifier.fillMaxWidth()
    val elevation = CardDefaults.elevatedCardElevation(4.dp)
    if (onClick != null) {
        Card(onClick = onClick, modifier = modifier, shape = shape, elevation = elevation) { content() }
    } else {
        Card(modifier = modifier, shape = shape, elevation = elevation) { content() }
    }
}
