package ru.workout.journal

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import ru.workout.journal.data.SqlJournalStorage
import ru.workout.journal.data.createDatabaseDriver

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val storage = SqlJournalStorage(createDatabaseDriver(applicationContext))
        setContent { App(storage) }
    }
}
