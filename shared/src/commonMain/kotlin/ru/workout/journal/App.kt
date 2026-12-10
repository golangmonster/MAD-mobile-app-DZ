package ru.workout.journal

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.savedstate.read
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.*
import kotlinx.datetime.*
import ru.workout.journal.data.*
import ru.workout.journal.domain.*
import ru.workout.journal.ui.screens.*
import ru.workout.journal.ui.theme.JournalTheme
import kotlin.time.Clock

@OptIn(kotlin.time.ExperimentalTime::class)
@Composable
fun App(storage: JournalStorage) {
    val model = viewModel { JournalViewModel(JournalRepository(storage)) }
    val journal by model.journal.collectAsStateWithLifecycle()
    val load by model.loadStatus.collectAsStateWithLifecycle()
    val busy by model.busy.collectAsStateWithLifecycle()
    val error by model.error.collectAsStateWithLifecycle()
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val rootScreen = entry?.destination?.route in listOf(null, "schedule", "progress")
    var selectedDateText by rememberSaveable { mutableStateOf(Clock.System.todayIn(TimeZone.currentSystemDefault()).toString()) }
    val selectedDate = LocalDate.parse(selectedDateText)
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(error) { error?.let { snackbar.showSnackbar(it, duration = SnackbarDuration.Long); model.clearError() } }

    JournalTheme {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbar) },
            bottomBar = {
                if (rootScreen && load == LoadStatus.READY) NavigationBar {
                    NavigationBarItem(selected = entry?.destination?.route != "progress", onClick = { nav.navigate("schedule") { popUpTo("schedule") { inclusive = true }; launchSingleTop = true } }, icon = { Icon(Icons.Default.CalendarMonth, null) }, label = { Text("Расписание") })
                    NavigationBarItem(selected = entry?.destination?.route == "progress", onClick = { nav.navigate("progress") { popUpTo("schedule"); launchSingleTop = true } }, icon = { Icon(Icons.AutoMirrored.Filled.ShowChart, null) }, label = { Text("Прогресс") })
                }
            },
        ) { padding ->
            Box(Modifier.padding(padding).consumeWindowInsets(padding).imePadding().fillMaxSize()) {
                when (load) {
                    LoadStatus.LOADING -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                    LoadStatus.FAILED -> Column(Modifier.align(Alignment.Center).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Не удалось открыть журнал")
                        Text("Существующие данные не изменены. Повтори попытку.", style = MaterialTheme.typography.bodyMedium)
                        Button(onClick = model::load) { Text("Повторить") }
                    }
                    LoadStatus.READY -> NavHost(nav, startDestination = "schedule") {
                        composable("schedule") {
                            ScheduleScreen(journal, selectedDate, onDate = { selectedDateText = it.toString() }, onCreate = { nav.navigate("editor/$selectedDate/new/single") }, onOpen = { nav.navigate("workout/${it.date}/${it.id}") })
                        }
                        composable("progress") { ProgressScreen(journal) }
                        composable("workout/{date}/{id}") { backStack ->
                            val date = LocalDate.parse(backStack.arguments!!.read { getString("date") })
                            val id = backStack.arguments!!.read { getString("id") }
                            val workout = journal.workoutsOn(date).find { it.id == id }
                            if (workout != null) WorkoutScreen(journal, workout, busy,
                                onBack = { nav.popBackStack() },
                                onEditPlan = { nav.navigate("editor/$date/$id/single") },
                                onEditSchedule = { nav.navigate("editor/$date/$id/series") },
                                onActual = { e, s, actual -> model.change({ it.saveActual(id, date, e, s, actual) }) },
                                onFinish = { model.change({ it.finish(workout) }) },
                                onDelete = { model.change({ it.removeWorkout(workout) }) { nav.popBackStack() } },
                                onStop = { model.change({ it.stopSeries(workout) }) { nav.popBackStack() } },
                                onCopy = { target -> model.change({ it.copyWorkout(workout, target) }) { selectedDateText = target.toString(); nav.popBackStack() } },
                            ) else TextButton(onClick = { nav.popBackStack() }) { Text("Тренировка недоступна · назад") }
                        }
                        composable("editor/{date}/{id}/{scope}") { backStack ->
                            val date = LocalDate.parse(backStack.arguments!!.read { getString("date") })
                            val id = backStack.arguments!!.read { getString("id") }
                            val schedule = backStack.arguments!!.read { getString("scope") } == "series"
                            val current = if (id == "new") null else journal.workoutsOn(date).find { it.id == id }
                            val initial = remember(backStack.id) { current ?: Workout(date = date, title = "", exercises = emptyList()) }
                            EditorScreen(initial, initialWeekly = initial.seriesId != null, editSchedule = schedule, busy = busy,
                                onSave = { edited, weekly -> model.change({ it.savePlan(edited, weekly, schedule) }) { nav.popBackStack() } },
                                onBack = { nav.popBackStack() },
                            )
                        }
                    }
                }
                if (busy && load == LoadStatus.READY) LinearProgressIndicator(Modifier.align(Alignment.TopCenter).fillMaxWidth())
            }
        }
    }
}
