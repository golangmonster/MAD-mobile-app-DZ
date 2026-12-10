package ru.workout.journal

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import ru.workout.journal.data.JournalRepository
import ru.workout.journal.data.SqlJournalStorage
import ru.workout.journal.db.JournalDatabase
import ru.workout.journal.domain.*
import kotlin.test.*

class StorageEdgeCasesTest {
    private val date = LocalDate(2026, 12, 10)

    private fun workout(id: String = "saved") = Workout(
        id = id, date = date, title = "Сохранённая тренировка",
        exercises = listOf(Exercise(name = "Жим", kind = ExerciseKind.STRENGTH,
            sets = listOf(SetEntry(planned = Measurement(40.0, 10), actual = Measurement(40.0, 8))))),
        completed = true,
    )

    @Test fun failedSqlInsertRollsBackWorkoutsSeriesAndExceptionsTogether() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        try {
            JournalDatabase.Schema.create(driver)
            val storage = SqlJournalStorage(driver)
            val original = Journal(
                workouts = listOf(workout()),
                series = listOf(Series("series", from = date, title = "Еженедельно", exercises = workout().exercises)),
                excludedOccurrences = setOf("series@2026-12-17"),
            )
            storage.save(original)
            val invalid = Journal(workouts = listOf(workout("duplicate"), workout("duplicate")))

            assertFails { storage.save(invalid) }
            assertEquals(original, storage.load())
        } finally {
            driver.close()
        }
    }

    @Test fun serializationFailureDoesNotErasePreviouslySavedJournal() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        try {
            JournalDatabase.Schema.create(driver)
            val storage = SqlJournalStorage(driver)
            val original = Journal(workouts = listOf(workout()))
            storage.save(original)
            val bad = workout("bad").let { w -> w.copy(exercises = w.exercises.map { e ->
                e.copy(sets = e.sets.map { it.copy(actual = Measurement(Double.NaN, 8)) })
            }) }

            assertFails { storage.save(Journal(workouts = listOf(bad))) }
            assertEquals(original, storage.load())
        } finally {
            driver.close()
        }
    }

    @Test fun malformedStoredJsonBlocksEditingWithoutOverwritingStoredData() = runTest {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        try {
            JournalDatabase.Schema.create(driver)
            val queries = JournalDatabase(driver).journalQueries
            queries.insertWorkout("broken", date.toString(), "{not-json}")
            val repository = JournalRepository(SqlJournalStorage(driver))

            assertFails { repository.load() }
            assertFailsWith<IllegalStateException> { repository.mutate { it.savePlan(workout()) } }
            assertEquals(listOf("{not-json}"), queries.selectWorkouts().executeAsList())
        } finally {
            driver.close()
        }
    }
}
