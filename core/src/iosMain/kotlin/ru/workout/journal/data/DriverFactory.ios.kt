@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package ru.workout.journal.data

import app.cash.sqldelight.driver.native.NativeSqliteDriver
import app.cash.sqldelight.db.SqlDriver
import platform.Foundation.*
import ru.workout.journal.db.JournalDatabase

fun createDatabaseDriver(): SqlDriver {
    val support = NSFileManager.defaultManager.URLForDirectory(
        NSApplicationSupportDirectory, NSUserDomainMask, null, true, null,
    ) ?: error("Не удалось открыть папку данных приложения.")
    val directory = support.URLByAppendingPathComponent("WorkoutJournal", isDirectory = true)
        ?: error("Не удалось создать путь базы данных.")
    check(NSFileManager.defaultManager.createDirectoryAtURL(directory, true, null, null)) {
        "Не удалось создать папку базы данных."
    }
    // Exclude the containing directory so SQLite WAL/SHM files are also excluded.
    check(directory.setResourceValue(true, forKey = NSURLIsExcludedFromBackupKey, error = null)) {
        "Не удалось отключить резервное копирование базы."
    }
    return NativeSqliteDriver(JournalDatabase.Schema, "workout-journal.db", onConfiguration = { config ->
        config.copy(extendedConfig = config.extendedConfig.copy(basePath = directory.path!!))
    })
}
