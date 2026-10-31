package com.mhss.app.ui.visualization

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mhss.app.domain.model.Priority
import com.mhss.app.ui.Res
import com.mhss.app.ui.awesome
import com.mhss.app.ui.bad
import com.mhss.app.ui.good
import com.mhss.app.ui.no_data_yet
import com.mhss.app.ui.okay
import com.mhss.app.ui.terrible
import com.mhss.app.ui.titleRes
import com.mhss.app.ui.visualization_completed
import com.mhss.app.ui.visualization_remaining
import com.mhss.app.visualization.ChartType
import com.mhss.app.visualization.VisualComponent
import com.mhss.app.visualization.VisualSource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs

@Composable
internal fun VisualChart(component: VisualComponent, modifier: Modifier) {
    val data = LocalVisualizationContext.current.data[component.id]
    val values = data?.values ?: component.values
    val labels = component.labels
        .ifEmpty { data?.labels.orEmpty() }
        .ifEmpty { component.source?.defaultLabels().orEmpty() }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(VisualSpacing)) {
        VisualHeading(component.text)
        if (values.isEmpty() || labels.size != values.size) {
            VisualSupportingText(stringResource(Res.string.no_data_yet))
        } else {
            val colors = visualPalette()
            ChartCanvas(component.chartType, labels, values, colors)
            ChartLegend(labels, values, colors)
        }
    }
}

@Composable
private fun VisualSource.defaultLabels(): List<String> = when (this) {
    VisualSource.TaskSummary -> listOf(
        stringResource(Res.string.visualization_completed),
        stringResource(Res.string.visualization_remaining)
    )
    VisualSource.TasksByPriority -> Priority.entries.map { stringResource(it.titleRes) }
    VisualSource.MoodDistribution -> listOf(
        stringResource(Res.string.awesome),
        stringResource(Res.string.good),
        stringResource(Res.string.okay),
        stringResource(Res.string.bad),
        stringResource(Res.string.terrible)
    )
    else -> emptyList()
}

@Composable
private fun ChartCanvas(type: ChartType, labels: List<String>, values: List<Double>, colors: List<Color>) {
    val trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)
    val reveal = remember(values) { Animatable(0f) }
    LaunchedEffect(reveal) { reveal.animateTo(1f, tween(CHART_REVEAL_DURATION, easing = FastOutSlowInEasing)) }
    val description = remember(labels, values) {
        labels.zip(values).joinToString { (label, value) -> "$label: ${value.visualNumber()}" }
    }
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(160.dp)
            .semantics { contentDescription = description }
    ) {
        when (type) {
            ChartType.Bar -> drawBarChart(values, colors, trackColor, reveal.value)
            ChartType.Line -> drawLineChart(values, colors.first(), reveal.value)
            ChartType.Donut -> drawDonutChart(values, colors, trackColor, reveal.value)
        }
    }
}

@Composable
private fun ChartLegend(labels: List<String>, values: List<Double>, colors: List<Color>) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        labels.forEachIndexed { index, label ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Canvas(Modifier.size(8.dp)) { drawCircle(colors[index % colors.size]) }
                Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                Text(
                    text = values[index].visualNumber(),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        }
    }
}

private fun DrawScope.drawBarChart(values: List<Double>, colors: List<Color>, trackColor: Color, reveal: Float) {
    val scale = values.maxOf { abs(it) }.takeIf { it > 0 } ?: 1.0
    val hasNegative = values.any { it < 0 }
    val baseline = if (hasNegative) size.height / 2 else size.height
    val maxBarHeight = if (hasNegative) size.height / 2 else size.height
    val slot = size.width / values.size
    val barWidth = (slot * 0.55f).coerceAtMost(28.dp.toPx())
    val radius = CornerRadius(barWidth / 2)
    values.forEachIndexed { index, value ->
        val left = slot * index + (slot - barWidth) / 2
        drawRoundRect(trackColor, Offset(left, 0f), Size(barWidth, size.height), radius)
        val barHeight = (abs(value) / scale * maxBarHeight * reveal).toFloat().coerceAtLeast(barWidth.coerceAtMost(4.dp.toPx()))
        val top = if (value >= 0) baseline - barHeight else baseline
        drawRoundRect(colors[index % colors.size], Offset(left, top), Size(barWidth, barHeight), radius)
    }
}

private fun DrawScope.drawLineChart(values: List<Double>, color: Color, reveal: Float) {
    val low = values.min()
    val range = (values.max() - low).takeIf { it > 0 } ?: 1.0
    val inset = 6.dp.toPx()
    val chartHeight = size.height - inset * 2
    val points = values.mapIndexed { index, value ->
        val x = if (values.size == 1) size.width / 2 else size.width * index / (values.size - 1)
        val y = inset + chartHeight - ((value - low) / range * chartHeight * reveal).toFloat()
        Offset(x, y)
    }
    val line = Path().apply {
        points.forEachIndexed { index, point -> if (index == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y) }
    }
    val area = Path().apply {
        addPath(line)
        lineTo(points.last().x, size.height)
        lineTo(points.first().x, size.height)
        close()
    }
    drawPath(area, Brush.verticalGradient(listOf(color.copy(alpha = 0.28f), Color.Transparent)))
    drawPath(line, color, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
    points.forEach { drawCircle(color, 4.dp.toPx(), it) }
}

private fun DrawScope.drawDonutChart(values: List<Double>, colors: List<Color>, trackColor: Color, reveal: Float) {
    val strokeWidth = 18.dp.toPx()
    val diameter = minOf(size.width, size.height) - strokeWidth
    val topLeft = Offset((size.width - diameter) / 2, (size.height - diameter) / 2)
    val arcSize = Size(diameter, diameter)
    val stroke = Stroke(strokeWidth, cap = StrokeCap.Round)
    drawArc(trackColor, 0f, 360f, false, topLeft, arcSize, style = stroke)
    val total = values.sum()
    if (total <= 0) return
    val maxGap = if (values.count { it > 0 } > 1) DONUT_GAP_DEGREES else 0f
    var startAngle = -90f
    values.forEachIndexed { index, value ->
        val sweep = (value / total * 360 * reveal).toFloat()
        if (sweep > 0f) {
            val gap = minOf(maxGap, sweep / 2)
            drawArc(colors[index % colors.size], startAngle + gap / 2, sweep - gap, false, topLeft, arcSize, style = stroke)
        }
        startAngle += sweep
    }
}

private const val CHART_REVEAL_DURATION = 700
private const val DONUT_GAP_DEGREES = 14f
