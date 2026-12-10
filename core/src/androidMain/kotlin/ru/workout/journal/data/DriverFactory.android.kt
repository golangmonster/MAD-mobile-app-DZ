package ru.workout.journal.data

import android.content.Context
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import ru.workout.journal.db.JournalDatabase

fun createDatabaseDriver(context: Context): SqlDriver = AndroidSqliteDriver(JournalDatabase.Schema, context.applicationContext, "workout-journal.db")
