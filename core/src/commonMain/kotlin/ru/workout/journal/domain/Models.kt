package ru.workout.journal.domain

import kotlinx.datetime.*
import kotlinx.serialization.Serializable
import kotlin.random.Random

fun newId(): String = Random.nextLong().toULong().toString(16) + Random.nextLong().toULong().toString(16)
fun LocalDate.plusDays(days: Int): LocalDate = plus(days, DateTimeUnit.DAY)

@Serializable
enum class ExerciseKind(val label: String) { STRENGTH("Силовое"), TIMED("На время"), CARDIO("Кардио") }

@Serializable
data class Measurement(
    val weightKg: Double? = null,
    val reps: Int? = null,
    val seconds: Int? = null,
    val distanceKm: Double? = null,
)

@Serializable
data class SetEntry(val id: String = newId(), val planned: Measurement, val actual: Measurement? = null)

@Serializable
data class Exercise(
    val id: String = newId(),
    val name: String,
    val kind: ExerciseKind,
    val sets: List<SetEntry>,
)

@Serializable
data class Workout(
    val id: String = newId(),
    val date: LocalDate,
    val title: String,
    val exercises: List<Exercise>,
    val seriesId: String? = null,
    val completed: Boolean = false,
)

@Serializable
data class Series(
    val id: String,
    val versionId: String = newId(),
    val from: LocalDate,
    val untilExclusive: LocalDate? = null,
    val title: String,
    val exercises: List<Exercise>,
)

@Serializable
data class Journal(
    val workouts: List<Workout> = emptyList(),
    val series: List<Series> = emptyList(),
    val excludedOccurrences: Set<String> = emptySet(),
)

data class ExerciseKey(val name: String, val kind: ExerciseKind)

enum class Metric(val label: String, val unit: String) {
    WEIGHT("Макс. вес", "кг"), REPS("Повторения", "повт."), VOLUME("Объём", "кг·повт."),
    SECONDS("Время", "сек"), MINUTES("Время", "мин"), DISTANCE("Дистанция", "км"), PACE("Темп", "мин/км");
}
fun ExerciseKind.metrics(): List<Metric> = when (this) {
    ExerciseKind.STRENGTH -> listOf(Metric.WEIGHT, Metric.REPS, Metric.VOLUME)
    ExerciseKind.TIMED -> listOf(Metric.SECONDS)
    ExerciseKind.CARDIO -> listOf(Metric.MINUTES, Metric.DISTANCE, Metric.PACE)
}
data class ProgressPoint(val date: LocalDate, val value: Double)
