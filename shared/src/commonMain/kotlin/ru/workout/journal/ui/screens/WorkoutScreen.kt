package ru.workout.journal.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.datetime.LocalDate
import ru.workout.journal.domain.*
import ru.workout.journal.ui.components.*

private enum class WorkoutAction { FINISH, DELETE, STOP }

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun WorkoutScreen(
    journal: Journal,
    workout: Workout,
    busy: Boolean,
    onBack: () -> Unit,
    onEditPlan: () -> Unit,
    onEditSchedule: () -> Unit,
    onActual: (String, String, Measurement?, ((String?) -> Unit)?) -> Unit,
    onFinish: () -> Unit,
    onDelete: () -> Unit,
    onStop: () -> Unit,
    onCopy: (LocalDate) -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf<WorkoutAction?>(null) }
    var copyPicker by rememberSaveable(workout.id) { mutableStateOf(false) }
    var editExerciseId by rememberSaveable(workout.id) { mutableStateOf<String?>(null) }
    var editSetId by rememberSaveable(workout.id) { mutableStateOf<String?>(null) }
    val editExercise = workout.exercises.firstOrNull { it.id == editExerciseId }
    val editSetIndex = editExercise?.sets?.indexOfFirst { it.id == editSetId } ?: -1
    val editSet = editExercise?.sets?.getOrNull(editSetIndex)
    val total = workout.exercises.sumOf { it.sets.size }
    val done = workout.exercises.sumOf { exercise -> exercise.sets.count { it.actual != null } }
    BackHandler(enabled = busy) {}

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack, enabled = !busy) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад")
            }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onEditPlan, enabled = !busy) { Text("Изменить план") }
            Box {
                IconButton(onClick = { menu = true }, enabled = !busy) {
                    Icon(Icons.Default.MoreVert, "Действия с тренировкой")
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    if (workout.seriesId != null && journal.series.any { it.id == workout.seriesId }) {
                        DropdownMenuItem(
                            text = { Text("Изменить расписание с этой даты") },
                            onClick = { menu = false; onEditSchedule() },
                        )
                        DropdownMenuItem(
                            text = { Text("Остановить повторы с этой даты") },
                            onClick = { menu = false; confirm = WorkoutAction.STOP },
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Скопировать на другую дату") },
                        onClick = { menu = false; copyPicker = true },
                    )
                    DropdownMenuItem(
                        text = { Text("Удалить эту тренировку", color = MaterialTheme.colorScheme.error) },
                        onClick = { menu = false; confirm = WorkoutAction.DELETE },
                    )
                }
            }
        }

        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "${dayMonthLabel(workout.date)} · ${dayLabel(workout.date).lowercase()}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    JournalTitle(workout.title)
                    if (done < total) {
                        Text(
                            "Нажми ✓, чтобы записать подход по плану.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            workout.exercises.forEach { exercise ->
                item(key = "heading:${exercise.id}") {
                    val previous = remember(journal, exercise.name, exercise.kind, workout.date) {
                        journal.previousResult(ExerciseKey(exercise.name, exercise.kind), workout.date)
                    }
                    ExerciseHeader(exercise, previous)
                }
                exercise.sets.forEachIndexed { index, set ->
                    item(key = "set:${exercise.id}:${set.id}") {
                        ActualSetRow(
                            exercise.kind, set, index + 1, exercise.name, busy,
                            onEdit = { editExerciseId = exercise.id; editSetId = set.id },
                            onUsePlan = { onActual(exercise.id, set.id, set.planned, null) },
                        )
                    }
                }
            }
        }

        JournalFooter {
            if (workout.completed) {
                Text(
                    "Тренировка завершена · $done из $total подх.",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                OutlinedButton(onClick = onBack, enabled = !busy, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text("К расписанию")
                }
            } else {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Сохранено подходов", Modifier.weight(1f), style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("$done из $total", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
                Button(
                    onClick = { if (done == total) onFinish() else confirm = WorkoutAction.FINISH },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                ) { Text("Завершить тренировку") }
            }
        }
    }

    confirm?.let { action ->
        val title = when (action) {
            WorkoutAction.DELETE -> "Удалить тренировку?"
            WorkoutAction.STOP -> "Остановить повторы?"
            WorkoutAction.FINISH -> if (done == 0) "Завершить без результатов?" else "Завершить тренировку?"
        }
        val message = when (action) {
            WorkoutAction.DELETE -> "План и результаты за ${dayMonthLabel(workout.date)} будут удалены."
            WorkoutAction.STOP -> "Будущие повторы с ${dayMonthLabel(workout.date)} исчезнут. Тренировки с результатами сохранятся."
            WorkoutAction.FINISH -> "Сохранено $done из $total подходов. Результаты можно дополнить позже."
        }
        val actionLabel = when (action) {
            WorkoutAction.DELETE -> "Удалить"
            WorkoutAction.STOP -> "Остановить"
            WorkoutAction.FINISH -> "Завершить"
        }
        AlertDialog(
            onDismissRequest = { confirm = null },
            title = { Text(title) },
            text = { Text(message) },
            confirmButton = {
                TextButton(onClick = {
                    confirm = null
                    when (action) {
                        WorkoutAction.DELETE -> onDelete()
                        WorkoutAction.STOP -> onStop()
                        WorkoutAction.FINISH -> onFinish()
                    }
                }) { Text(actionLabel, color = if (action == WorkoutAction.DELETE) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary) }
            },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text("Отмена") } },
        )
    }

    if (copyPicker) {
        JournalDatePicker("Скопировать план на дату", workout.date.plusDays(7), "Скопировать",
            onDismiss = { copyPicker = false },
        ) { target ->
            copyPicker = false
            onCopy(target)
        }
    }

    if (editExercise != null && editSet != null) {
        key(editExercise.id, editSet.id) {
            ActualSetEditor(
                exerciseName = editExercise.name,
                kind = editExercise.kind,
                set = editSet,
                index = editSetIndex + 1,
                busy = busy,
                onSave = { value, result -> onActual(editExercise.id, editSet.id, value, result) },
                onClose = { editExerciseId = null; editSetId = null },
            )
        }
    }
}

