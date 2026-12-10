package ru.workout.journal.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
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
internal fun JournalEmptyState(
    icon: ImageVector,
    title: String,
    detail: String,
    action: @Composable (ColumnScope.() -> Unit)? = null,
) {
    Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
            Text(detail, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
