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
        onNodeWithText("Повторения").performScrollTo().performTextReplacement("8")
        onNodeWithText("Сохранить план").performClick()
        runOnIdle {
            assertEquals("День груди", saved?.title)
            assertEquals(" Жим Лежа ", saved?.exercises?.single()?.name)
            assertEquals(Measurement(42.5, 8), saved?.exercises?.single()?.sets?.single()?.planned)
        }
    }

    @Test fun weekControlsKeepTheSelectedDayAndReturnToToday() = runDesktopComposeUiTest(width = 360, height = 780) {
        val recurring = Journal().savePlan(workout(), weekly = true)
        val journal = recurring.finish(recurring.workoutsOn(date).single())
            .savePlan(workout().copy(id = "other", title = "Растяжка", date = date.plusDays(-1)))
        setContent {
            var selected by remember { mutableStateOf(date) }
            JournalTheme { Surface { ScheduleScreen(journal, selected, date, { selected = it }, {}, {}) } }
        }
        onNodeWithText("Завершено 1 из 2").assertExists()
        onNodeWithContentDescription("Следующая неделя").performClick()
        onNodeWithContentDescription("Четверг, 17 декабря 2026").assertIsSelected()
        onNodeWithText("Завершено 0 из 1").assertExists()
        onNodeWithText("К сегодняшнему дню").performClick()
        onNodeWithContentDescription("Четверг, 10 декабря 2026").assertIsSelected()
    }

    @Test fun actualInputAcceptsDecimalCommaAndSavesCorrectSet() = runDesktopComposeUiTest(width = 390, height = 844) {
        var result: Triple<String, String, Measurement?>? = null
        showWorkout(workout(), onActual = { e, s, actual, complete ->
            result = Triple(e, s, actual)
            complete?.invoke(null)
        })
        onNodeWithText("Ввести результат").performClick()
        onNodeWithText("Вес, кг").performTextInput("42,5")
        onNodeWithText("Повторения").performTextInput("8")
        onNodeWithText("Сохранить результат").performClick()
        runOnIdle { assertEquals(Triple("e", "s", Measurement(42.5, 8)), result) }
        onNodeWithText("Сохранить результат").assertDoesNotExist()
    }

    @Test fun quickActionUsesTheFullPlannedMeasurement() = runDesktopComposeUiTest(width = 390, height = 844) {
        var recorded: Measurement? = null
        showWorkout(workout(), onActual = { _, _, actual, _ -> recorded = actual })
        onNodeWithText("Записать по плану").performClick()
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
        onNodeWithText("Ввести результат").performClick()
        onNodeWithText("Вес, кг").performTextInput("41,5")
        onNodeWithText("Повторения").performTextInput("9")
        onNodeWithText("Сохранить результат").performClick()
        onNodeWithText("Не удалось сохранить данные.").assertExists()
        onNodeWithText("Сохранить результат").performClick()
        runOnIdle { assertEquals(Measurement(41.5, 9), recorded) }
    }

    @Test fun dismissingAChangedSetRequiresConfirmation() = runDesktopComposeUiTest(width = 390, height = 844) {
        var saved = false
        showWorkout(workout(), onActual = { _, _, _, _ -> saved = true })
        onNodeWithText("Ввести результат").performClick()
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
        setContent { JournalTheme { Surface { ProgressScreen(Journal(), date) } } }
        onNodeWithText("Здесь появится твой прогресс").assertExists()
        onNodeWithText("Ритм тренировок").assertDoesNotExist()
    }

    @Test fun activityCountsCompletedWorkoutsUpToTodayForEachWeek() = runDesktopComposeUiTest(width = 390, height = 844) {
        val plan = workout()
        val journal = Journal(workouts = listOf(
            plan.copy(id = "today", completed = true),
            plan.copy(id = "yesterday", date = date.plusDays(-1), completed = true),
            plan.copy(id = "pending", date = date.plusDays(-2)),
            plan.copy(id = "last-week", date = date.plusDays(-8), completed = true),
            plan.copy(id = "too-old", date = date.plusDays(-29), completed = true),
            plan.copy(id = "future", date = date.plusDays(1), completed = true),
        ))
        setContent { JournalTheme { Surface { ProgressScreen(journal, date) } } }
        onNodeWithContentDescription("Неделя с 7 декабря 2026, завершено тренировок 2").assertIsSelected()
        onNodeWithContentDescription("Неделя с 16 ноября 2026, завершено тренировок 0").assertExists()
        onNodeWithContentDescription("Неделя с 30 ноября 2026, завершено тренировок 1")
            .performClick()
            .assertIsSelected()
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
