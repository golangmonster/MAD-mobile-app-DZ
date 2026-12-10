package ru.workout.journal.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import ru.workout.journal.domain.*
import ru.workout.journal.ui.components.*

private const val ChartPointCount = 5

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProgressScreen(journal: Journal, onSchedule: (() -> Unit)? = null) {
    val keys = remember(journal) { journal.exerciseKeys() }
    var selectedName by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedKind by rememberSaveable { mutableStateOf<String?>(null) }
    var showPicker by rememberSaveable { mutableStateOf(false) }
    val selected = keys.firstOrNull { it.name == selectedName && it.kind.name == selectedKind } ?: keys.firstOrNull()
    var metricName by rememberSaveable(selected) { mutableStateOf<String?>(null) }
    val metrics = selected?.kind?.metrics().orEmpty()
    val metric = metrics.firstOrNull { it.name == metricName } ?: metrics.firstOrNull()
    var focusedDate by rememberSaveable(selected, metric) { mutableStateOf<String?>(null) }
    val points = remember(journal, selected, metric) {
        if (selected == null || metric == null) emptyList() else statistics(journal, selected, metric)
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { JournalTitle("Прогресс") }
        if (selected == null || metric == null) {
            item {
                JournalEmptyState(
                    Icons.AutoMirrored.Filled.ShowChart,
                    "Здесь появится твой прогресс",
                    "Сохрани хотя бы один подход и заверши тренировку, чтобы увидеть первый результат.",
                ) {
                    if (onSchedule != null) {
                        Button(onClick = onSchedule, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                            Text("К расписанию")
                        }
                    }
                }
            }
        } else {
            item {
                Surface(
                    onClick = { showPicker = true },
                    modifier = Modifier.fillMaxWidth().semantics { onClick(label = "Выбрать упражнение", action = null) },
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                ) {
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(selected.name, style = MaterialTheme.typography.titleMedium)
                            Text(selected.kind.label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.Default.ExpandMore, contentDescription = null)
                    }
                }
            }
            if (metrics.size > 1) {
                item {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.selectableGroup()) {
                        metrics.forEach { available ->
                            FilterChip(
                                selected = available == metric,
                                onClick = { metricName = available.name; focusedDate = null },
                                label = { Text(if (available == Metric.WEIGHT) "Вес" else available.label) },
                            )
                        }
                    }
                }
            }

            if (points.isEmpty()) {
                item {
                    val needsDistance = metric == Metric.DISTANCE || metric == Metric.PACE
                    JournalEmptyState(
                        Icons.AutoMirrored.Filled.ShowChart,
                        if (needsDistance) "Нет записей с дистанцией" else "Пока нет значений",
                        if (needsDistance) "Добавь километры в результат кардио, чтобы здесь появились данные."
                        else "Показатель отобразится после завершённой тренировки с сохранённым результатом.",
                    )
                }
            } else {
                val visiblePoints = points.takeLast(ChartPointCount)
                val point = visiblePoints.firstOrNull { it.date.toString() == focusedDate } ?: visiblePoints.last()
                item {
                    Surface(
                        Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(metric.title(), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${number(point.value)} ${metric.unit}", style = MaterialTheme.typography.headlineLarge)
                            Text(dateLabel(point.date), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            ProgressChart(visiblePoints, metric.unit, point.date) { focusedDate = it.toString() }
                            if (points.size > ChartPointCount) {
                                Text("Последние $ChartPointCount дат", style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                if (metric == Metric.PACE) {
                    item {
                        Text("Темп учитывает только подходы с дистанцией.", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                item {
                    Text("История упражнения", Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
                }
                items(points.asReversed(), key = { it.date.toString() }) { result ->
                    Column {
                        Row(
                            Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}.padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(dateLabel(result.date), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                            Text("${number(result.value)} ${metric.unit}", style = MaterialTheme.typography.labelLarge)
                        }
                        HorizontalDivider()
                    }
                }
            }
        }
    }

    if (showPicker && selected != null) {
        ExercisePicker(keys, selected, onDismiss = { showPicker = false }) {
            selectedName = it.name
            selectedKind = it.kind.name
            focusedDate = null
            showPicker = false
        }
    }
}

private fun Metric.title(): String = when (this) {
    Metric.WEIGHT -> "Максимальный рабочий вес"
    Metric.REPS -> "Повторения за день"
    Metric.VOLUME -> "Объём нагрузки за день"
    Metric.SECONDS, Metric.MINUTES -> "Длительность за день"
    Metric.DISTANCE -> "Дистанция за день"
    Metric.PACE -> "Средний темп"
}

@Composable
private fun ExercisePicker(
    keys: List<ExerciseKey>,
    selected: ExerciseKey,
    onDismiss: () -> Unit,
    onSelect: (ExerciseKey) -> Unit,
) {
    var search by rememberSaveable { mutableStateOf("") }
    val filtered = remember(keys, search) { keys.filter { it.name.contains(search.trim(), ignoreCase = true) } }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Выбрать упражнение") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (keys.size > 6) {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Поиск по названию") },
                        singleLine = true,
                    )
                }
                if (filtered.isEmpty()) {
                    Text("Упражнения с таким названием не найдены.")
                } else {
                    LazyColumn(Modifier.heightIn(max = 280.dp).selectableGroup()) {
                        items(filtered, key = { "${it.kind.name}:${it.name}" }) { exercise ->
                            ListItem(
                                headlineContent = { Text(exercise.name) },
                                supportingContent = { Text(exercise.kind.label) },
                                trailingContent = if (exercise == selected) {
                                    { Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
                                } else null,
                                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                                modifier = Modifier.selectable(exercise == selected, role = Role.RadioButton, onClick = { onSelect(exercise) }),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Закрыть") } },
    )
}
