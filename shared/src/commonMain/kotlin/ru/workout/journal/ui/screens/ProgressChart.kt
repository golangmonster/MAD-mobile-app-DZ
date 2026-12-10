package ru.workout.journal.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.datetime.LocalDate
import ru.workout.journal.domain.ProgressPoint
import ru.workout.journal.ui.components.dateLabel
import ru.workout.journal.ui.components.number
import ru.workout.journal.ui.components.shortDateLabel

@Composable
internal fun ProgressChart(
    points: List<ProgressPoint>,
    unit: String,
    selected: LocalDate,
    onSelect: (LocalDate) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val scale = points.maxOf { it.value }.takeIf { it > 0.0 } ?: 1.0

    Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        points.forEach { point ->
            val active = point.date == selected
            val barHeight = if (point.value > 0.0) (104.dp * (point.value / scale).toFloat()).coerceAtLeast(1.dp) else 0.dp
            val value = number(point.value)
            val label = "${dateLabel(point.date)}, $value $unit"
            Column(
                Modifier.weight(1f)
                    .clip(MaterialTheme.shapes.small)
                    .selectable(active, role = Role.Tab, onClick = { onSelect(point.date) })
                    .semantics { contentDescription = label },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.fillMaxWidth().height(150.dp), contentAlignment = Alignment.BottomCenter) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(value, Modifier.clearAndSetSemantics {},
                            style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(6.dp))
                        Box(
                            Modifier.fillMaxWidth(0.58f)
                                .height(barHeight)
                                .background(
                                    if (active) colors.primary else colors.primary.copy(alpha = 0.64f),
                                    RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp),
                                ),
                        )
                    }
                    Box(Modifier.fillMaxWidth().height(1.dp).background(colors.outlineVariant))
                }
                Text(
                    shortDateLabel(point.date),
                    Modifier.padding(horizontal = 2.dp, vertical = 7.dp).clearAndSetSemantics {},
                    style = MaterialTheme.typography.labelSmall,
                    color = if (active) colors.primary else colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
