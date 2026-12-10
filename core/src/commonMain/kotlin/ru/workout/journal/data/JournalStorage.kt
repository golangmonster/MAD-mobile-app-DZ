package ru.workout.journal.data

import ru.workout.journal.domain.Journal

interface JournalStorage {
    fun load(): Journal
    fun save(journal: Journal)
}
