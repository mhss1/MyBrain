package com.mhss.app.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.mhss.app.datetime.LocalDateTimeFormatter
import com.mhss.app.domain.model.DiaryChartPoint
import com.mhss.app.domain.model.Mood
import com.mhss.app.ui.Res
import com.mhss.app.ui.components.common.LeftToRight
import com.mhss.app.ui.mood_during_month
import com.mhss.app.ui.mood_during_year
import com.mhss.app.ui.mood_flow
import com.mhss.app.ui.no_data_yet
import com.mhss.app.ui.preview.BasePreview
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun MoodFlowChart(
    entries: List<DiaryChartPoint>,
    monthly: Boolean = true
) {
    val sortedEntries = remember(entries) { entries.sortedBy { it.createdDate } }
    val lineColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    val formatter = LocalDateTimeFormatter.current
    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(Res.string.mood_flow),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = stringResource(if (monthly) Res.string.mood_during_month else Res.string.mood_during_year),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (sortedEntries.isEmpty()) {
                Box(Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(Res.string.no_data_yet),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LeftToRight {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(
                            modifier = Modifier.height(200.dp).padding(vertical = 2.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Mood.entries.forEach { mood ->
                                Icon(
                                    painter = painterResource(mood.iconRes),
                                    tint = mood.color,
                                    contentDescription = stringResource(mood.titleRes),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Box(
                            Modifier
                                .weight(1f)
                                .height(200.dp)
                                .padding(horizontal = 4.dp, vertical = 12.dp)
                                .drawWithCache {
                                    val duration = sortedEntries.last().createdDate - sortedEntries.first().createdDate
                                    val points = sortedEntries.mapIndexed { index, entry ->
                                        val fraction = when {
                                            sortedEntries.size == 1 -> 0.5f
                                            duration > 0 -> (entry.createdDate - sortedEntries.first().createdDate).toDouble().div(duration).toFloat()
                                            else -> index.toFloat() / (sortedEntries.size - 1)
                                        }
                                        Offset(
                                            x = size.width * fraction,
                                            y = size.height * (Mood.AWESOME.value - entry.mood.value) /
                                                (Mood.AWESOME.value - Mood.TERRIBLE.value)
                                        )
                                    }
                                    val path = Path().apply {
                                        moveTo(points.first().x, points.first().y)
                                        for (index in 1 until points.size) {
                                            val previous = points[index - 1]
                                            val current = points[index]
                                            val middleX = (previous.x + current.x) / 2
                                            cubicTo(middleX, previous.y, middleX, current.y, current.x, current.y)
                                        }
                                    }
                                    val fillPath = Path().apply {
                                        addPath(path)
                                        lineTo(points.last().x, size.height)
                                        lineTo(points.first().x, size.height)
                                        close()
                                    }
                                    val fill = Brush.verticalGradient(listOf(lineColor.copy(alpha = 0.18f), Color.Transparent))
                                    onDrawBehind {
                                        repeat(Mood.entries.size) { index ->
                                            val y = size.height * index / (Mood.entries.size - 1)
                                            drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
                                        }
                                        if (points.size > 1) {
                                            drawPath(fillPath, brush = fill)
                                            drawPath(path, color = lineColor, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
                                        }
                                        drawCircle(lineColor, radius = 3.dp.toPx(), center = points.first())
                                        if (points.size > 1) {
                                            drawCircle(lineColor, radius = 3.dp.toPx(), center = points.last())
                                        }
                                    }
                                }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 36.dp, end = 4.dp),
                        horizontalArrangement = if (sortedEntries.size == 1) Arrangement.Center else Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = formatter.formatDate(sortedEntries.first().createdDate),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (sortedEntries.size > 1) {
                            Text(
                                text = formatter.formatDate(sortedEntries.last().createdDate),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview
@Composable
fun MoodFlowChartPreview() {
    BasePreview {
        MoodFlowChart(
            entries = listOf(
                DiaryChartPoint(mood = Mood.AWESOME),
                DiaryChartPoint(mood = Mood.AWESOME),
                DiaryChartPoint(mood = Mood.GOOD),
                DiaryChartPoint(mood = Mood.OKAY),
                DiaryChartPoint(mood = Mood.GOOD),
                DiaryChartPoint(mood = Mood.BAD),
                DiaryChartPoint(mood = Mood.BAD),
                DiaryChartPoint(mood = Mood.TERRIBLE),
                DiaryChartPoint(mood = Mood.GOOD),
                DiaryChartPoint(mood = Mood.BAD),
            )
        )
    }
}
