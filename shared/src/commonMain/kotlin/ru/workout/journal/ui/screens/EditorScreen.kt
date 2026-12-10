package ru.workout.journal.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import ru.workout.journal.domain.*
import ru.workout.journal.ui.components.JournalFooter
import ru.workout.journal.ui.components.JournalTile
import ru.workout.journal.ui.components.JournalTitle
import ru.workout.journal.ui.components.dateLabel
import ru.workout.journal.ui.components.inputNumber
import ru.workout.journal.ui.components.number
import ru.workout.journal.ui.components.weeklyLabel
import kotlin.math.roundToInt

private data class PlannedSetDraft(
    val entry: SetEntry,
    val weight: String,
    val reps: String,
    val duration: String,
    val distance: String,
)

private data class ExerciseDraft(
    val id: String,
    val name: String,
    val kind: ExerciseKind,
    val sets: List<PlannedSetDraft>,
) {
    val hasActual: Boolean get() = sets.any { it.entry.actual != null }
}

private fun SetEntry.toDraft(kind: ExerciseKind) = PlannedSetDraft(
    entry = this,
    weight = planned.weightKg?.let(::inputNumber).orEmpty(),
    reps = planned.reps?.toString().orEmpty(),
    duration = planned.seconds?.let {
        if (kind == ExerciseKind.CARDIO) number(it / 60.0) else it.toString()
    }.orEmpty(),
    distance = planned.distanceKm?.let(::inputNumber).orEmpty(),
)

private fun Exercise.toDraft() = ExerciseDraft(id, name, kind, sets.map { it.toDraft(kind) })

private fun draftSaver(original: List<ExerciseDraft>) = listSaver<List<ExerciseDraft>, String>(
    save = { exercises -> buildList {
        add(exercises.size.toString())
        exercises.forEach { exercise ->
            add(exercise.id); add(exercise.name); add(exercise.kind.name); add(exercise.sets.size.toString())
            exercise.sets.forEach { set ->
                add(set.entry.id); add(set.weight); add(set.reps); add(set.duration); add(set.distance)
            }
        }
    } },
    restore = { saved ->
        val values = saved.iterator()
        List(values.next().toInt()) {
            val id = values.next()
            val name = values.next()
            val kind = ExerciseKind.valueOf(values.next())
            val savedSets = original.firstOrNull { it.id == id }?.sets.orEmpty()
            val sets = List(values.next().toInt()) {
                val setId = values.next()
                val entry = savedSets.firstOrNull { it.entry.id == setId }?.entry
                    ?: SetEntry(id = setId, planned = defaultPlanned(kind))
                PlannedSetDraft(entry, values.next(), values.next(), values.next(), values.next())
            }
            ExerciseDraft(id, name, kind, sets)
        }
    },
)

private fun defaultPlanned(kind: ExerciseKind) = when (kind) {
    ExerciseKind.STRENGTH -> Measurement(weightKg = 0.0, reps = 10)
    ExerciseKind.TIMED -> Measurement(seconds = 45)
    ExerciseKind.CARDIO -> Measurement(seconds = 1200)
}

