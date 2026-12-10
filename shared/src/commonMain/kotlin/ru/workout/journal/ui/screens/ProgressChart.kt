package ru.workout.journal.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import ru.workout.journal.domain.ProgressPoint
import kotlin.math.max

@Composable
internal fun ProgressChart(points: List<ProgressPoint>, unit: String) {
    if (points.isEmpty()) return
    val accent = MaterialTheme.colorScheme.primary
    val grid = MaterialTheme.colorScheme.outlineVariant
    val background = MaterialTheme.colorScheme.surface
    val maximum = max(points.maxOf { it.value } * 1.15, 1.0)
    val description = "График, $unit. " + points.joinToString("; ") { "${it.date}: ${progressNumber(it.value)}" }

    Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) { contentDescription = description }) {
        Column(
            modifier = Modifier.width(52.dp).height(190.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.Start,
        ) {
            (3 downTo 0).forEach { tick ->
                Text(progressNumber(maximum * tick / 3), style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Column(Modifier.weight(1f)) {
            Canvas(Modifier.fillMaxWidth().height(190.dp)) {
                val inset = 7.dp.toPx()
                val left = inset
                val right = size.width - inset
                val top = inset
                val bottom = size.height - inset
                val firstDay = points.first().date.toEpochDays()
                val dayRange = points.last().date.toEpochDays() - firstDay
                (0..3).forEach { tick ->
                    val y = bottom - (bottom - top) * tick / 3f
                    drawLine(grid, Offset(left, y), Offset(right, y), strokeWidth = 1.dp.toPx())
                }
                val coordinates = points.map { point ->
                    val x = if (dayRange.toLong() == 0L) (left + right) / 2 else
                        left + (right - left) * (point.date.toEpochDays() - firstDay).toFloat() / dayRange
                    Offset(x, bottom - (bottom - top) * (point.value / maximum).toFloat())
                }
                val line = Path().apply {
                    coordinates.forEachIndexed { index, p -> if (index == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }
                }
                if (coordinates.size > 1) drawPath(line, accent, style = Stroke(width = 2.5.dp.toPx()))
                coordinates.forEach { point ->
                    drawCircle(background, radius = 5.dp.toPx(), center = point)
                    drawCircle(accent, radius = 3.5.dp.toPx(), center = point)
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = if (points.size == 1) Arrangement.Center else Arrangement.SpaceBetween) {
                Text(points.first().date.toString(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (points.size > 1) Text(points.last().date.toString(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("Дата", Modifier.align(Alignment.CenterHorizontally).padding(top = 4.dp),
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
