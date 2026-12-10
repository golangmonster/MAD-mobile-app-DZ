package ru.workout.journal

import kotlinx.datetime.LocalDate
import ru.workout.journal.domain.*
import kotlin.test.*

class EdgeCasesTest {
    private val start = LocalDate(2026, 12, 24)

    private fun exercise(
        name: String = "Жим",
        kind: ExerciseKind = ExerciseKind.STRENGTH,
        planned: Measurement = Measurement(weightKg = 40.0, reps = 10),
        actual: Measurement? = null,
    ) = Exercise("exercise", name, kind, listOf(SetEntry("set", planned, actual)))

    private fun workout(id: String = "workout", date: LocalDate = start, title: String = "План") =
        Workout(id, date, title, listOf(exercise()))

    @Test fun scheduleSplitChangesBoundaryDayWithoutDuplicatingWeeklyOccurrences() {
        var journal = Journal().savePlan(workout(), weekly = true)
        val boundary = LocalDate(2027, 1, 7)
        val changed = journal.workoutsOn(boundary).single().copy(title = "Новый план")
        journal = journal.savePlan(changed, editSchedule = true)

        assertEquals("План", journal.workoutsOn(LocalDate(2026, 12, 31)).single().title)
        assertEquals("Новый план", journal.workoutsOn(boundary).single().title)
        assertEquals("Новый план", journal.workoutsOn(LocalDate(2027, 1, 14)).single().title)
        assertTrue(journal.workoutsOn(LocalDate(2027, 1, 8)).isEmpty())
    }

    @Test fun changingScheduleFromItsFirstDayReplacesRatherThanDuplicatesSeries() {
        var journal = Journal().savePlan(workout(), weekly = true)
        val first = journal.workoutsOn(start).single()
        journal = journal.savePlan(first.copy(title = "С первого дня"), editSchedule = true)

        assertEquals("С первого дня", journal.workoutsOn(start).single().title)
        assertEquals("С первого дня", journal.workoutsOn(start.plusDays(7)).single().title)
        assertTrue(journal.workoutsOn(start.plusDays(-7)).isEmpty())
    }

    @Test fun stoppingSeriesAtItsFirstDayLeavesNoGeneratedWorkouts() {
        var journal = Journal().savePlan(workout(), weekly = true)
        journal = journal.stopSeries(journal.workoutsOn(start).single())

        assertTrue(journal.workoutsOn(start).isEmpty())
        assertTrue(journal.workoutsOn(start.plusDays(7)).isEmpty())
    }

    @Test fun editingActualKeepsCompletedWorkoutInStatistics() {
        var journal = Journal().savePlan(workout())
        journal = journal.saveActual("workout", start, "exercise", "set", Measurement(40.0, 10))
        journal = journal.finish(journal.workoutsOn(start).single())
        journal = journal.saveActual("workout", start, "exercise", "set", Measurement(45.0, 8))

        assertTrue(journal.workoutsOn(start).single().completed)
        assertEquals(360.0, statistics(journal, ExerciseKey("Жим", ExerciseKind.STRENGTH), Metric.VOLUME).single().value)
    }

    @Test fun clearingLastActualKeepsCompletionButRemovesPointAndExerciseKey() {
        var journal = Journal().savePlan(workout())
        journal = journal.saveActual("workout", start, "exercise", "set", Measurement(40.0, 10))
        journal = journal.finish(journal.workoutsOn(start).single())
        journal = journal.saveActual("workout", start, "exercise", "set", null)

        val saved = journal.workoutsOn(start).single()
        assertTrue(saved.completed)
        assertEquals(Measurement(40.0, 10), saved.exercises.single().sets.single().planned)
        assertTrue(statistics(journal, ExerciseKey("Жим", ExerciseKind.STRENGTH), Metric.WEIGHT).isEmpty())
        assertTrue(journal.exerciseKeys().isEmpty())
    }

