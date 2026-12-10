package ru.workout.journal.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import ru.workout.journal.domain.Journal

class JournalRepository(private val storage: JournalStorage) {
    private val mutableState = MutableStateFlow(Journal())
    val state = mutableState.asStateFlow()
    private val mutex = Mutex()
    private var loaded = false

    suspend fun load() = withContext(Dispatchers.IO) {
        mutex.withLock {
            val journal = storage.load()
            mutableState.value = journal
            loaded = true
        }
    }

    suspend fun mutate(transform: (Journal) -> Journal) = withContext(Dispatchers.IO) {
        mutex.withLock {
            check(loaded) { "Данные ещё не загружены." }
            val updated = transform(mutableState.value)
            storage.save(updated)
            mutableState.value = updated
        }
    }
}
