package com.noir.habittracker.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.noir.habittracker.di.AppContainer
import com.noir.habittracker.domain.model.UserPreferences
import com.noir.habittracker.ui.components.FloatingBottomBar
import com.noir.habittracker.ui.components.HeroWallpaperBackdrop
import com.noir.habittracker.ui.components.NoirAuroraBackground
import com.noir.habittracker.ui.components.NoirTab
import com.noir.habittracker.ui.screens.detail.HabitDetailScreen
import com.noir.habittracker.ui.screens.detail.HabitDetailViewModel
import com.noir.habittracker.ui.screens.editor.AddEditHabitScreen
import com.noir.habittracker.ui.screens.editor.AddEditHabitViewModel
import com.noir.habittracker.ui.screens.habits.HabitsScreen
import com.noir.habittracker.ui.screens.habits.HabitsViewModel
import com.noir.habittracker.ui.screens.home.HomeEvent
import com.noir.habittracker.ui.screens.home.HomeScreen
import com.noir.habittracker.ui.screens.home.HomeViewModel
import com.noir.habittracker.ui.screens.insights.InsightsScreen
import com.noir.habittracker.ui.screens.insights.InsightsViewModel
import com.noir.habittracker.ui.screens.run.RunScreen
import com.noir.habittracker.ui.screens.run.RunViewModel
import com.noir.habittracker.ui.screens.settings.SettingsScreen
import com.noir.habittracker.ui.screens.settings.SettingsViewModel
import com.noir.habittracker.ui.theme.NoirTheme
import kotlinx.coroutines.launch

private object NoirRoutes {
    const val HOME = "home"
    const val HABITS = "habits"
    const val INSIGHTS = "insights"
    const val SETTINGS = "settings"
    const val RUN = "run"
    const val EDITOR = "editor?habitId={habitId}"
    const val DETAIL = "detail/{habitId}"

    fun editor(habitId: Long? = null): String =
        if (habitId != null && habitId > 0L) "editor?habitId=$habitId" else "editor?habitId=-1"

    fun detail(habitId: Long): String = "detail/$habitId"
}

