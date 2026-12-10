package ru.workout.journal.ui.components

import kotlinx.datetime.LocalDate
import ru.workout.journal.domain.*
import kotlin.math.round

fun number(value: Double): String {
    val rounded = round(value * 100) / 100
    return if (rounded == rounded.toLong().toDouble()) rounded.toLong().toString()
    else rounded.toString().replace('.', ',')
}

private val months = listOf("января", "февраля", "марта", "апреля", "мая", "июня", "июля", "августа", "сентября", "октября", "ноября", "декабря")
fun dateLabel(date: LocalDate): String = "${date.dayOfMonth} ${months[date.monthNumber - 1]} ${date.year}"
fun dayLabel(date: LocalDate): String = listOf("Понедельник", "Вторник", "Среда", "Четверг", "Пятница", "Суббота", "Воскресенье")[date.dayOfWeek.ordinal]
fun measurementLabel(kind: ExerciseKind, value: Measurement): String = when (kind) {
    ExerciseKind.STRENGTH -> "${number(value.weightKg ?: 0.0)} кг × ${value.reps ?: 0}"
    ExerciseKind.TIMED -> "${value.seconds ?: 0} сек"
    ExerciseKind.CARDIO -> "${number((value.seconds ?: 0) / 60.0)} мин" + (value.distanceKm?.let { " · ${number(it)} км" } ?: "")
}
