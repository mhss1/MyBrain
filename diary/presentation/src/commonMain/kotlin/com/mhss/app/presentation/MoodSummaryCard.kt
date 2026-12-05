package com.mhss.app.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mhss.app.domain.model.DiaryChartPoint
import com.mhss.app.domain.model.Mood
import com.mhss.app.ui.Res
import com.mhss.app.ui.mood_summary
import com.mhss.app.ui.no_data_yet
import com.mhss.app.ui.percent
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun MoodSummaryCard(entries: List<DiaryChartPoint>) {
    val percentages = remember(entries) { entries.toPercentages() }
    val mostFrequentMood = remember(percentages) {
        percentages.keys.maxWithOrNull(compareBy<Mood> { percentages.getValue(it) }.thenBy { it.value })
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Text(
                text = stringResource(Res.string.mood_summary),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            if (mostFrequentMood == null) {
                Box(Modifier.fillMaxWidth().padding(vertical = 32.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(Res.string.no_data_yet),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Box(Modifier.size(128.dp), contentAlignment = Alignment.Center) {
                        Canvas(Modifier.matchParentSize().padding(6.dp)) {
                            val stroke = 12.dp.toPx()
                            var startAngle = -90f
                            for ((mood, percentage) in percentages) {
                                val sweepAngle = percentage * 360f
                                val gap = if (percentages.size > 1) minOf(2f, sweepAngle / 2) else 0f
                                drawArc(
                                    color = mood.color,
                                    startAngle = startAngle + gap / 2,
                                    sweepAngle = sweepAngle - gap,
                                    useCenter = false,
                                    topLeft = Offset(stroke / 2, stroke / 2),
                                    size = Size(size.width - stroke, size.height - stroke),
                                    style = Stroke(stroke)
                                )
                                startAngle += sweepAngle
                            }
                        }
                        Icon(
                            painter = painterResource(mostFrequentMood.iconRes),
                            contentDescription = null,
                            tint = mostFrequentMood.color,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                    Text(
                        text = stringResource(mostFrequentMood.titleRes),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Mood.entries.forEach { mood ->
                        val percentage = percentages[mood] ?: 0f
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                painter = painterResource(mood.iconRes),
                                contentDescription = null,
                                tint = mood.color,
                                modifier = Modifier.size(24.dp)
                            )
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(
                                        text = stringResource(mood.titleRes),
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = stringResource(Res.string.percent, (percentage * 100).toInt()),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { percentage },
                                    modifier = Modifier.fillMaxWidth().clip(CircleShape),
                                    color = mood.color,
                                    trackColor = mood.color.copy(alpha = 0.12f),
                                    gapSize = 0.dp,
                                    drawStopIndicator = {}
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
