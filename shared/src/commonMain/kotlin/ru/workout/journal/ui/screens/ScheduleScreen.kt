package ru.workout.journal.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.datetime.*
import ru.workout.journal.domain.*
import ru.workout.journal.ui.components.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleScreen(journal: Journal, selectedDate: LocalDate, onDate: (LocalDate) -> Unit, onCreate: () -> Unit, onOpen: (Workout) -> Unit) {
    var picker by remember { mutableStateOf(false) }
    val weekStart = selectedDate.plusDays(-selectedDate.dayOfWeek.ordinal)
    val workouts = journal.workoutsOn(selectedDate)
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        item {
            Text("ТВОЙ ТРЕНИРОВОЧНЫЙ ДНЕВНИК", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Расписание", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
        }
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { picker = true }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = null)
                    Spacer(Modifier.width(8.dp)); Text(dateLabel(selectedDate))
                }
                IconButton(onClick = { onDate(selectedDate.plusDays(-7)) }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Предыдущая неделя") }
                IconButton(onClick = { onDate(selectedDate.plusDays(7)) }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Следующая неделя") }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                repeat(7) { index ->
                    val date = weekStart.plusDays(index)
                    Surface(
                        onClick = { onDate(date) }, modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.medium,
                        color = if (date == selectedDate) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                    ) {
                        Column(Modifier.padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(listOf("ПН", "ВТ", "СР", "ЧТ", "ПТ", "СБ", "ВС")[index], style = MaterialTheme.typography.labelSmall)
                            Spacer(Modifier.height(6.dp)); Text(date.dayOfMonth.toString(), fontWeight = FontWeight.SemiBold)
                            Text(if (journal.workoutsOn(date).isNotEmpty()) "•" else " ", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
        item { Text(dayLabel(selectedDate), style = MaterialTheme.typography.titleLarge) }
        if (workouts.isEmpty()) item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Пока без тренировок", style = MaterialTheme.typography.titleMedium)
                    Text("Добавь упражнения и подходы. После тренировки здесь останутся твои результаты.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        items(workouts, key = { it.id }) { workout ->
            Card(onClick = { onOpen(workout) }, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(workout.title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                        Text(if (workout.completed) "Завершена" else if (workout.exercises.any { e -> e.sets.any { it.actual != null } }) "В процессе" else "План", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    if (workout.seriesId != null) Text("↻ Еженедельно", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    workout.exercises.forEach { exercise ->
                        Column {
                            Text(exercise.name, fontWeight = FontWeight.Medium)
                            Text("${exercise.sets.size} подх. · ${measurementLabel(exercise.kind, exercise.sets.first().planned)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    val sets = workout.exercises.flatMap { it.sets }
                    val done = sets.count { it.actual != null }
                    LinearProgressIndicator(progress = { if (sets.isEmpty()) 0f else done.toFloat() / sets.size }, modifier = Modifier.fillMaxWidth())
                    Text("Выполнено подходов: $done из ${sets.size}", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        item { FilledTonalButton(onClick = onCreate, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.Add, null); Spacer(Modifier.width(8.dp)); Text("Добавить тренировку") } }
        item { Text("Все данные сохраняются только на этом устройстве.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
    if (picker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = selectedDate.toEpochDays().toLong() * 86_400_000)
        DatePickerDialog(onDismissRequest = { picker = false }, confirmButton = {
            TextButton(onClick = { state.selectedDateMillis?.let { onDate(LocalDate.fromEpochDays((it / 86_400_000).toInt())) }; picker = false }) { Text("Выбрать") }
        }, dismissButton = { TextButton(onClick = { picker = false }) { Text("Отмена") } }) { DatePicker(state = state) }
    }
}
