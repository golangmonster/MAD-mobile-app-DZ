package ru.workout.journal.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.datetime.LocalDate
import ru.workout.journal.domain.*
import ru.workout.journal.ui.components.*
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun WorkoutScreen(
    journal: Journal, workout: Workout, busy: Boolean,
    onBack: () -> Unit, onEditPlan: () -> Unit, onEditSchedule: () -> Unit,
    onActual: (String, String, Measurement?) -> Unit, onFinish: () -> Unit,
    onDelete: () -> Unit, onStop: () -> Unit, onCopy: (LocalDate) -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf<String?>(null) }
    var copyPicker by remember { mutableStateOf(false) }
    val dirtySets = remember(workout.id) { mutableStateMapOf<String, Boolean>() }
    val dirty = dirtySets.values.any { it }
    fun leave(action: () -> Unit) { if (dirty) confirm = "draft" else action() }
    BackHandler(enabled = dirty || busy) { if (!busy) confirm = "draft" }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { leave(onBack) }, enabled = !busy) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад") }
            Text(dateLabel(workout.date), modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
            Box {
                IconButton(onClick = { menu = true }, enabled = !busy) { Icon(Icons.Default.MoreVert, "Действия с тренировкой") }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text("Изменить план на этот день") }, onClick = { menu = false; if (dirty) confirm = "saveFirst" else onEditPlan() })
                    if (workout.seriesId != null) {
                        DropdownMenuItem(text = { Text("Изменить расписание с этой даты") }, onClick = { menu = false; if (dirty) confirm = "saveFirst" else onEditSchedule() })
                        DropdownMenuItem(text = { Text("Остановить повторы с этой даты") }, onClick = { menu = false; confirm = if (dirty) "saveFirst" else "stop" })
                    }
                    DropdownMenuItem(text = { Text("Скопировать на другую дату") }, onClick = { menu = false; if (dirty) confirm = "saveFirst" else copyPicker = true })
                    DropdownMenuItem(text = { Text("Удалить только эту тренировку", color = MaterialTheme.colorScheme.error) }, onClick = { menu = false; confirm = "delete" })
                }
            }
        }
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
            item {
                Text(workout.title, style = MaterialTheme.typography.headlineLarge)
                Text(if (workout.completed) "Завершена · результаты можно исправить" else "Заполни факт и сохрани каждый подход кнопкой ✓", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
            workout.exercises.forEach { exercise ->
                item(key = "heading:${exercise.id}") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(exercise.name, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                            Text(exercise.kind.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        val previous = journal.previousResult(ExerciseKey(exercise.name, exercise.kind), workout.date)
                        if (previous != null) {
                            Text("Прошлый результат · ${dateLabel(previous.first)}\n${previous.second.joinToString("; ") { measurementLabel(exercise.kind, it) }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                exercise.sets.forEachIndexed { index, set ->
                    item(key = "set:${exercise.id}:${set.id}") {
                        ActualSetRow(exercise.kind, set, index + 1, busy,
                            onDirty = { dirtySets["${exercise.id}:${set.id}"] = it },
                            onSave = { onActual(exercise.id, set.id, it) })
                    }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val sets = workout.exercises.flatMap { it.sets }
                    Text("Сохранено подходов: ${sets.count { it.actual != null }} из ${sets.size}", style = MaterialTheme.typography.bodyMedium)
                    if (!workout.completed) Button(onClick = { confirm = if (dirty) "saveFirst" else "finish" }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("Завершить тренировку") }
                    Text("Пустые подходы не попадут в статистику. План остаётся отдельно от фактических результатов.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
    confirm?.let { action ->
        val title = when (action) {
            "delete" -> "Удалить тренировку?"; "stop" -> "Остановить повторения?"
            "draft" -> "Выйти без сохранения подходов?"; "saveFirst" -> "Есть несохранённые подходы"
            else -> "Завершить тренировку?"
        }
        val message = when (action) {
            "delete" -> "План и результаты только этой тренировки будут удалены. Отменить удаление нельзя."
            "stop" -> "С этой даты новые повторы не появятся. Тренировки с уже сохранёнными результатами останутся."
            "draft" -> "Несохранённые значения будут потеряны. Уже сохранённые результаты останутся."
            "saveFirst" -> "Сначала нажми ✓ рядом с изменёнными подходами или верни их сохранённые значения."
            else -> "В графики попадут только сохранённые результаты. Незавершённые подходы можно будет заполнить позднее."
        }
        AlertDialog(onDismissRequest = { confirm = null }, title = { Text(title) }, text = { Text(message) }, confirmButton = {
            TextButton(onClick = {
                confirm = null
                when (action) { "delete" -> onDelete(); "stop" -> onStop(); "draft" -> onBack(); "finish" -> onFinish() }
            }) { Text(if (action == "saveFirst") "Понятно" else "Продолжить") }
        }, dismissButton = { if (action != "saveFirst") TextButton(onClick = { confirm = null }) { Text("Отмена") } })
    }
    if (copyPicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = workout.date.plusDays(7).toEpochDays().toLong() * 86_400_000)
        DatePickerDialog(onDismissRequest = { copyPicker = false }, confirmButton = {
            TextButton(onClick = { state.selectedDateMillis?.let { onCopy(LocalDate.fromEpochDays((it / 86_400_000).toInt())) }; copyPicker = false }) { Text("Скопировать") }
        }, dismissButton = { TextButton(onClick = { copyPicker = false }) { Text("Отмена") } }) { DatePicker(state) }
    }
}

@Composable
private fun ActualSetRow(kind: ExerciseKind, set: SetEntry, index: Int, busy: Boolean, onDirty: (Boolean) -> Unit, onSave: (Measurement?) -> Unit) {
    val savedA = when (kind) {
        ExerciseKind.STRENGTH -> set.actual?.weightKg?.let(::number).orEmpty()
        ExerciseKind.TIMED -> set.actual?.seconds?.toString().orEmpty()
        ExerciseKind.CARDIO -> set.actual?.seconds?.let { number(it / 60.0) }.orEmpty()
    }
    val savedB = if (kind == ExerciseKind.STRENGTH) set.actual?.reps?.toString().orEmpty() else set.actual?.distanceKm?.let(::number).orEmpty()
    var first by rememberSaveable(set.id, savedA) { mutableStateOf(savedA) }
    var second by rememberSaveable(set.id, savedB) { mutableStateOf(savedB) }
    var error by remember { mutableStateOf<String?>(null) }
    val dirty = first != savedA || second != savedB
    LaunchedEffect(dirty) { onDirty(dirty) }
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Подход $index", style = MaterialTheme.typography.titleSmall)
                Text(if (set.actual == null) "Не выполнен" else if (dirty) "Есть изменения" else "Сохранён ✓", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
            Text("План: ${measurementLabel(kind, set.planned)}", style = MaterialTheme.typography.bodySmall)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = first, onValueChange = { first = it; error = null }, label = { Text(when (kind) { ExerciseKind.STRENGTH -> "Факт, кг"; ExerciseKind.TIMED -> "Факт, сек"; ExerciseKind.CARDIO -> "Факт, мин" }) },
                    modifier = Modifier.weight(1f), singleLine = true, enabled = !busy,
                    keyboardOptions = KeyboardOptions(keyboardType = if (kind == ExerciseKind.TIMED) KeyboardType.Number else KeyboardType.Decimal),
                )
                if (kind != ExerciseKind.TIMED) OutlinedTextField(
                    value = second, onValueChange = { second = it; error = null }, label = { Text(if (kind == ExerciseKind.STRENGTH) "Повторения" else "Км (необяз.)") },
                    modifier = Modifier.weight(1f), singleLine = true, enabled = !busy,
                    keyboardOptions = KeyboardOptions(keyboardType = if (kind == ExerciseKind.STRENGTH) KeyboardType.Number else KeyboardType.Decimal),
                )
                IconButton(enabled = !busy && dirty, onClick = {
                    val parsed = when (kind) {
                        ExerciseKind.STRENGTH -> Measurement(parseDecimal(first), second.trim().toIntOrNull())
                        ExerciseKind.TIMED -> Measurement(seconds = first.trim().toIntOrNull())
                        ExerciseKind.CARDIO -> Measurement(seconds = parseDecimal(first)?.takeIf { it > 0 && it <= 10_080 }?.let { (it * 60).roundToInt() }, distanceKm = if (second.isBlank()) null else parseDecimal(second))
                    }
                    val invalidDistance = kind == ExerciseKind.CARDIO && second.isNotBlank() && parseDecimal(second) == null
                    error = if (invalidDistance) "Введи дистанцию числом." else validateMeasurement(kind, parsed)
                    if (error == null) onSave(parsed)
                }) { Icon(Icons.Default.Check, "Сохранить подход $index") }
            }
            if (set.actual != null) TextButton(onClick = { onSave(null) }, enabled = !busy) { Text("Очистить результат") }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        }
    }
}
