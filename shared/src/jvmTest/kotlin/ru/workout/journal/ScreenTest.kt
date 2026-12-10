@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package ru.workout.journal

import androidx.compose.ui.test.*
import kotlinx.datetime.LocalDate
import ru.workout.journal.domain.*
import ru.workout.journal.ui.screens.*
import ru.workout.journal.ui.theme.JournalTheme
import kotlin.test.*

class ScreenTest {
    private val date = LocalDate(2026, 12, 10)
    private fun workout() = Workout(id = "w", date = date, title = "Грудь", exercises = listOf(
        Exercise("e", "Жим лёжа", ExerciseKind.STRENGTH, listOf(SetEntry("s", Measurement(40.0, 10))))
    ))

    @Test fun editorRejectsEmptyPlanWithoutCallingSave() = runDesktopComposeUiTest(width = 390, height = 844) {
        var saved = false
        setContent { JournalTheme { EditorScreen(Workout(date = date, title = "", exercises = emptyList()), false, false, false, { _, _ -> saved = true }, {}) } }
        onNodeWithText("Сохранить план").performScrollTo().performClick()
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
        onNodeWithText("Сохранить план").performScrollTo().performClick()
        runOnIdle {
            assertEquals("День груди", saved?.title)
            assertEquals(" Жим Лежа ", saved?.exercises?.single()?.name)
            assertEquals(Measurement(42.5, 8), saved?.exercises?.single()?.sets?.single()?.planned)
        }
    }

    @Test fun actualInputAcceptsDecimalCommaAndSavesCorrectSet() = runDesktopComposeUiTest(width = 390, height = 844) {
        var result: Triple<String, String, Measurement?>? = null
        val workout = workout()
        setContent { JournalTheme { WorkoutScreen(Journal(workouts = listOf(workout)), workout, false, {}, {}, {},
            { e, s, actual -> result = Triple(e, s, actual) }, {}, {}, {}, {}) } }
        onNodeWithText("Факт, кг").performScrollTo().performTextInput("42,5")
        onNodeWithText("Повторения").performTextInput("8")
        onNodeWithContentDescription("Сохранить подход 1").performClick()
        runOnIdle { assertEquals(Triple("e", "s", Measurement(42.5, 8)), result) }
    }

    @Test fun finishingWithUnsavedActualDoesNotLoseInput() = runDesktopComposeUiTest(width = 390, height = 844) {
        var finished = false
        val workout = workout()
        setContent { JournalTheme { WorkoutScreen(Journal(workouts = listOf(workout)), workout, false, {}, {}, {},
            { _, _, _ -> }, { finished = true }, {}, {}, {}) } }
        onNodeWithText("Факт, кг").performScrollTo().performTextInput("40")
        onNodeWithText("Завершить тренировку").performScrollTo().performClick()
        onNodeWithText("Есть несохранённые подходы").assertExists()
        runOnIdle { assertFalse(finished) }
    }

    @Test fun progressStartsEmptyInsteadOfShowingFakeResults() = runDesktopComposeUiTest(width = 390, height = 844) {
        setContent { JournalTheme { ProgressScreen(Journal()) } }
        onNodeWithText("Здесь появится твой прогресс").assertExists()
    }

    @Test fun copyingWithUnsavedActualRequiresSavingFirst() = runDesktopComposeUiTest(width = 390, height = 844) {
        val workout = workout()
        setContent { JournalTheme { WorkoutScreen(Journal(workouts = listOf(workout)), workout, false, {}, {}, {}, { _, _, _ -> }, {}, {}, {}, {}) } }
        onNodeWithText("Факт, кг").performScrollTo().performTextInput("40")
        onNodeWithContentDescription("Действия с тренировкой").performClick()
        onNodeWithText("Скопировать на другую дату").performClick()
        onNodeWithText("Есть несохранённые подходы").assertExists()
    }

    @Test fun stoppingWithUnsavedActualRequiresSavingFirst() = runDesktopComposeUiTest(width = 390, height = 844) {
        val workout = workout().copy(seriesId = "weekly")
        setContent { JournalTheme { WorkoutScreen(Journal(workouts = listOf(workout)), workout, false, {}, {}, {}, { _, _, _ -> }, {}, {}, {}, {}) } }
        onNodeWithText("Факт, кг").performScrollTo().performTextInput("40")
        onNodeWithContentDescription("Действия с тренировкой").performClick()
        onNodeWithText("Остановить повторы с этой даты").performClick()
        onNodeWithText("Есть несохранённые подходы").assertExists()
    }
}
