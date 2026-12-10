package ru.workout.journal

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import ru.workout.journal.data.*
import ru.workout.journal.db.JournalDatabase
import ru.workout.journal.domain.*
import java.nio.file.Files
import kotlin.test.*

class PersistenceTest {
    private fun sample() = Workout(date = LocalDate(2026, 12, 10), title = "Грудь", exercises = listOf(
        Exercise(name = "Жим лёжа", kind = ExerciseKind.STRENGTH, sets = listOf(SetEntry(planned = Measurement(40.0, 10))))
    ))

    @Test fun sqliteRoundTripRetainsActualAndScheduleExceptions() {
        val file = Files.createTempFile("journal", ".db").toFile()
        val driver = JdbcSqliteDriver("jdbc:sqlite:${file.absolutePath}")
        try {
            JournalDatabase.Schema.create(driver)
            val storage = SqlJournalStorage(driver)
            assertEquals(Journal(), storage.load())
            var journal = Journal().savePlan(sample(), weekly = true)
            val workout = journal.workoutsOn(LocalDate(2026, 12, 10)).single()
            journal = journal.saveActual(workout.id, workout.date, workout.exercises.single().id,
                workout.exercises.single().sets.single().id, Measurement(42.5, 8))
            journal = journal.finish(journal.workoutsOn(workout.date).single())
            journal = journal.removeWorkout(journal.workoutsOn(LocalDate(2026, 12, 17)).single())
            storage.save(journal)
            driver.close()
            val reopened = JdbcSqliteDriver("jdbc:sqlite:${file.absolutePath}")
            try { assertEquals(journal, SqlJournalStorage(reopened).load()) } finally { reopened.close() }
        } finally { runCatching { driver.close() }; file.delete() }
    }

    @Test fun failingSaveLeavesStateUnchanged() = runTest {
        val storage = object : JournalStorage {
            override fun load() = Journal()
            override fun save(journal: Journal) { error("disk full") }
        }
        val repository = JournalRepository(storage)
        repository.load()
        assertFailsWith<IllegalStateException> { repository.mutate { it.savePlan(sample()) } }
        assertEquals(Journal(), repository.state.value)
    }

    @Test fun failedLoadCannotBeOverwrittenWithEmptyState() = runTest {
        var saved = false
        val storage = object : JournalStorage {
            override fun load(): Journal = error("corrupt data")
            override fun save(journal: Journal) { saved = true }
        }
        val repository = JournalRepository(storage)
        assertFailsWith<IllegalStateException> { repository.load() }
        assertFailsWith<IllegalStateException> { repository.mutate { it } }
        assertFalse(saved)
    }
}
