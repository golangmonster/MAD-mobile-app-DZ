package ru.workout.journal.ui.components

import kotlinx.datetime.LocalDate
import ru.workout.journal.domain.ExerciseKind
import ru.workout.journal.domain.Measurement
import kotlin.math.round

fun number(value: Double): String {
    val rounded = round(value * 100) / 100
    return inputNumber(if (rounded == 0.0 && value != 0.0) value else rounded)
}

internal fun inputNumber(value: Double): String = value.toString().removeSuffix(".0").replace('.', ',')

private val fullMonths = listOf(
    "Январь", "Февраль", "Март", "Апрель", "Май", "Июнь",
    "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь",
)
private val months = listOf(
    "января", "февраля", "марта", "апреля", "мая", "июня",
    "июля", "августа", "сентября", "октября", "ноября", "декабря",
)
private val shortMonths = listOf("янв.", "февр.", "мар.", "апр.", "мая", "июня", "июля", "авг.", "сент.", "окт.", "нояб.", "дек.")
private val weekdays = listOf("Понедельник", "Вторник", "Среда", "Четверг", "Пятница", "Суббота", "Воскресенье")
internal val shortWeekdays = listOf("ПН", "ВТ", "СР", "ЧТ", "ПТ", "СБ", "ВС")
private val weekdaysIn = listOf("в понедельник", "во вторник", "в среду", "в четверг", "в пятницу", "в субботу", "в воскресенье")

fun dateLabel(date: LocalDate): String = "${dayMonthLabel(date)} ${date.year}"
internal fun dayMonthLabel(date: LocalDate): String = "${date.dayOfMonth} ${months[date.monthNumber - 1]}"
internal fun shortDateLabel(date: LocalDate): String = "${date.dayOfMonth} ${shortMonths[date.monthNumber - 1]}"
internal fun dayLabel(date: LocalDate): String = weekdays[date.dayOfWeek.ordinal]
internal fun weeklyLabel(date: LocalDate): String = "Каждую неделю ${weekdaysIn[date.dayOfWeek.ordinal]}"
internal fun monthLabel(date: LocalDate): String = "${fullMonths[date.monthNumber - 1]} ${date.year}"

fun measurementLabel(kind: ExerciseKind, value: Measurement): String = when (kind) {
    ExerciseKind.STRENGTH -> "${number(value.weightKg ?: 0.0)} кг × ${value.reps ?: 0}"
    ExerciseKind.TIMED -> "${value.seconds ?: 0} сек"
    ExerciseKind.CARDIO -> "${number((value.seconds ?: 0) / 60.0)} мин" +
        (value.distanceKm?.let { " · ${number(it)} км" } ?: "")
}
