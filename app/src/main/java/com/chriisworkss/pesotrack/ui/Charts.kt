package com.chriisworkss.pesotrack.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.chriisworkss.pesotrack.data.Entry
import com.chriisworkss.pesotrack.data.Kind
import kotlin.math.min

internal fun dailyExpenses(entries: List<Entry>, start: Long, end: Long): List<Long> {
    val days = entries.filter { it.kind == Kind.Expense }.groupBy { it.day }
    return (start..end).map { day -> days[day]?.sumOf { it.amount } ?: 0L }
}

@Composable fun AxisLabels(start: String, end: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        val ink = MaterialTheme.colorScheme.onSurfaceVariant
        Text(start, color = ink, style = MaterialTheme.typography.labelMedium)
        Text(end, color = ink, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable fun TrendChart(values: List<Long>, tone: Color, description: String) {
    if (values.isEmpty()) return
    val scale = values.maxOrNull()?.coerceAtLeast(1) ?: 1
    val grid = MaterialTheme.colorScheme.outlineVariant
    val reveal = remember(values) { Animatable(0f) }
    LaunchedEffect(reveal) { reveal.animateTo(1f, tween(420)) }
    val chartLabel = "$description. Peak ${pesos(scale.takeIf { values.any { it > 0 } } ?: 0L)}."
    Canvas(Modifier.fillMaxWidth().height(88.dp).semantics { contentDescription = chartLabel }) {
        val baseline = size.height - 6.dp.toPx()
        val top = 6.dp.toPx()
        for (step in 0..2) {
            val y = top + (baseline - top) * step / 2f
            drawLine(grid, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
        }
        if (values.size == 1) {
            val y = baseline - (baseline - top) * (values.single().toDouble() / scale).toFloat()
            drawCircle(tone, 4.dp.toPx(), Offset(size.width / 2, y), alpha = reveal.value)
        } else {
            val path = Path()
            val fill = Path()
            values.forEachIndexed { index, value ->
                val x = index * size.width / values.lastIndex
                val y = baseline - (baseline - top) * (value.toDouble() / scale).toFloat()
                if (index == 0) { path.moveTo(x, y); fill.moveTo(x, y) }
                else { path.lineTo(x, y); fill.lineTo(x, y) }
            }
            fill.lineTo(size.width, baseline)
            fill.lineTo(0f, baseline)
            fill.close()
            drawPath(fill, Brush.verticalGradient(listOf(tone.copy(alpha = .24f * reveal.value), Color.Transparent)))
            drawPath(path, tone, alpha = reveal.value, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

@Composable fun DonutChart(values: List<Long>, colors: List<Color>, description: String, modifier: Modifier = Modifier) {
    val sum = values.sum()
    if (sum <= 0L) return
    val motion = remember(values) { Animatable(0f) }
    LaunchedEffect(motion) { motion.animateTo(1f, tween(420)) }
    Canvas(modifier.size(148.dp).semantics { contentDescription = description }) {
        val stroke = 16.dp.toPx()
        val diameter = size.minDimension - stroke
        val offset = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
        var angle = -90f
        values.forEachIndexed { index, value ->
            val span = (value.toDouble() * 360 / sum).toFloat()
            val gap = if (values.size > 1) min(span / 3f, 2.5f) else 0f
            val drawn = min(span, (motion.value * 360 - (angle + 90)).coerceAtLeast(0f))
            if (drawn > gap) drawArc(colors[index % colors.size], angle + gap / 2,
                drawn - gap, false, offset, Size(diameter, diameter), style = Stroke(stroke))
            angle += span
        }
    }
}
