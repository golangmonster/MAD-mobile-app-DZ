package ru.workout.journal.domain

import kotlinx.datetime.LocalDate

/** Stored occurrences override a series template. Exceptions belong to the logical series, not its version. */
fun Journal.workoutsOn(date: LocalDate): List<Workout> {
    val saved = workouts.filter { it.date == date }
    val savedIds = saved.map { it.id }.toSet()
    val generated = series.filter {
        date >= it.from && (it.untilExclusive == null || date < it.untilExclusive) && date.dayOfWeek == it.from.dayOfWeek
    }.map { Workout("${it.id}@$date", date, it.title, it.exercises, it.id) }
        .filter { it.id !in excludedOccurrences && it.id !in savedIds }
    return (saved + generated).sortedWith(compareBy<Workout> { it.title }.thenBy { it.id })
}

private fun Journal.put(workout: Workout): Journal = copy(workouts = workouts.filterNot { it.id == workout.id } + workout)
private fun List<Exercise>.withoutActual(): List<Exercise> = map { e -> e.copy(sets = e.sets.map { it.copy(actual = null) }) }
private fun Workout.hasResults(): Boolean = completed || exercises.any { e -> e.sets.any { it.actual != null } }

fun Journal.savePlan(workout: Workout, weekly: Boolean = false, editSchedule: Boolean = false): Journal {
    validateWorkout(workout)?.let { throw IllegalArgumentException(it) }
    val previous = workoutsOn(workout.date).find { it.id == workout.id }
    previous?.exercises?.forEach { old ->
        old.sets.filter { it.actual != null }.forEach { set ->
            val edited = workout.exercises.find { it.id == old.id }
            require(edited?.kind == old.kind && edited.sets.any { it.id == set.id && it.actual == set.actual }) {
                "Сначала очисти фактические результаты удаляемого подхода или упражнения."
            }
        }
    }
    val preserved = workout.copy(completed = previous?.completed ?: workout.completed)
    if (editSchedule && workout.seriesId != null) {
        val logicalId = workout.seriesId
        require(series.any { it.id == logicalId }) { "Повторяющийся план не найден." }
        val versions = series.mapNotNull {
            when {
                it.id != logicalId -> it
                it.from >= workout.date -> null
                it.untilExclusive == null || it.untilExclusive > workout.date -> it.copy(untilExclusive = workout.date)
                else -> it
            }
        } + Series(logicalId, from = workout.date, title = workout.title, exercises = workout.exercises.withoutActual())
        val kept = workouts.filterNot {
            it.seriesId == logicalId && it.date >= workout.date && !it.hasResults()
        }
        return copy(series = versions, workouts = kept).put(preserved)
    }
    if (weekly && workout.seriesId == null) {
        val logicalId = newId()
        val series = Series(logicalId, from = workout.date, title = workout.title, exercises = workout.exercises.withoutActual())
        val occurrence = preserved.copy(id = "$logicalId@${workout.date}", seriesId = logicalId)
        return copy(workouts = workouts.filterNot { it.id == workout.id }, series = this.series + series).put(occurrence)
    }
    return put(preserved)
}

fun Journal.saveActual(id: String, date: LocalDate, exerciseId: String, setId: String, actual: Measurement?): Journal {
    val workout = workoutsOn(date).find { it.id == id } ?: throw IllegalArgumentException("Тренировка не найдена.")
    val exercise = workout.exercises.find { it.id == exerciseId } ?: throw IllegalArgumentException("Упражнение не найдено.")
    require(exercise.sets.any { it.id == setId }) { "Подход не найден." }
    if (actual != null) validateMeasurement(exercise.kind, actual)?.let { throw IllegalArgumentException(it) }
    return put(workout.copy(exercises = workout.exercises.map { e ->
        if (e.id != exerciseId) e else e.copy(sets = e.sets.map { if (it.id == setId) it.copy(actual = actual) else it })
    }))
}

fun Journal.finish(workout: Workout): Journal {
    val current = workoutsOn(workout.date).find { it.id == workout.id } ?: throw IllegalArgumentException("Тренировка не найдена.")
    return put(current.copy(completed = true))
}

fun Journal.removeWorkout(workout: Workout): Journal = copy(
    workouts = workouts.filterNot { it.id == workout.id },
    excludedOccurrences = if (workout.seriesId == null) excludedOccurrences else excludedOccurrences + workout.id,
)

fun Journal.stopSeries(workout: Workout): Journal {
    val id = workout.seriesId ?: return this
    return copy(series = series.mapNotNull {
        when {
            it.id != id -> it
            it.from >= workout.date -> null
            it.untilExclusive == null || it.untilExclusive > workout.date -> it.copy(untilExclusive = workout.date)
            else -> it
        }
    }, workouts = workouts.filterNot { it.seriesId == id && it.date >= workout.date && !it.hasResults() })
}

fun Journal.copyWorkout(workout: Workout, date: LocalDate): Journal = put(workout.copy(
    id = newId(), date = date, seriesId = null, completed = false,
    exercises = workout.exercises.withoutActual().map { e -> e.copy(id = newId(), sets = e.sets.map { it.copy(id = newId()) }) },
))