    @Test fun sameNameAcrossTypesNeverMixesMeasurements() {
        val strength = exercise("Тест", actual = Measurement(40.0, 8))
        val timed = exercise("Тест", ExerciseKind.TIMED, Measurement(seconds = 45), Measurement(seconds = 50)).copy(id = "timed")
        val cardio = exercise("Тест", ExerciseKind.CARDIO, Measurement(seconds = 600), Measurement(seconds = 600, distanceKm = 2.0)).copy(id = "cardio")
        val journal = Journal(workouts = listOf(workout().copy(completed = true, exercises = listOf(strength, timed, cardio))))

        assertEquals(3, journal.exerciseKeys().size)
        assertEquals(320.0, statistics(journal, ExerciseKey("Тест", ExerciseKind.STRENGTH), Metric.VOLUME).single().value)
        assertEquals(50.0, statistics(journal, ExerciseKey("Тест", ExerciseKind.TIMED), Metric.SECONDS).single().value)
        assertEquals(5.0, statistics(journal, ExerciseKey("Тест", ExerciseKind.CARDIO), Metric.PACE).single().value)
        assertTrue(statistics(journal, ExerciseKey("Тест", ExerciseKind.TIMED), Metric.WEIGHT).isEmpty())
    }

    @Test fun spacesAndCaseRemainPartOfTheExactExerciseName() {
        val names = listOf("Жим", "жим", " Жим ")
        val journal = names.foldIndexed(Journal()) { index, state, name ->
            state.savePlan(workout(id = "w$index").copy(
                completed = true,
                exercises = listOf(exercise(name, actual = Measurement(10.0 * (index + 1), 5))),
            ))
        }

        assertEquals(names.toSet(), journal.exerciseKeys().map { it.name }.toSet())
        assertEquals(10.0, statistics(journal, ExerciseKey("Жим", ExerciseKind.STRENGTH), Metric.WEIGHT).single().value)
        assertEquals(20.0, statistics(journal, ExerciseKey("жим", ExerciseKind.STRENGTH), Metric.WEIGHT).single().value)
        assertEquals(30.0, statistics(journal, ExerciseKey(" Жим ", ExerciseKind.STRENGTH), Metric.WEIGHT).single().value)
    }

    @Test fun multipleWorkoutsOnOneDayAggregateIntoOnePointAndPreviousResult() {
        val morning = workout("morning").copy(completed = true, exercises = listOf(exercise(actual = Measurement(40.0, 10))))
        val evening = workout("evening").copy(completed = true, exercises = listOf(exercise(actual = Measurement(45.0, 8))))
        val journal = Journal().savePlan(morning).savePlan(evening)
        val key = ExerciseKey("Жим", ExerciseKind.STRENGTH)

        assertEquals(2, journal.workoutsOn(start).size)
        assertEquals(listOf(760.0), statistics(journal, key, Metric.VOLUME).map { it.value })
        assertEquals(listOf(18.0), statistics(journal, key, Metric.REPS).map { it.value })
        assertEquals(listOf(45.0), statistics(journal, key, Metric.WEIGHT).map { it.value })
        assertEquals(2, journal.previousResult(key, start.plusDays(1))?.second?.size)
        assertNull(journal.previousResult(key, start))
    }

    @Test fun missingCardioDistanceProducesNoDistanceOrPacePoint() {
        val cardio = exercise("Бег", ExerciseKind.CARDIO, Measurement(seconds = 600), Measurement(seconds = 600))
        val journal = Journal(workouts = listOf(workout().copy(completed = true, exercises = listOf(cardio))))
        val key = ExerciseKey("Бег", ExerciseKind.CARDIO)

        assertEquals(10.0, statistics(journal, key, Metric.MINUTES).single().value)
        assertTrue(statistics(journal, key, Metric.DISTANCE).isEmpty())
        assertTrue(statistics(journal, key, Metric.PACE).isEmpty())
    }
}
