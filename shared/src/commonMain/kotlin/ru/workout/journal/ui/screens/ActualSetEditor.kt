package ru.workout.journal.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import ru.workout.journal.domain.ExerciseKind
import ru.workout.journal.domain.Measurement
import ru.workout.journal.domain.SetEntry
import ru.workout.journal.domain.parseDecimal
import ru.workout.journal.domain.validateMeasurement
import ru.workout.journal.ui.components.inputNumber
import ru.workout.journal.ui.components.measurementLabel
import ru.workout.journal.ui.components.number
import kotlin.math.roundToInt

private enum class SetDecision { DISCARD, CLEAR }

@Composable
internal fun ActualSetEditor(
    exerciseName: String,
    kind: ExerciseKind,
    set: SetEntry,
    index: Int,
    busy: Boolean,
    onSave: (Measurement?, (String?) -> Unit) -> Unit,
    onClose: () -> Unit,
) {
    val saved = set.actual
    val savedFirst = saved?.firstField(kind).orEmpty()
    val savedSecond = saved?.secondField(kind).orEmpty()
    var first by rememberSaveable(set.id) { mutableStateOf(savedFirst) }
    var second by rememberSaveable(set.id) { mutableStateOf(savedSecond) }
    var error by rememberSaveable(set.id) { mutableStateOf<String?>(null) }
    var decision by remember { mutableStateOf<SetDecision?>(null) }
    val dirty = first != savedFirst || second != savedSecond

    fun requestClose() {
        if (busy) return
        when {
            decision != null -> decision = null
            dirty -> decision = SetDecision.DISCARD
            else -> onClose()
        }
    }

    fun persist(value: Measurement?) {
        onSave(value) { failure ->
            if (failure == null) onClose()
            else {
                decision = null
                error = failure
            }
        }
    }

    fun save() {
        val secondary = parseDecimal(second)
        val actual = when (kind) {
            ExerciseKind.STRENGTH -> Measurement(weightKg = parseDecimal(first), reps = second.trim().toIntOrNull())
            ExerciseKind.TIMED -> Measurement(seconds = first.trim().toIntOrNull())
            ExerciseKind.CARDIO -> Measurement(
                seconds = parseDecimal(first)?.takeIf { it > 0 && it <= 10_080 }?.let { (it * 60).roundToInt() },
                distanceKm = secondary,
            )
        }
        val invalid = if (kind == ExerciseKind.CARDIO && second.isNotBlank() && secondary == null) {
            "Введи дистанцию числом или оставь поле пустым."
        } else validateMeasurement(kind, actual)
        error = invalid
        if (invalid == null) persist(actual)
    }

    AlertDialog(
        onDismissRequest = ::requestClose,
        title = {
            Text(when (decision) {
                SetDecision.DISCARD -> "Закрыть без сохранения?"
                SetDecision.CLEAR -> "Удалить результат?"
                null -> "Подход $index"
            })
        },
        text = {
            when (decision) {
                SetDecision.DISCARD -> Text("Введённые значения будут потеряны.")
                SetDecision.CLEAR -> Text("После удаления ты сможешь записать результат этого подхода заново.")
                null -> Column(
                    Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(exerciseName, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "План · ${measurementLabel(kind, set.planned)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = first,
                        onValueChange = { first = it; error = null },
                        label = { Text(when (kind) {
                            ExerciseKind.STRENGTH -> "Вес, кг"
                            ExerciseKind.TIMED -> "Длительность, сек"
                            ExerciseKind.CARDIO -> "Длительность, мин"
                        }) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        enabled = !busy,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = if (kind == ExerciseKind.TIMED) KeyboardType.Number else KeyboardType.Decimal,
                            imeAction = if (kind == ExerciseKind.TIMED) ImeAction.Done else ImeAction.Next,
                        ),
                    )
                    if (kind != ExerciseKind.TIMED) {
                        OutlinedTextField(
                            value = second,
                            onValueChange = { second = it; error = null },
                            label = { Text(if (kind == ExerciseKind.STRENGTH) "Повторения" else "Дистанция, км") },
                            supportingText = if (kind == ExerciseKind.CARDIO) {
                                { Text("Необязательно") }
                            } else null,
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            enabled = !busy,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = if (kind == ExerciseKind.STRENGTH) KeyboardType.Number else KeyboardType.Decimal,
                                imeAction = ImeAction.Done,
                            ),
                        )
                    }
                    if (set.planned != saved) {
                        TextButton(
                            enabled = !busy,
                            onClick = {
                                first = set.planned.firstField(kind)
                                second = set.planned.secondField(kind)
                                error = null
                            },
                        ) { Text("Подставить значения из плана") }
                    }
                    if (saved != null) {
                        TextButton(onClick = { decision = SetDecision.CLEAR }, enabled = !busy) {
                            Text("Удалить результат", color = MaterialTheme.colorScheme.error)
                        }
                    }
                    error?.let {
                        Text(
                            it,
                            Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        },
        confirmButton = {
            when (decision) {
                SetDecision.DISCARD -> TextButton(onClick = onClose) { Text("Закрыть без сохранения") }
                SetDecision.CLEAR -> Button(onClick = { persist(null) }, enabled = !busy) { Text("Удалить результат") }
                null -> Button(onClick = ::save, enabled = !busy && dirty) { Text("Сохранить результат") }
            }
        },
        dismissButton = {
            TextButton(onClick = ::requestClose, enabled = !busy) {
                Text(if (decision == SetDecision.DISCARD) "Продолжить ввод" else "Отмена")
            }
        },
    )
}

private fun Measurement.firstField(kind: ExerciseKind): String = when (kind) {
    ExerciseKind.STRENGTH -> weightKg?.let(::inputNumber).orEmpty()
    ExerciseKind.TIMED -> seconds?.toString().orEmpty()
    ExerciseKind.CARDIO -> seconds?.let { number(it / 60.0) }.orEmpty()
}

private fun Measurement.secondField(kind: ExerciseKind): String = when (kind) {
    ExerciseKind.STRENGTH -> reps?.toString().orEmpty()
    ExerciseKind.CARDIO -> distanceKm?.let(::inputNumber).orEmpty()
    ExerciseKind.TIMED -> ""
}