fun validateMeasurement(kind: ExerciseKind, value: Measurement): String? = when (kind) {
    ExerciseKind.STRENGTH -> when {
        value.weightKg == null || !value.weightKg.isFinite() || value.weightKg !in 0.0..10_000.0 -> "Вес: от 0 до 10 000 кг."
        value.reps == null || value.reps !in 1..10_000 -> "Повторения: от 1 до 10 000."
        value.seconds != null || value.distanceKm != null -> "Для силового упражнения нужны вес и повторения."
        else -> null
    }
    ExerciseKind.TIMED, ExerciseKind.CARDIO -> when {
        value.seconds == null || value.seconds !in 1..604_800 -> "Длительность: от 1 секунды до 7 дней."
        value.weightKg != null || value.reps != null -> "Для этого типа упражнения вес и повторения не используются."
        kind == ExerciseKind.TIMED && value.distanceKm != null -> "Для упражнения на время дистанция не используется."
        value.distanceKm != null && (!value.distanceKm.isFinite() || value.distanceKm <= 0 || value.distanceKm > 10_000) -> "Дистанция: больше 0 и не более 10 000 км, либо оставь поле пустым."
        else -> null
    }
}

fun validateWorkout(workout: Workout): String? {
    if (workout.title.isBlank() || workout.title.length > 100) return "Название тренировки: от 1 до 100 символов."
    if (workout.exercises.isEmpty()) return "Добавь хотя бы одно упражнение."
    if (workout.exercises.map { it.id }.distinct().size != workout.exercises.size) return "Повторяющиеся идентификаторы упражнений."
    workout.exercises.forEach { exercise ->
        if (exercise.name.isBlank() || exercise.name.length > 100) return "Название упражнения: от 1 до 100 символов."
        if (exercise.sets.isEmpty()) return "Добавь хотя бы один подход в каждое упражнение."
        if (exercise.sets.map { it.id }.distinct().size != exercise.sets.size) return "Повторяющиеся идентификаторы подходов."
        exercise.sets.forEach { set ->
            validateMeasurement(exercise.kind, set.planned)?.let { return it }
            set.actual?.let { actual -> validateMeasurement(exercise.kind, actual)?.let { return it } }
        }
    }
    return null
}

fun parseDecimal(value: String): Double? = value.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }

fun Journal.exerciseKeys(): List<ExerciseKey> = workouts.filter { it.completed }
    .flatMap { it.exercises }.filter { e -> e.sets.any { it.actual != null } }
    .map { ExerciseKey(it.name, it.kind) }.distinct().sortedWith(compareBy<ExerciseKey> { it.name }.thenBy { it.kind.ordinal })

fun statistics(journal: Journal, key: ExerciseKey, metric: Metric): List<ProgressPoint> {
    if (metric !in key.kind.metrics()) return emptyList()
    return journal.workouts.filter { it.completed }.groupBy { it.date }.toSortedMapCompat().mapNotNull { (date, workouts) ->
        val actual = workouts.flatMap { it.exercises }.filter { it.name == key.name && it.kind == key.kind }
            .flatMap { it.sets }.mapNotNull { it.actual }
        if (actual.isEmpty()) return@mapNotNull null
        val value = when (metric) {
            Metric.WEIGHT -> actual.mapNotNull { it.weightKg }.maxOrNull()
            Metric.REPS -> actual.mapNotNull { it.reps }.takeIf { it.isNotEmpty() }?.sum()?.toDouble()
            Metric.VOLUME -> actual.sumOf { (it.weightKg ?: 0.0) * (it.reps ?: 0) }
            Metric.SECONDS -> actual.sumOf { (it.seconds ?: 0).toDouble() }
            Metric.MINUTES -> actual.sumOf { (it.seconds ?: 0).toDouble() } / 60
            Metric.DISTANCE -> actual.mapNotNull { it.distanceKm }.takeIf { it.isNotEmpty() }?.sum()
            Metric.PACE -> actual.filter { it.distanceKm != null && it.distanceKm > 0 }.takeIf { it.isNotEmpty() }?.let { paired ->
                paired.sumOf { (it.seconds ?: 0).toDouble() } / 60 / paired.sumOf { it.distanceKm!! }
            }
        }
        value?.let { ProgressPoint(date, it) }
    }
}

private fun <V> Map<LocalDate, V>.toSortedMapCompat(): List<Pair<LocalDate, V>> = entries.sortedBy { it.key }.map { it.key to it.value }

fun Journal.previousResult(key: ExerciseKey, before: LocalDate): Pair<LocalDate, List<Measurement>>? {
    val date = workouts.filter { it.completed && it.date < before }.filter { w ->
        w.exercises.any { e -> e.name == key.name && e.kind == key.kind && e.sets.any { it.actual != null } }
    }.maxOfOrNull { it.date } ?: return null
    val values = workouts.filter { it.completed && it.date == date }.flatMap { it.exercises }
        .filter { it.name == key.name && it.kind == key.kind }.flatMap { it.sets }.mapNotNull { it.actual }
    return date to values
}
