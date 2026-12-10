package ru.workout.journal

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.*
import androidx.savedstate.read
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import ru.workout.journal.data.JournalRepository
import ru.workout.journal.data.JournalStorage
import ru.workout.journal.domain.*
import ru.workout.journal.ui.screens.*
import ru.workout.journal.ui.theme.JournalTheme
import kotlin.time.Clock

private const val ScheduleRoute = "schedule"
private const val ProgressRoute = "progress"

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
    val route = entry?.destination?.route
    val rootScreen = route == null || route == ScheduleRoute || route == ProgressRoute
    val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
    var selectedDateText by rememberSaveable { mutableStateOf(today.toString()) }
    val selectedDate = LocalDate.parse(selectedDateText)
    val snackbar = remember { SnackbarHostState() }

    fun openSchedule() {
        if (route == ProgressRoute) nav.popBackStack(ScheduleRoute, inclusive = false, saveState = true)
    }

    LaunchedEffect(error) {
        error?.let {
            snackbar.showSnackbar(it, duration = SnackbarDuration.Long)
            model.clearError()
        }
    }

    JournalTheme {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbar) },
            bottomBar = {
                if (rootScreen && load == LoadStatus.READY) {
                    JournalNavigation(
                        showProgress = route == ProgressRoute,
                        onSchedule = ::openSchedule,
                        onProgress = {
                            if (route != ProgressRoute) {
                                nav.navigate(ProgressRoute) {
                                    popUpTo(ScheduleRoute) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        },
                    )
                }
            },
        ) { padding ->
            Box(Modifier.padding(padding).consumeWindowInsets(padding).imePadding().fillMaxSize()) {
                when (load) {
                    LoadStatus.LOADING -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                    LoadStatus.FAILED -> Column(
                        Modifier.align(Alignment.Center).padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text("Не удалось открыть журнал", style = MaterialTheme.typography.titleLarge)
                        Button(onClick = model::load) { Text("Повторить попытку") }
                    }
                    LoadStatus.READY -> NavHost(
                        nav,
                        startDestination = ScheduleRoute,
                        modifier = Modifier.align(Alignment.TopCenter).fillMaxHeight().widthIn(max = 640.dp).fillMaxWidth(),
                    ) {
                        composable(ScheduleRoute) {
                            ScheduleScreen(
                                journal, selectedDate, today,
                                onDate = { selectedDateText = it.toString() },
                                onCreate = { nav.navigate("editor/$selectedDate/new/single") },
                                onOpen = { nav.navigate("workout/${it.date}/${it.id}") },
                            )
                        }
                        composable(ProgressRoute) { ProgressScreen(journal, today, onSchedule = ::openSchedule) }
                        composable("workout/{date}/{id}") { backStack ->
                            val arguments = requireNotNull(backStack.arguments)
                            val date = LocalDate.parse(arguments.read { getString("date") })
                            val id = arguments.read { getString("id") }
                            val workout = journal.workoutsOn(date).firstOrNull { it.id == id }
                            if (workout != null) {
                                WorkoutScreen(
                                    journal, workout, busy,
                                    onBack = { nav.popBackStack() },
                                    onEditPlan = { nav.navigate("editor/$date/$id/single") },
                                    onEditSchedule = { nav.navigate("editor/$date/$id/series") },
                                    onActual = { exercise, set, actual, onResult ->
                                        model.change(
                                            { it.saveActual(id, date, exercise, set, actual) },
                                            onFailure = onResult,
                                            onSuccess = { onResult?.invoke(null) },
                                        )
                                    },
                                    onFinish = { model.change({ it.finish(workout) }) },
                                    onDelete = { model.change({ it.removeWorkout(workout) }) { nav.popBackStack() } },
                                    onStop = { model.change({ it.stopSeries(workout) }) { nav.popBackStack() } },
                                    onCopy = { target ->
                                        model.change({ it.copyWorkout(workout, target) }) {
                                            selectedDateText = target.toString()
                                            nav.popBackStack()
                                        }
                                    },
                                )
                            } else {
                                TextButton(onClick = { nav.popBackStack() }) { Text("Вернуться к расписанию") }
                            }
                        }
                        composable("editor/{date}/{id}/{scope}") { backStack ->
                            val arguments = requireNotNull(backStack.arguments)
                            val date = LocalDate.parse(arguments.read { getString("date") })
                            val id = arguments.read { getString("id") }
                            val schedule = arguments.read { getString("scope") } == "series"
                            val current = if (id == "new") null else journal.workoutsOn(date).firstOrNull { it.id == id }
                            val initial = remember(backStack.id) {
                                current ?: Workout(date = date, title = "", exercises = emptyList())
                            }
                            EditorScreen(
                                initial, initialWeekly = initial.seriesId != null, editSchedule = schedule, busy = busy,
                                onSave = { edited, weekly ->
                                    model.change({ it.savePlan(edited, weekly, schedule) }) {
                                        if (current != null && current.seriesId == null && weekly) {
                                            nav.popBackStack(ScheduleRoute, inclusive = false)
                                        } else nav.popBackStack()
                                    }
                                },
                                onBack = { nav.popBackStack() },
                            )
                        }
                    }
                }
                if (busy && load == LoadStatus.READY) {
                    LinearProgressIndicator(Modifier.align(Alignment.TopCenter).fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun JournalNavigation(showProgress: Boolean, onSchedule: () -> Unit, onProgress: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val itemColors = NavigationBarItemDefaults.colors(
        selectedIconColor = colors.onPrimaryContainer,
        selectedTextColor = colors.primary,
        indicatorColor = colors.primaryContainer,
        unselectedIconColor = colors.onSurfaceVariant,
        unselectedTextColor = colors.onSurfaceVariant,
    )
    Column {
        HorizontalDivider()
        NavigationBar(containerColor = colors.surface, tonalElevation = 0.dp) {
            NavigationBarItem(
                selected = !showProgress,
                onClick = onSchedule,
                icon = { Icon(Icons.Default.CalendarMonth, contentDescription = null) },
                label = { Text("Расписание") },
                colors = itemColors,
            )
            NavigationBarItem(
                selected = showProgress,
                onClick = onProgress,
                icon = { Icon(Icons.AutoMirrored.Filled.ShowChart, contentDescription = null) },
                label = { Text("Прогресс") },
                colors = itemColors,
            )
        }
    }
}