@Composable
private fun ExerciseHeader(exercise: Exercise, previous: Pair<LocalDate, List<Measurement>>?) {
    Column(Modifier.padding(top = 22.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(exercise.name, Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleLarge)
            Text(exercise.kind.label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        }
        previous?.let { (date, values) ->
            Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = MaterialTheme.shapes.small) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Text("В прошлый раз · ${dayMonthLabel(date)}", style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary)
                    val summary = values.take(3).joinToString("  /  ") { measurementLabel(exercise.kind, it) }
                    val others = if (values.size > 3) "  ·  ещё ${values.size - 3}" else ""
                    Text(summary + others, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        HorizontalDivider()
    }
}

@Composable
private fun ActualSetRow(
    kind: ExerciseKind,
    set: SetEntry,
    index: Int,
    exerciseName: String,
    busy: Boolean,
    onEdit: () -> Unit,
    onUsePlan: () -> Unit,
) {
    val actual = set.actual
    val colors = MaterialTheme.colorScheme
    val actualText = actual?.let { measurementLabel(kind, it) }
    Row(
        Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Подход $index", style = MaterialTheme.typography.labelLarge)
            Text("План · ${measurementLabel(kind, set.planned)}", style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant)
        }
        OutlinedButton(
            onClick = onEdit,
            enabled = !busy,
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).semantics {
                onClick(label = "Ввести результат · $exerciseName, подход $index", action = null)
            },
            shape = MaterialTheme.shapes.small,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
        ) { Text(actualText ?: "Ввести факт", style = MaterialTheme.typography.labelLarge) }
        if (actual == null) {
            FilledTonalIconButton(onClick = onUsePlan, enabled = !busy, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Default.Check, "По плану · $exerciseName, подход $index")
            }
        } else {
            Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Check, "Результат сохранён", tint = colors.primary)
            }
        }
    }
}