@Composable
fun NoirApp(
    container: AppContainer,
    initialHabitIdToOpen: Long? = null,
    openRunSaveTrigger: Int = 0
) {
    val prefs by container.preferencesRepository.preferences
        .collectAsStateWithLifecycle(initialValue = UserPreferences())
    val runSnapshot by container.runTrackerEngine.snapshot.collectAsStateWithLifecycle()
    val timerState by container.habitTimerEngine.state.collectAsStateWithLifecycle()

    NoirTheme(
        surfaceTheme = prefs.surfaceTheme,
        accentPalette = prefs.accentPalette,
        hapticsEnabled = prefs.hapticFeedbackEnabled,
        soundsEnabled = prefs.soundsEnabled,
        soundEngine = container.soundEngine,
        seasonEffect = prefs.seasonEffect,
        progressRingStyle = prefs.progressRingStyle,
        fontStyle = prefs.fontStyle,
        heroCardTheme = prefs.heroCardTheme,
        clockRegion = prefs.clockRegion,
        activeHeroPreset = prefs.activeHeroPreset,
        isSportyTheme = prefs.isSportyTheme
    ) {
        val navController = rememberNavController()
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = navBackStackEntry?.destination?.route
        val snackbarHostState = remember { SnackbarHostState() }
        val scope = rememberCoroutineScope()
        val palette = NoirTheme.palette

        val currentTab = when (currentRoute) {
            NoirRoutes.HOME -> NoirTab.HOME
            NoirRoutes.HABITS -> NoirTab.HABITS
            NoirRoutes.INSIGHTS -> NoirTab.INSIGHTS
            NoirRoutes.SETTINGS -> NoirTab.SETTINGS
            else -> null
        }

        val showBottomBar = currentTab != null

        LaunchedEffect(initialHabitIdToOpen) {
            if (initialHabitIdToOpen != null && initialHabitIdToOpen > 0L) {
                navController.navigate(NoirRoutes.detail(initialHabitIdToOpen))
            }
        }

        LaunchedEffect(openRunSaveTrigger) {
            if (openRunSaveTrigger > 0 && currentRoute != NoirRoutes.RUN) {
                navController.navigate(NoirRoutes.RUN) { launchSingleTop = true }
            }
        }

        fun navigateToTab(tab: NoirTab) {
            val target = when (tab) {
                NoirTab.HOME -> NoirRoutes.HOME
                NoirTab.HABITS -> NoirRoutes.HABITS
                NoirTab.INSIGHTS -> NoirRoutes.INSIGHTS
                NoirTab.SETTINGS -> NoirRoutes.SETTINGS
            }
            navController.navigate(target) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }

        Box(modifier = Modifier.fillMaxSize()) {
            val activeHero = prefs.activeHeroPreset
            when {
                prefs.isSportyTheme -> {
                    // Minimal pitch-black Strava-inspired sporty canvas — zero images, zero aurora glow
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black)
                    )
                }
                activeHero != null -> {
                    HeroWallpaperBackdrop(preset = activeHero)
                }
                else -> {
                    NoirAuroraBackground()
                }
            }

            NavHost(
                navController = navController,
                startDestination = NoirRoutes.HOME,
                enterTransition = { fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) },
                exitTransition = { fadeOut(tween(170)) },
                popEnterTransition = { fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) },
                popExitTransition = { fadeOut(tween(170)) }
            ) {
                composable(NoirRoutes.HOME) {
                    val vm: HomeViewModel = viewModel(
                        factory = SimpleViewModelFactory {
                            HomeViewModel(container.habitRepository, container.preferencesRepository)
                        }
                    )
                    val state by vm.uiState.collectAsStateWithLifecycle()

                    LaunchedEffect(vm) {
                        vm.events.collect { event ->
                            if (event is HomeEvent.HabitToggled) {
                                scope.launch {
                                    snackbarHostState.currentSnackbarData?.dismiss()
                                    val label = when {
                                        event.dailyTarget > 1 && !event.nowCompleted && event.newCount > 0 ->
                                            "${event.newCount} / ${event.dailyTarget} · ${event.habitName}"
                                        event.nowCompleted -> "Completed ${event.habitName}"
                                        else -> "Marked ${event.habitName} incomplete"
                                    }
                                    val result = snackbarHostState.showSnackbar(
                                        message = label,
                                        actionLabel = "Undo",
                                        duration = SnackbarDuration.Short
                                    )
                                    if (result == SnackbarResult.ActionPerformed) {
                                        vm.undoToggle(
                                            habitId = event.habitId,
                                            dateEpochDay = event.dateEpochDay,
                                            revertToCount = event.prevCount
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HomeScreen(
                        state = state,
                        onToggleHabit = vm::toggleHabit,
                        onOpenHabitDetail = { id -> navController.navigate(NoirRoutes.detail(id)) },
                        onAddHabit = { navController.navigate(NoirRoutes.editor()) },
                        onOpenRun = { navController.navigate(NoirRoutes.RUN) },
                        isRunActive = runSnapshot.isActive
                    )
                }

                composable(NoirRoutes.HABITS) {
                    val vm: HabitsViewModel = viewModel(
                        factory = SimpleViewModelFactory {
                            HabitsViewModel(
                                container.habitRepository,
                                container.preferencesRepository,
                                container.reminderScheduler
                            )
                        }
                    )
                    val state by vm.uiState.collectAsStateWithLifecycle()

                    HabitsScreen(
                        state = state,
                        timerState = timerState,
                        onSelectSection = vm::selectSection,
                        onSelectCategory = vm::selectCategory,
                        onOpenDetail = { id -> navController.navigate(NoirRoutes.detail(id)) },
                        onEditHabit = { id -> navController.navigate(NoirRoutes.editor(id)) },
                        onToggleArchive = vm::toggleArchive,
                        onDeleteHabit = vm::deleteHabit,
                        onSaveNote = vm::saveNote,
                        onDeleteNote = vm::deleteNote,
                        onTimerSelectHabit = container.habitTimerEngine::selectHabit,
                        onTimerSelectDuration = container.habitTimerEngine::selectDuration,
                        onTimerAddSeconds = container.habitTimerEngine::addSeconds,
                        onTimerStartOrResume = container.habitTimerEngine::startOrResume,
                        onTimerPause = container.habitTimerEngine::pause,
                        onTimerStop = container.habitTimerEngine::stop,
                        onTimerDismissAlarm = container.habitTimerEngine::dismissAlarm,
                        onTimerCompleteHabit = vm::markHabitCompleteFromTimer
                    )
                }

                composable(NoirRoutes.INSIGHTS) {
                    val vm: InsightsViewModel = viewModel(
                        factory = SimpleViewModelFactory { InsightsViewModel(container.habitRepository) }
                    )
                    val state by vm.uiState.collectAsStateWithLifecycle()

                    InsightsScreen(
                        state = state,
                        onPreviousMonth = vm::previousMonth,
                        onNextMonth = vm::nextMonth,
                        onSelectDate = vm::selectDate,
                        onOpenHabitDetail = { id -> navController.navigate(NoirRoutes.detail(id)) }
                    )
                }

                composable(NoirRoutes.SETTINGS) {
                    val vm: SettingsViewModel = viewModel(
                        factory = SimpleViewModelFactory {
                            SettingsViewModel(
                                container.preferencesRepository,
                                container.habitRepository,
                                container.backupManager,
                                container.reminderScheduler
                            )
                        }
                    )
                    val state by vm.uiState.collectAsStateWithLifecycle()
                    val appContext = LocalContext.current.applicationContext

                    LaunchedEffect(state.statusMessage) {
                        val msg = state.statusMessage
                        if (!msg.isNullOrBlank()) {
                            snackbarHostState.currentSnackbarData?.dismiss()
                            snackbarHostState.showSnackbar(
                                message = if (msg.startsWith("Downloaded")) "Downloaded" else msg,
                                duration = SnackbarDuration.Short
                            )
                        }
                    }

                    SettingsScreen(
                        state = state,
                        onSelectTheme = vm::setSurfaceTheme,
                        onSelectAccent = vm::setAccentPalette,
                        onSelectAppIcon = { option ->
                            vm.setAppIconKey(option.key)
                            AppIconManager.applyIcon(appContext, option)
                        },
                        onToggleHaptics = vm::setHapticFeedback,
                        onToggleSounds = vm::setSoundsEnabled,
                        onHomeTitleChange = vm::setHomeTitle,
                        onSelectSeason = vm::setSeasonEffect,
                        onSelectRingStyle = vm::setProgressRingStyle,
                        onSelectFont = vm::setFontStyle,
                        onSelectHeaderMode = vm::setHomeHeaderMode,
                        onSelectWatchStyle = vm::setDigitalWatchStyle,
                        onSelectCardTheme = vm::setHeroCardTheme,
                        onSelectClockRegion = vm::setClockRegion,
                        onSelectHeroPresetMode = vm::setHeroPresetMode,
                        onSelectHeroPreset = vm::setHeroThemePreset,
                        onToggleGlobalReminders = vm::setGlobalReminders,
                        onSelectBackupFolder = vm::setCustomBackupFolder,
                        onResetBackupFolder = vm::resetBackupFolder,
                        onExportJson = vm::exportJsonBackup,
                        onExportExcel = vm::exportExcel,
                        onImportUriSelected = vm::loadImportFile,
                        onConfirmImport = vm::confirmImport,
                        onDismissImport = vm::dismissImportDialog,
                        onResetApp = vm::resetAllData,
                        onClearStatus = vm::clearStatusMessage
                    )
                }

                composable(NoirRoutes.RUN) {
                    val vm: RunViewModel = viewModel(
                        factory = SimpleViewModelFactory {
                            RunViewModel(
                                container.runTrackerEngine,
                                container.habitRepository,
                                container.preferencesRepository
                            )
                        }
                    )
                    val state by vm.uiState.collectAsStateWithLifecycle()

                    RunScreen(
                        state = state,
                        onSelectLayoutMode = vm::selectLayoutMode,
                        onSelectVisualStyle = vm::selectVisualStyle,
                        onSelectUiTheme = vm::selectUiTheme,
                        onSelectTimerOnStop = vm::selectTimerOnStop,
                        onSelectActivityMode = vm::selectActivityMode,
                        onSaveProfile = vm::saveRunnerProfile,
                        autoOpenSaveTrigger = openRunSaveTrigger,
                        onStartRun = vm::startRun,
                        onPauseRun = vm::pauseRun,
                        onResumeRun = vm::resumeRun,
                        onFinishRun = vm::finishAndSave,
                        onDiscardRun = vm::discardRun,
                        onDismissSummary = vm::dismissSummary,
                        onDeleteRun = vm::deleteRun,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(
                    route = NoirRoutes.EDITOR,
                    arguments = listOf(
                        navArgument("habitId") {
                            type = NavType.LongType
                            defaultValue = -1L
                        }
                    ),
                    enterTransition = {
                        slideInVertically(spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow)) { it / 6 } +
                            fadeIn(tween(200))
                    },
                    exitTransition = {
                        slideOutVertically(tween(200)) { it / 6 } + fadeOut(tween(160))
                    }
                ) { entry ->
                    val rawId = entry.arguments?.getLong("habitId") ?: -1L
                    val editingId = rawId.takeIf { it > 0L }
                    val vm: AddEditHabitViewModel = viewModel(
                        key = "editor_${editingId ?: "new"}",
                        factory = SimpleViewModelFactory {
                            AddEditHabitViewModel(
                                editingHabitId = editingId,
                                habitRepository = container.habitRepository,
                                preferencesRepository = container.preferencesRepository,
                                reminderScheduler = container.reminderScheduler
                            )
                        }
                    )
                    val state by vm.uiState.collectAsStateWithLifecycle()

                    AddEditHabitScreen(
                        state = state,
                        onApplyPreset = vm::applyPreset,
                        onNameChange = vm::updateName,
                        onDescriptionChange = vm::updateDescription,
                        onNoteChange = vm::updateNote,
                        onSelectIcon = vm::selectIcon,
                        onSelectCategory = vm::selectCategory,
                        onSetCustomCategory = vm::setCustomCategory,
                        onSelectColor = vm::selectColor,
                        onSelectFrequency = vm::selectFrequency,
                        onToggleWeekday = vm::toggleWeekday,
                        onWeeklyTargetChange = vm::updateWeeklyTarget,
                        onDailyTargetCountChange = vm::updateDailyTargetCount,
                        onStartDateChange = vm::setStartDate,
                        onEndDateChange = vm::setEndDate,
                        onToggleBackfillDay = vm::toggleBackfillDay,
                        onReminderEnabledChange = vm::setReminderEnabled,
                        onReminderTimeChange = vm::setReminderTime,
                        onSave = { vm.save { navController.popBackStack() } },
                        onDelete = {
                            vm.delete {
                                navController.popBackStack(NoirRoutes.HOME, false)
                            }
                        },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(
                    route = NoirRoutes.DETAIL,
                    arguments = listOf(
                        navArgument("habitId") { type = NavType.LongType }
                    ),
                    enterTransition = {
                        slideInVertically(spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow)) { it / 14 } +
                            fadeIn(tween(200))
                    },
                    popExitTransition = {
                        slideOutVertically(tween(200)) { it / 14 } + fadeOut(tween(160))
                    }
                ) { entry ->
                    val habitId = entry.arguments?.getLong("habitId") ?: -1L
                    val vm: HabitDetailViewModel = viewModel(
                        key = "detail_$habitId",
                        factory = SimpleViewModelFactory {
                            HabitDetailViewModel(
                                habitId = habitId,
                                habitRepository = container.habitRepository,
                                preferencesRepository = container.preferencesRepository,
                                reminderScheduler = container.reminderScheduler
                            )
                        }
                    )
                    val state by vm.uiState.collectAsStateWithLifecycle()

                    HabitDetailScreen(
                        state = state,
                        onPreviousMonth = vm::previousMonth,
                        onNextMonth = vm::nextMonth,
                        onSelectDate = vm::selectDate,
                        onToggleDate = vm::toggleDate,
                        onSaveDailyNote = vm::saveDailyNote,
                        onToggleToday = vm::toggleToday,
                        onEdit = { id -> navController.navigate(NoirRoutes.editor(id)) },
                        onToggleArchive = vm::toggleArchive,
                        onDelete = { vm.delete { navController.popBackStack() } },
                        onBack = { navController.popBackStack() }
                    )
                }
            }

            // Floating Undo Snackbar above Bottom Bar
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(start = 20.dp, end = 20.dp, bottom = 96.dp)
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = palette.glassFallbackOpaque,
                    contentColor = palette.textPrimary,
                    actionColor = palette.accent,
                    shape = RoundedCornerShape(18.dp)
                )
            }

            // Floating Pill-Shaped Liquid Glass Bottom Navigation Bar
            AnimatedVisibility(
                visible = showBottomBar,
                enter = slideInVertically(spring(dampingRatio = 0.82f)) { it } + fadeIn(tween(200)),
                exit = slideOutVertically(tween(180)) { it } + fadeOut(tween(150)),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                if (currentTab != null) {
                    FloatingBottomBar(
                        currentTab = currentTab,
                        onSelectTab = ::navigateToTab
                    )
                }
            }
        }
    }
}
