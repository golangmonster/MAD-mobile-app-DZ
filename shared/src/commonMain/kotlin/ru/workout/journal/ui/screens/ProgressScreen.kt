package ru.workout.journal.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.workout.journal.domain.*
import kotlin.math.roundToLong

internal fun progressNumber(value: Double): String {
    val rounded = (value * 100).roundToLong() / 100.0
    return (if (rounded % 1.0 == 0.0) rounded.toLong().toString() else rounded.toString()).replace('.', ',')
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProgressScreen(journal: Journal) {
    val keys = remember(journal) { journal.exerciseKeys() }
    var selectedName by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedKind by rememberSaveable { mutableStateOf<String?>(null) }
    var expanded by remember { mutableStateOf(false) }
    val selected = keys.firstOrNull { it.name == selectedName && it.kind.name == selectedKind } ?: keys.firstOrNull()
    var metricName by rememberSaveable(selected?.name, selected?.kind) { mutableStateOf<String?>(null) }
    val metrics = selected?.kind?.metrics().orEmpty()
    val metric = metrics.firstOrNull { it.name == metricName } ?: metrics.firstOrNull()
    val points = remember(journal, selected, metric) {
        if (selected == null || metric == null) emptyList() else statistics(journal, selected, metric)
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Твои результаты по датам", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Прогресс", style = MaterialTheme.typography.headlineLarge)
            }
        }
        if (selected == null || metric == null) {
            item {
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainer) {
                    Column(Modifier.fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ShowChart, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Здесь появится твой прогресс", style = MaterialTheme.typography.titleLarge)
                        Text("Запиши результаты подходов и заверши тренировку. Тогда можно будет сравнить показатели по датам.", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        } else {
            item {
                Box {
                    OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
                            Text(selected.name, style = MaterialTheme.typography.titleMedium)
                            Text(selected.kind.label, style = MaterialTheme.typography.bodySmall)
                        }
                        Icon(Icons.Default.ExpandMore, contentDescription = "Выбрать упражнение")
                    }
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        keys.forEach { key ->
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(key.name)
                                        Text(key.kind.label, style = MaterialTheme.typography.labelSmall)
                                    }
                                },
                                onClick = { selectedName = key.name; selectedKind = key.kind.name; expanded = false },
                            )
                        }
                    }
                }
            }
            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    metrics.forEach { available ->
                        FilterChip(selected = available == metric, onClick = { metricName = available.name }, label = { Text(available.label) })
                    }
                }
            }
            if (points.isEmpty()) {
                item {
                    Text(
                        if (metric == Metric.DISTANCE || metric == Metric.PACE)
                            "Для этого показателя нужны завершённые подходы с указанной дистанцией."
                        else "Пока нет сохранённых результатов для этого показателя.",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            } else {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Последний результат · ${points.last().date}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${progressNumber(points.last().value)} ${metric.unit}", style = MaterialTheme.typography.headlineLarge)
                    }
                }
                item { ProgressChart(points, metric.unit) }
                item {
                    Text(
                        when (metric) {
                            Metric.WEIGHT -> "Максимальный вес среди выполненных подходов за день."
                            Metric.REPS -> "Сумма повторений во всех выполненных подходах за день."
                            Metric.VOLUME -> "Сумма веса × повторений по выполненным подходам за день."
                            Metric.SECONDS -> "Суммарная длительность выполненных подходов за день."
                            Metric.MINUTES -> "Суммарная длительность кардио за день."
                            Metric.DISTANCE -> "Суммарная указанная дистанция за день."
                            Metric.PACE -> "Время на километр. Считаются только подходы с указанной дистанцией; меньше — быстрее."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                item { Text("История результатов", style = MaterialTheme.typography.titleLarge) }
                items(points.asReversed(), key = { it.date.toString() }) { point ->
                    Column {
                        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(point.date.toString(), style = MaterialTheme.typography.bodyLarge)
                            Text("${progressNumber(point.value)} ${metric.unit}", style = MaterialTheme.typography.bodyLarge)
                        }
                        HorizontalDivider()
                    }
                }
            }
            item {
                Text("Только завершённые тренировки. Результаты объединяются по точному названию и типу упражнения.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
