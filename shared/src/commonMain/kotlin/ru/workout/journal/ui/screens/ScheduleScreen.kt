package ru.workout.journal.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import kotlinx.datetime.LocalDate
import ru.workout.journal.domain.Journal
import ru.workout.journal.domain.Workout
import ru.workout.journal.domain.plusDays
import ru.workout.journal.domain.workoutsOn
import ru.workout.journal.ui.components.*
import kotlin.math.roundToInt

@Composable
fun ScheduleScreen(
    journal: Journal,
    selectedDate: LocalDate,
    today: LocalDate,
    onDate: (LocalDate) -> Unit,
    onCreate: () -> Unit,
    onOpen: (Workout) -> Unit,
) {
    var showPicker by rememberSaveable { mutableStateOf(false) }
    val weekStart = selectedDate.plusDays(-selectedDate.dayOfWeek.ordinal)
    val week = remember(journal, weekStart) {
        List(7) { index -> weekStart.plusDays(index).let { it to journal.workoutsOn(it) } }
    }
    val workouts = week[selectedDate.dayOfWeek.ordinal].second

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item { JournalTitle("Расписание") }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = { showPicker = true },
                        modifier = Modifier.weight(1f).semantics { onClick(label = "Выбрать дату", action = null) },
                        contentPadding = PaddingValues(end = 4.dp),
                    ) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(monthLabel(selectedDate), style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.Default.ExpandMore, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                    IconButton(onClick = { onDate(selectedDate.plusDays(-7)) }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Предыдущая неделя")
                    }
                    IconButton(onClick = { onDate(selectedDate.plusDays(7)) }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Следующая неделя")
                    }
                }
                WeekStrip(week, selectedDate, today, onDate)
            }
        }
        item {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "${dayLabel(selectedDate)}, ${dayMonthLabel(selectedDate)}",
                    Modifier.weight(1f).semantics { heading() },
                    style = MaterialTheme.typography.titleMedium,
                )
                if (selectedDate == today) {
                    Text("Сегодня", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                } else {
                    TextButton(onClick = { onDate(today) }) { Text("Сегодня") }
                }
            }
        }
        if (workouts.isEmpty()) {
            item {
                JournalEmptyState(
                    Icons.Default.CalendarMonth,
                    "Пока без тренировок",
                    "Составь план на этот день. К нему можно будет добавить результат после тренировки.",
                ) { AddWorkoutButton(onCreate, primary = true) }
            }
        } else {
            items(workouts, key = { it.id }) { workout -> WorkoutCard(workout) { onOpen(workout) } }
            item { AddWorkoutButton(onCreate, primary = false) }
        }
    }

    if (showPicker) {
        JournalDatePicker("Дата тренировки", selectedDate, "Выбрать", onDismiss = { showPicker = false }) {
            onDate(it)
            showPicker = false
        }
    }
}

@Composable
private fun WeekStrip(
    week: List<Pair<LocalDate, List<Workout>>>,
    selectedDate: LocalDate,
    today: LocalDate,
    onDate: (LocalDate) -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val spacing = 3.dp
        val dayWidth = ((maxWidth - spacing * 6) / 7).coerceAtLeast(48.dp)
        val stripScroll = rememberScrollState()
        val density = LocalDensity.current
        val selectedOffset = with(density) {
            ((dayWidth + spacing).toPx() * (selectedDate.dayOfWeek.ordinal + 0.5f) - maxWidth.toPx() / 2f)
                .roundToInt().coerceAtLeast(0)
        }
        LaunchedEffect(selectedOffset, stripScroll.maxValue) {
            if (stripScroll.maxValue > 0) stripScroll.scrollTo(selectedOffset.coerceAtMost(stripScroll.maxValue))
        }
        Row(
            Modifier.selectableGroup().horizontalScroll(stripScroll),
            horizontalArrangement = Arrangement.spacedBy(spacing),
        ) {
            week.forEachIndexed { index, (date, workouts) ->
                DayCell(date, shortWeekdays[index], date == selectedDate, date == today, workouts.isNotEmpty(),
                    Modifier.width(dayWidth), onClick = { onDate(date) })
            }
        }
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    weekday: String,
    selected: Boolean,
    isToday: Boolean,
    hasWorkout: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.medium
    val label = "${dayLabel(date)}, ${dateLabel(date)}"
    val state = listOfNotNull("Сегодня".takeIf { isToday }, "Есть тренировка".takeIf { hasWorkout }).joinToString(", ")

    Surface(
        modifier,
        shape = shape,
        color = if (selected) colors.primary else colors.surface,
        contentColor = if (selected) colors.onPrimary else colors.onSurface,
        border = if (isToday && !selected) BorderStroke(1.dp, colors.outlineVariant) else null,
    ) {
        Column(
            Modifier
                .clip(shape)
                .selectable(selected, role = Role.Tab, onClick = onClick)
                .semantics {
                    contentDescription = label
                    if (state.isNotEmpty()) stateDescription = state
                }
                .sizeIn(minHeight = 70.dp)
                .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
        ) {
            Text(weekday, Modifier.clearAndSetSemantics {}, style = MaterialTheme.typography.labelSmall,
                color = if (selected) colors.onPrimary else colors.onSurfaceVariant)
            Text(date.dayOfMonth.toString(), Modifier.clearAndSetSemantics {}, style = MaterialTheme.typography.titleMedium)
            val dot = if (!hasWorkout) androidx.compose.ui.graphics.Color.Transparent else if (selected) colors.onPrimary else colors.primary
            Box(Modifier.size(4.dp).background(dot, CircleShape))
        }
    }
}

@Composable
private fun WorkoutCard(workout: Workout, onOpen: () -> Unit) {
    val total = workout.exercises.sumOf { it.sets.size }
    val done = workout.exercises.sumOf { exercise -> exercise.sets.count { it.actual != null } }
    val status = when {
        workout.completed -> "Завершена"
        done > 0 -> "В процессе"
        else -> "Запланирована"
    }
    val action = when {
        workout.completed -> "Посмотреть результаты"
        done > 0 -> "Продолжить тренировку"
        else -> "Начать тренировку"
    }

    Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(workout.title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
                Text(
                    if (done == 0) status else "$status · $done из $total подх.",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                if (workout.seriesId != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Repeat, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(weeklyLabel(workout.date), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            workout.exercises.take(3).forEachIndexed { index, exercise ->
                if (index > 0) HorizontalDivider()
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(exercise.name, style = MaterialTheme.typography.titleMedium)
                    val first = exercise.sets.firstOrNull()?.planned
                    val summary = when {
                        first == null -> "Без подходов"
                        exercise.sets.size == 1 -> measurementLabel(exercise.kind, first)
                        exercise.sets.all { it.planned == first } ->
                            "${exercise.sets.size} подх. · ${measurementLabel(exercise.kind, first)}"
                        else -> "${exercise.sets.size} подх. · разные значения в плане"
                    }
                    Text(summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (workout.exercises.size > 3) {
                Text("Другие упражнения · ${workout.exercises.size - 3}", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Button(onClick = onOpen, modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)) { Text(action) }
        }
    }
}

@Composable
private fun AddWorkoutButton(onClick: () -> Unit, primary: Boolean) {
    val content: @Composable RowScope.() -> Unit = {
        Icon(Icons.Default.Add, null)
        Spacer(Modifier.width(8.dp))
        Text("Добавить тренировку")
    }
    val modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)
    if (primary) Button(onClick, modifier, content = content)
    else OutlinedButton(onClick, modifier, content = content)
}
