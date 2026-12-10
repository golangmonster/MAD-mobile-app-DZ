package ru.workout.journal

import androidx.compose.ui.window.ComposeUIViewController
import ru.workout.journal.data.SqlJournalStorage
import ru.workout.journal.data.createDatabaseDriver

fun MainViewController() = ComposeUIViewController {
    App(androidx.compose.runtime.remember { SqlJournalStorage(createDatabaseDriver()) })
}
