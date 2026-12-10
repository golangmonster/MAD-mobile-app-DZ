package ru.workout.journal.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.datetime.LocalDate
import ru.workout.journal.domain.ProgressPoint
import ru.workout.journal.ui.components.number
import ru.workout.journal.ui.components.shortDateLabel

@Composable
internal fun ProgressChart(
    points: List<ProgressPoint>,
    selected: LocalDate,
    pointLabel: (ProgressPoint) -> String,
    trackHeight: Dp = 98.dp,
    onSelect: (LocalDate) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val scale = points.maxOfOrNull { it.value }?.takeIf { it > 0.0 } ?: 1.0

    Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        points.forEach { point ->
            val active = point.date == selected
            val barHeight = if (point.value > 0.0) (trackHeight * (point.value / scale).toFloat()).coerceAtLeast(2.dp) else 0.dp
            Column(
                Modifier.weight(1f)
                    .clip(MaterialTheme.shapes.small)
                    .background(if (active) colors.secondaryContainer else Color.Transparent)
                    .selectable(active, role = Role.Tab, onClick = { onSelect(point.date) })
                    .semantics { contentDescription = pointLabel(point) }
                    .padding(horizontal = 2.dp, vertical = 7.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(
                    number(point.value),
                    Modifier.clearAndSetSemantics {},
                    style = MaterialTheme.typography.labelMedium,
                    color = if (active) colors.onSecondaryContainer else colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Box(
                    Modifier.widthIn(max = 52.dp).fillMaxWidth(0.55f).height(trackHeight)
                        .clip(CircleShape).background(colors.surfaceContainerHighest),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    if (barHeight > 0.dp) {
                        Box(Modifier.fillMaxWidth().height(barHeight)
                            .background(if (active) colors.primary else colors.tertiary, CircleShape))
                    }
                }
                Text(
                    shortDateLabel(point.date),
                    Modifier.clearAndSetSemantics {},
                    style = MaterialTheme.typography.labelSmall,
                    color = if (active) colors.onSecondaryContainer else colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
