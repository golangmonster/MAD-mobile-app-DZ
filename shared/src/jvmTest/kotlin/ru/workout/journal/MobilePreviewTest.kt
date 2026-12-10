@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.workout.journal

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.test.*
import kotlinx.datetime.LocalDate
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import ru.workout.journal.domain.*
import ru.workout.journal.ui.screens.*
import ru.workout.journal.ui.theme.JournalTheme
import java.io.File
import kotlin.test.Test

/** Render the actual shared composables at phone size for visual inspection, not HTML mockups. */
class MobilePreviewTest {
    private val date = LocalDate(2026, 12, 10)
    private val workout = Workout(id = "preview", date = date, title = "Грудь + кардио", exercises = listOf(
        Exercise("bench", "Жим лёжа", ExerciseKind.STRENGTH, listOf(
            SetEntry("1", Measurement(40.0, 10), Measurement(40.0, 10)),
            SetEntry("2", Measurement(40.0, 10)), SetEntry("3", Measurement(40.0, 10)),
        )),
        Exercise("plank", "Планка", ExerciseKind.TIMED, listOf(SetEntry(planned = Measurement(seconds = 45)))),
        Exercise("run", "Бег", ExerciseKind.CARDIO, listOf(SetEntry(planned = Measurement(seconds = 1200, distanceKm = 3.0)))),
    ))

    @Test fun scheduleWithAllThreeExerciseKinds() = runDesktopComposeUiTest(width = 390, height = 844) {
        setContent {
            JournalTheme(darkTheme = false) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    ScheduleScreen(Journal(workouts = listOf(workout)), date, date, {}, {}, {})
                }
            }
        }
        onNodeWithText("Грудь + кардио").assertExists()
        onNodeWithText("Бег").assertExists()
        onNodeWithText("Хороший старт. Продолжай в своём темпе.").assertExists()
        savePreview("schedule")
    }

    @Test fun actualEntryWithSavedAndPendingSets() = runDesktopComposeUiTest(width = 390, height = 844) {
        setContent {
            JournalTheme(darkTheme = true) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    WorkoutScreen(Journal(workouts = listOf(workout)), workout, false, {}, {}, {}, { _, _, _, _ -> }, {}, {}, {}, {})
                }
            }
        }
        onNodeWithText("Результат · 40 кг × 10").assertExists()
        onAllNodesWithText("Ввести результат").onFirst().assertExists()
        savePreview("workout")
    }

    @Test fun progressWithRealAggregatedHistory() = runDesktopComposeUiTest(width = 390, height = 844) {
        val history = listOf(35.0, 37.5, 40.0).mapIndexed { index, kg ->
            workout.copy(id = "history$index", date = date.plusDays((index - 2) * 7), completed = true,
                exercises = listOf(workout.exercises.first().copy(sets = listOf(SetEntry(planned = Measurement(kg, 10), actual = Measurement(kg, 10))))))
        }
        setContent {
            JournalTheme(darkTheme = false) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    ProgressScreen(Journal(workouts = history), date)
                }
            }
        }
        onAllNodesWithText("40 кг").onFirst().assertExists()
        savePreview("progress")
        onNodeWithContentDescription("26 ноября 2026, 35 кг").performClick().assertIsSelected()
        onAllNodesWithText("35 кг").onFirst().assertExists()
    }
}

private fun ComposeUiTest.savePreview(name: String) {
    val bitmap = onRoot().captureToImage().asSkiaBitmap()
    val image = Image.makeFromBitmap(bitmap)
    try {
        val bytes = image.encodeToData(EncodedImageFormat.PNG)?.bytes ?: error("Cannot encode preview")
        File("build/screenshots").mkdirs()
        File("build/screenshots/$name.png").writeBytes(bytes)
    } finally { image.close() }
}
