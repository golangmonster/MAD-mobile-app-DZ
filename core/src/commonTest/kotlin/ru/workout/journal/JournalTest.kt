package ru.workout.journal

import kotlinx.datetime.LocalDate
import ru.workout.journal.domain.*
import kotlin.test.*

class JournalTest {
    private val date = LocalDate(2026, 12, 10)
    private fun exercise(name: String = "Жим лёжа", kind: ExerciseKind = ExerciseKind.STRENGTH) =
        Exercise("e", name, kind, listOf(SetEntry("s", Measurement(weightKg = 40.0, reps = 10))))
    private fun plan() = Workout("w", date, "Грудь", listOf(exercise()))

    @Test fun weeklyPlansCrossYearWithoutAppearingBeforeStart() {
        val journal = Journal().savePlan(plan(), weekly = true)
        assertTrue(journal.workoutsOn(LocalDate(2026, 12, 3)).isEmpty())
        assertEquals("Грудь", journal.workoutsOn(LocalDate(2027, 1, 7)).single().title)
        assertTrue(journal.workoutsOn(LocalDate(2027, 1, 8)).isEmpty())
    }

    @Test fun scheduleEditPreservesPastAndStartedFutureResults() {
        var journal = Journal().savePlan(plan(), weekly = true)
        val original = journal.workoutsOn(date).single()
        journal = journal.saveActual(original.id, date, "e", "s", Measurement(40.0, 8))
        val later = LocalDate(2026, 12, 24)
        val future = journal.workoutsOn(later).single()
        journal = journal.saveActual(future.id, later, "e", "s", Measurement(45.0, 7))
        val split = journal.workoutsOn(LocalDate(2026, 12, 17)).single()
        journal = journal.savePlan(split.copy(title = "Новый план"), editSchedule = true)
        assertEquals("Грудь", journal.workoutsOn(date).single().title)
        assertEquals(8, journal.workoutsOn(date).single().exercises.single().sets.single().actual?.reps)
        assertEquals("Новый план", journal.workoutsOn(LocalDate(2026, 12, 31)).single().title)
        assertEquals("Грудь", journal.workoutsOn(later).single().title)
        assertEquals(7, journal.workoutsOn(later).single().exercises.single().sets.single().actual?.reps)
    }

    @Test fun removedOccurrenceStaysRemovedAfterScheduleChange() {
        var journal = Journal().savePlan(plan(), weekly = true)
        val removedDate = LocalDate(2026, 12, 31)
        journal = journal.removeWorkout(journal.workoutsOn(removedDate).single())
        val changed = journal.workoutsOn(LocalDate(2026, 12, 17)).single().copy(title = "Обновлено")
        journal = journal.savePlan(changed, editSchedule = true)
        assertTrue(journal.workoutsOn(removedDate).isEmpty())
    }

    @Test fun stoppingSeriesKeepsEarlierAndSavedHistory() {
        var journal = Journal().savePlan(plan(), weekly = true)
        val workout = journal.workoutsOn(date).single()
        journal = journal.finish(workout)
        val stop = journal.workoutsOn(LocalDate(2026, 12, 17)).single()
        journal = journal.stopSeries(stop)
        assertEquals(true, journal.workoutsOn(date).single().completed)
        assertTrue(journal.workoutsOn(LocalDate(2026, 12, 24)).isEmpty())
    }

    @Test fun copyingPlanDropsActualAndRecurrence() {
        var journal = Journal().savePlan(plan(), weekly = true)
        val workout = journal.workoutsOn(date).single()
        journal = journal.saveActual(workout.id, date, "e", "s", Measurement(40.0, 8))
        journal = journal.copyWorkout(journal.workoutsOn(date).single(), date.plusDays(1))
        val copy = journal.workoutsOn(date.plusDays(1)).single()
        assertNull(copy.seriesId)
        assertNull(copy.exercises.single().sets.single().actual)
        assertFalse(copy.completed)
    }

    @Test fun exactNamesAndKindsRemainSeparateAndOnlyCompletedResultsCount() {
        val done = plan().copy(completed = true, exercises = listOf(
            exercise().copy(sets = listOf(SetEntry("s", Measurement(40.0, 10), Measurement(40.0, 8)))),
            exercise("Жим Лежа").copy(id = "other", sets = listOf(SetEntry("x", Measurement(80.0, 5), Measurement(80.0, 5))))
        ))
        val pending = done.copy(id = "pending", date = date.plusDays(1), completed = false)
        val journal = Journal(workouts = listOf(done, pending))
        val key = ExerciseKey("Жим лёжа", ExerciseKind.STRENGTH)
        assertEquals(listOf(320.0), statistics(journal, key, Metric.VOLUME).map { it.value })
        assertEquals(listOf(40.0), statistics(journal, key, Metric.WEIGHT).map { it.value })
        assertEquals(2, journal.exerciseKeys().size)
        assertTrue(statistics(journal, ExerciseKey("жим лёжа", ExerciseKind.STRENGTH), Metric.WEIGHT).isEmpty())
    }

    @Test fun cardioPaceUsesOnlySetsWithDistance() {
        val cardio = Exercise("run", "Бег", ExerciseKind.CARDIO, listOf(
            SetEntry("1", Measurement(seconds = 1200), Measurement(seconds = 1200, distanceKm = 4.0)),
            SetEntry("2", Measurement(seconds = 600), Measurement(seconds = 600))
        ))
        val journal = Journal(workouts = listOf(plan().copy(completed = true, exercises = listOf(cardio))))
        assertEquals(5.0, statistics(journal, ExerciseKey("Бег", ExerciseKind.CARDIO), Metric.PACE).single().value)
        assertEquals(30.0, statistics(journal, ExerciseKey("Бег", ExerciseKind.CARDIO), Metric.MINUTES).single().value)
    }

    @Test fun validatesFinitePositiveValuesAndAllowsBodyWeight() {
        assertNull(validateMeasurement(ExerciseKind.STRENGTH, Measurement(0.0, 10)))
        assertNotNull(validateMeasurement(ExerciseKind.STRENGTH, Measurement(Double.NaN, 10)))
        assertNotNull(validateMeasurement(ExerciseKind.STRENGTH, Measurement(40.0, 0)))
        assertNotNull(validateMeasurement(ExerciseKind.CARDIO, Measurement(seconds = 60, distanceKm = -1.0)))
        assertNull(validateMeasurement(ExerciseKind.CARDIO, Measurement(seconds = 60)))
        assertNotNull(validateMeasurement(ExerciseKind.TIMED, Measurement(seconds = 0)))
        assertEquals(42.5, parseDecimal("42,5"))
        assertNull(parseDecimal("Infinity"))
    }

    @Test fun planEditCannotSilentlyRemoveActualResultsOrChangeTheirType() {
        val done = plan().copy(exercises = listOf(exercise().copy(sets = listOf(SetEntry("s", Measurement(40.0, 10), Measurement(40.0, 8))))))
        val journal = Journal(workouts = listOf(done))
        assertFailsWith<IllegalArgumentException> { journal.savePlan(done.copy(exercises = emptyList())) }
        assertFailsWith<IllegalArgumentException> { journal.savePlan(done.copy(exercises = listOf(done.exercises.single().copy(kind = ExerciseKind.CARDIO)))) }
    }
}