private fun ExerciseDraft.toExercise(): Exercise {
    require(name.isNotBlank()) { "Укажи название каждого упражнения." }
    require(sets.isNotEmpty()) { "Добавь хотя бы один подход в упражнение «$name»." }
    return Exercise(id, name, kind, sets.mapIndexed { index, draft ->
        val measured = when (kind) {
            ExerciseKind.STRENGTH -> Measurement(
                weightKg = parseDecimal(draft.weight),
                reps = draft.reps.trim().toIntOrNull(),
            )
            ExerciseKind.TIMED -> Measurement(seconds = draft.duration.trim().toIntOrNull())
            ExerciseKind.CARDIO -> {
                val minutes = parseDecimal(draft.duration)
                require(minutes != null && minutes > 0 && minutes <= 10_080) {
                    "«$name», подход ${index + 1}: введи длительность в минутах."
                }
                require(draft.distance.isBlank() || parseDecimal(draft.distance) != null) {
                    "«$name», подход ${index + 1}: проверь дистанцию."
                }
                Measurement(
                    seconds = (minutes * 60).roundToInt(),
                    distanceKm = if (draft.distance.isBlank()) null else parseDecimal(draft.distance),
                )
            }
        }
        val validation = validateMeasurement(kind, measured)
        require(validation == null) { "«$name», подход ${index + 1}: $validation" }
        draft.entry.copy(planned = measured)
    })
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalComposeUiApi::class)
@Composable
fun EditorScreen(
    initial: Workout,
    initialWeekly: Boolean,
    editSchedule: Boolean,
    busy: Boolean,
    onSave: (Workout, Boolean) -> Unit,
    onBack: () -> Unit,
) {
    val originalDrafts = remember(initial.id, initial.date, editSchedule) { initial.exercises.map { it.toDraft() } }
    var title by rememberSaveable(initial.id, initial.date, editSchedule) { mutableStateOf(initial.title) }
    var drafts by rememberSaveable(initial.id, initial.date, editSchedule, stateSaver = draftSaver(originalDrafts)) { mutableStateOf(originalDrafts) }
    var weekly by rememberSaveable(initial.id, initial.date, editSchedule) { mutableStateOf(initialWeekly) }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmBack by remember { mutableStateOf(false) }
    var focusExerciseId by remember { mutableStateOf<String?>(null) }
    val dirty = title != initial.title || drafts != originalDrafts || weekly != initialWeekly
    BackHandler(enabled = dirty || busy) { if (!busy) confirmBack = true }

    fun updateExercise(index: Int, change: (ExerciseDraft) -> ExerciseDraft) {
        drafts = drafts.mapIndexed { i, exercise -> if (i == index) change(exercise) else exercise }
        error = null
    }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { if (dirty) confirmBack = true else onBack() }, enabled = !busy) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
            }
            Text(dateLabel(initial.date), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Column(
            Modifier.weight(1f).fillMaxWidth()
                .verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            JournalTitle(when {
                editSchedule -> "Изменить расписание"
                initial.title.isEmpty() -> "Новая тренировка"
                else -> "Изменить план"
            })
            if (editSchedule) {
                Text(
                    "План изменится с выбранной даты. Прошлые тренировки и уже введённые результаты сохранятся.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            } else if (initial.title.isEmpty() && drafts.isEmpty()) {
                Text("Начни с одного упражнения. План можно дополнить позже.", style = MaterialTheme.typography.bodyMedium)
            }
            OutlinedTextField(
                value = title,
                onValueChange = { title = it; error = null },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Название тренировки") },
                singleLine = true,
                enabled = !busy,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            )
            if (initial.seriesId == null) {
                JournalTile(color = MaterialTheme.colorScheme.secondaryContainer) {
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 60.dp)
                            .toggleable(value = weekly, enabled = !busy, role = Role.Switch, onValueChange = { weekly = it })
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Повторять тренировку", style = MaterialTheme.typography.titleMedium)
                            Text(weeklyLabel(initial.date), style = MaterialTheme.typography.bodySmall)
                        }
                        Switch(checked = weekly, onCheckedChange = null, enabled = !busy)
                    }
                }
            }
            drafts.forEachIndexed { exerciseIndex, exercise ->
                key(exercise.id) {
                    val nameFocus = remember { FocusRequester() }
                    LaunchedEffect(focusExerciseId) {
                        if (focusExerciseId == exercise.id) {
                            nameFocus.requestFocus()
                            focusExerciseId = null
                        }
                    }
                    JournalTile {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Упражнение ${exerciseIndex + 1}", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                                IconButton(
                                    onClick = { drafts = drafts.filterIndexed { i, _ -> i != exerciseIndex } },
                                    enabled = !busy && !exercise.hasActual,
                                ) { Icon(Icons.Default.DeleteOutline, contentDescription = "Удалить упражнение ${exerciseIndex + 1}") }
                            }
                            OutlinedTextField(
                                value = exercise.name,
                                onValueChange = { name -> updateExercise(exerciseIndex) { it.copy(name = name) } },
                                modifier = Modifier.fillMaxWidth().focusRequester(nameFocus), label = { Text("Название упражнения") },
                                enabled = !busy, singleLine = true,
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                ExerciseKind.entries.forEach { kind ->
                                    FilterChip(
                                        selected = exercise.kind == kind,
                                        onClick = {
                                            updateExercise(exerciseIndex) { old ->
                                                if (old.kind == kind) old else old.copy(kind = kind, sets = old.sets.map { set ->
                                                    set.entry.copy(planned = defaultPlanned(kind)).toDraft(kind)
                                                })
                                            }
                                        },
                                        label = { Text(kind.label) },
                                        enabled = !busy && !exercise.hasActual,
                                    )
                                }
                            }
                            if (exercise.hasActual) Text(
                                "Чтобы поменять тип упражнения, сначала удали все его результаты. Чтобы удалить подход, удали его результат.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            exercise.sets.forEachIndexed { setIndex, set ->
                                key(set.entry.id) {
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Text("Подход ${setIndex + 1}", Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
                                        IconButton(
                                            onClick = { updateExercise(exerciseIndex) { it.copy(sets = it.sets.filterIndexed { i, _ -> i != setIndex }) } },
                                            enabled = !busy && set.entry.actual == null && exercise.sets.size > 1,
                                        ) { Icon(Icons.Default.DeleteOutline, contentDescription = "Удалить подход ${setIndex + 1}") }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        fun changeSet(change: (PlannedSetDraft) -> PlannedSetDraft) {
                                            updateExercise(exerciseIndex) { old ->
                                                old.copy(sets = old.sets.mapIndexed { i, item -> if (i == setIndex) change(item) else item })
                                            }
                                        }
                                        when (exercise.kind) {
                                            ExerciseKind.STRENGTH -> {
                                                PlanNumberField(set.weight, { value -> changeSet { it.copy(weight = value) } }, "Вес, кг", !busy, Modifier.weight(1f))
                                                PlanNumberField(set.reps, { value -> changeSet { it.copy(reps = value) } }, "Повторения", !busy, Modifier.weight(1f), integer = true)
                                            }
                                            ExerciseKind.TIMED -> PlanNumberField(set.duration, { value -> changeSet { it.copy(duration = value) } }, "Время, сек", !busy, Modifier.weight(1f), integer = true)
                                            ExerciseKind.CARDIO -> {
                                                PlanNumberField(set.duration, { value -> changeSet { it.copy(duration = value) } }, "Время, мин", !busy, Modifier.weight(1f))
                                                PlanNumberField(
                                                    set.distance, { value -> changeSet { it.copy(distance = value) } },
                                                    "Дистанция, км", !busy, Modifier.weight(1f),
                                                    supportingText = { Text("Необязательно") },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            TextButton(
                                onClick = {
                                    updateExercise(exerciseIndex) { old ->
                                        val last = old.sets.lastOrNull()
                                        val next = last?.copy(entry = SetEntry(planned = last.entry.planned))
                                            ?: SetEntry(planned = defaultPlanned(old.kind)).toDraft(old.kind)
                                        old.copy(sets = old.sets + next)
                                    }
                                }, enabled = !busy,
                            ) { Icon(Icons.Default.Add, null); Spacer(Modifier.width(6.dp)); Text("Добавить подход") }
                        }
                    }
                }
            }
            OutlinedButton(
                onClick = {
                    val exercise = Exercise(
                        name = "",
                        kind = ExerciseKind.STRENGTH,
                        sets = listOf(SetEntry(planned = defaultPlanned(ExerciseKind.STRENGTH))),
                    ).toDraft()
                    drafts = drafts + exercise
                    focusExerciseId = exercise.id
                    error = null
                }, enabled = !busy, modifier = Modifier.fillMaxWidth(),
            ) { Icon(Icons.Default.Add, null); Spacer(Modifier.width(8.dp)); Text("Добавить упражнение") }
        }
        JournalFooter {
            error?.let {
                Text(
                    it,
                    Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Button(
                onClick = {
                    try {
                        require(title.isNotBlank()) { "Укажи название тренировки." }
                        require(drafts.isNotEmpty()) { "Добавь хотя бы одно упражнение." }
                        val exercises = drafts.map { it.toExercise() }
                        error = null
                        onSave(initial.copy(title = title, exercises = exercises), weekly)
                    } catch (validation: IllegalArgumentException) {
                        error = validation.message ?: "Проверь данные плана."
                    }
                }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp), enabled = !busy,
            ) { Text(if (busy) "Сохраняем…" else "Сохранить план") }
        }
    }
    if (confirmBack) AlertDialog(
        onDismissRequest = { confirmBack = false },
        title = { Text("Не сохранять изменения?") },
        text = { Text("Введённые изменения плана будут потеряны.") },
        confirmButton = { TextButton(onClick = { confirmBack = false; onBack() }) { Text("Выйти без сохранения") } },
        dismissButton = { TextButton(onClick = { confirmBack = false }) { Text("Продолжить редактирование") } },
    )
}

@Composable
private fun PlanNumberField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    enabled: Boolean,
    modifier: Modifier,
    integer: Boolean = false,
    supportingText: (@Composable () -> Unit)? = null,
) = OutlinedTextField(
    value = value, onValueChange = onChange, modifier = modifier,
    label = { Text(label) }, supportingText = supportingText, singleLine = true, enabled = enabled,
    keyboardOptions = KeyboardOptions(keyboardType = if (integer) KeyboardType.Number else KeyboardType.Decimal, imeAction = ImeAction.Next),
)
