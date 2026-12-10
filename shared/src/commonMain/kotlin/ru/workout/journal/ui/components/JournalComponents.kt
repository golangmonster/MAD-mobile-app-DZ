package ru.workout.journal.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.datetime.LocalDate

@Composable
internal fun JournalTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier.semantics { heading() }, style = MaterialTheme.typography.headlineLarge)
}

@Composable
internal fun JournalTile(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.surface,
    contentColor: Color = contentColorFor(color),
    content: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = color,
        contentColor = contentColor,
        border = if (color == colors.surface) BorderStroke(1.dp, colors.outlineVariant) else null,
        content = content,
    )
}

@Composable
internal fun JournalEmptyState(
    icon: ImageVector,
    title: String,
    detail: String,
    action: @Composable (ColumnScope.() -> Unit)? = null,
) {
    JournalTile {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.secondaryContainer) {
                Icon(icon, contentDescription = null, modifier = Modifier.padding(9.dp).size(20.dp))
            }
            Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
            Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            action?.invoke(this)
        }
    }
}

@Composable
internal fun JournalFooter(content: @Composable ColumnScope.() -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.fillMaxWidth()) {
            HorizontalDivider()
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                content = content,
            )
        }
    }
}

private const val MillisPerDay = 86_400_000L

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun JournalDatePicker(
    title: String,
    initialDate: LocalDate,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onSelect: (LocalDate) -> Unit,
) {
    val state = rememberDatePickerState(initialSelectedDateMillis = initialDate.toEpochDays().toLong() * MillisPerDay)
    val selectedDate = state.selectedDateMillis?.let { LocalDate.fromEpochDays((it / MillisPerDay).toInt()) }
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                enabled = selectedDate != null,
                onClick = { selectedDate?.let(onSelect) },
            ) { Text(confirmLabel) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    ) {
        DatePicker(
            state,
            title = { Text(title, Modifier.padding(start = 24.dp, top = 16.dp)) },
            headline = {
                Text(
                    selectedDate?.let(::dateLabel) ?: "Выбери дату",
                    Modifier.padding(start = 24.dp, end = 12.dp, bottom = 12.dp),
                    style = MaterialTheme.typography.titleLarge,
                )
            },
        )
    }
}
