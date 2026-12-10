@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.workout.journal

import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.*
import kotlinx.datetime.LocalDate
import ru.workout.journal.domain.*
import ru.workout.journal.ui.screens.*
import ru.workout.journal.ui.theme.JournalTheme
import kotlin.test.*

class ScreenTest {
    private val date = LocalDate(2026, 12, 10)
    private fun workout() = Workout(id = "w", date = date, title = "Грудь", exercises = listOf(
        Exercise("e", "Жим лёжа", ExerciseKind.STRENGTH, listOf(SetEntry("s", Measurement(40.0, 10)))),
    ))

    @Test fun editorRejectsEmptyPlanWithoutCallingSave() = runDesktopComposeUiTest(width = 390, height = 844) {
        var saved = false
        setContent { JournalTheme { EditorScreen(Workout(date = date, title = "", exercises = emptyList()), false, false, false, { _, _ -> saved = true }, {}) } }
        onNodeWithText("Сохранить план").performClick()
        onNodeWithText("Укажи название тренировки.").assertExists()
        runOnIdle { assertFalse(saved) }
    }

    @Test fun editorSavesExactExerciseNameAndPlanValues() = runDesktopComposeUiTest(width = 390, height = 844) {
        var saved: Workout? = null
        val initial = Workout(date = date, title = "", exercises = emptyList())
        setContent { JournalTheme { EditorScreen(initial, false, false, false, { w, _ -> saved = w }, {}) } }
        onNodeWithText("Название тренировки").performTextInput("День груди")
        onNodeWithText("Добавить упражнение").performScrollTo().performClick()
        onNodeWithText("Название упражнения").performScrollTo().performTextInput(" Жим Лежа ")
        onNodeWithText("Вес, кг").performScrollTo().performTextReplacement("42,5")
        onNodeWithText("Повт.").performScrollTo().performTextReplacement("8")
        onNodeWithText("Сохранить план").performClick()
        runOnIdle {
            assertEquals("День груди", saved?.title)
            assertEquals(" Жим Лежа ", saved?.exercises?.single()?.name)
            assertEquals(Measurement(42.5, 8), saved?.exercises?.single()?.sets?.single()?.planned)
        }
    }

    @Test fun weekControlsKeepTheSelectedDayAndReturnToToday() = runDesktopComposeUiTest(width = 360, height = 780) {
        setContent {
            var selected by remember { mutableStateOf(date) }
            JournalTheme { Surface { ScheduleScreen(Journal(), selected, date, { selected = it }, {}, {}) } }
        }
        onNodeWithContentDescription("Следующая неделя").performClick()
        onNodeWithContentDescription("Четверг, 17 декабря 2026").assertIsSelected()
        onNodeWithText("Сегодня").performClick()
        onNodeWithContentDescription("Четверг, 10 декабря 2026").assertIsSelected()
    }

    @Test fun actualInputAcceptsDecimalCommaAndSavesCorrectSet() = runDesktopComposeUiTest(width = 390, height = 844) {
        var result: Triple<String, String, Measurement?>? = null
        showWorkout(workout(), onActual = { e, s, actual, complete ->
            result = Triple(e, s, actual)
            complete?.invoke(null)
        })
        onNodeWithText("Ввести факт").performClick()
        onNodeWithText("Вес, кг").performTextInput("42,5")
        onNodeWithText("Повторения").performTextInput("8")
        onNodeWithText("Сохранить").performClick()
        runOnIdle { assertEquals(Triple("e", "s", Measurement(42.5, 8)), result) }
        onNodeWithText("Сохранить").assertDoesNotExist()
    }

    @Test fun quickActionUsesTheFullPlannedMeasurement() = runDesktopComposeUiTest(width = 390, height = 844) {
        var recorded: Measurement? = null
        showWorkout(workout(), onActual = { _, _, actual, _ -> recorded = actual })
        onNodeWithContentDescription("По плану · Жим лёжа, подход 1").performClick()
        runOnIdle { assertEquals(Measurement(40.0, 10), recorded) }
    }

    @Test fun actualDraftStaysInTheDialogWhenSaveFails() = runDesktopComposeUiTest(width = 390, height = 844) {
        var attempts = 0
        var recorded: Measurement? = null
        showWorkout(workout(), onActual = { _, _, actual, complete ->
            attempts++
            if (attempts == 1) complete?.invoke("Не удалось сохранить данные.")
            else {
                recorded = actual
                complete?.invoke(null)
            }
        })
        onNodeWithText("Ввести факт").performClick()
        onNodeWithText("Вес, кг").performTextInput("41,5")
        onNodeWithText("Повторения").performTextInput("9")
        onNodeWithText("Сохранить").performClick()
        onNodeWithText("Не удалось сохранить данные.").assertExists()
        onNodeWithText("Сохранить").performClick()
        runOnIdle { assertEquals(Measurement(41.5, 9), recorded) }
    }

    @Test fun dismissingAChangedSetRequiresConfirmation() = runDesktopComposeUiTest(width = 390, height = 844) {
        var saved = false
        showWorkout(workout(), onActual = { _, _, _, _ -> saved = true })
        onNodeWithText("Ввести факт").performClick()
        onNodeWithText("Вес, кг").performTextInput("40")
        onNodeWithText("Отмена").performClick()
        onNodeWithText("Закрыть без сохранения?").assertExists()
        onNodeWithText("Продолжить ввод").performClick()
        onNodeWithText("40").assertExists()
        runOnIdle { assertFalse(saved) }
    }

    @Test fun finishingWithoutActualRequiresConfirmation() = runDesktopComposeUiTest(width = 390, height = 844) {
        var finished = false
        showWorkout(workout(), onFinish = { finished = true })
        onNodeWithText("Завершить тренировку").performClick()
        onNodeWithText("Завершить без результатов?").assertExists()
        runOnIdle { assertFalse(finished) }
        onNodeWithText("Завершить").performClick()
        runOnIdle { assertTrue(finished) }
    }

    @Test fun progressStartsEmptyInsteadOfShowingFakeResults() = runDesktopComposeUiTest(width = 390, height = 844) {
        setContent { JournalTheme { Surface { ProgressScreen(Journal()) } } }
        onNodeWithText("Здесь появится твой прогресс").assertExists()
    }

    private fun ComposeUiTest.showWorkout(
        workout: Workout,
        onActual: (String, String, Measurement?, ((String?) -> Unit)?) -> Unit = { _, _, _, _ -> },
        onFinish: () -> Unit = {},
    ) {
        setContent {
            JournalTheme {
                Surface {
                    WorkoutScreen(
                        Journal(workouts = listOf(workout)), workout, false, {}, {}, {},
                        onActual, onFinish, {}, {}, {},
                    )
                }
            }
        }
    }
}
