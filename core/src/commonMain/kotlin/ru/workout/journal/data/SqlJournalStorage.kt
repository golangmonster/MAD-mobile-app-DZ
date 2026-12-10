package ru.workout.journal.data

import app.cash.sqldelight.db.SqlDriver
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import ru.workout.journal.db.JournalDatabase
import ru.workout.journal.domain.*

class SqlJournalStorage(driver: SqlDriver) : JournalStorage {
    private val database = JournalDatabase(driver)
    private val queries = database.journalQueries
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    override fun load(): Journal = database.transactionWithResult {
        Journal(
            workouts = queries.selectWorkouts().executeAsList().map { json.decodeFromString<Workout>(it) },
            series = queries.selectSeries().executeAsList().map { json.decodeFromString<Series>(it) },
            excludedOccurrences = queries.selectExclusions().executeAsList().toSet(),
        )
    }

    override fun save(journal: Journal) {
        // A workout and its nested sets are one aggregate. All affected aggregates commit atomically.
        database.transaction {
            queries.clearWorkouts()
            queries.clearSeries()
            queries.clearExclusions()
            journal.workouts.forEach { queries.insertWorkout(it.id, it.date.toString(), json.encodeToString(it)) }
            journal.series.forEach { queries.insertSeries(it.versionId, json.encodeToString(it)) }
            journal.excludedOccurrences.forEach { queries.insertExclusion(it) }
        }
    }
}
