package com.noir.habittracker.ui.screens.run

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.noir.habittracker.data.preferences.UserPreferencesRepository
import com.noir.habittracker.data.repository.HabitRepository
import com.noir.habittracker.domain.model.KmSplit
import com.noir.habittracker.domain.model.RunLayoutMode
import com.noir.habittracker.domain.model.RunMode
import com.noir.habittracker.domain.model.RunSession
import com.noir.habittracker.domain.model.RunTimerOnStop
import com.noir.habittracker.domain.model.RunUiTheme
import com.noir.habittracker.domain.model.RunVisualStyle
import com.noir.habittracker.domain.model.RunnerProfile
import com.noir.habittracker.run.ActiveRunSnapshot
import com.noir.habittracker.run.RunTrackerEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class RunUiState(
    val active: ActiveRunSnapshot = ActiveRunSnapshot(),
    val history: List<RunSession> = emptyList(),
    val totalKm: Double = 0.0,
    val totalRuns: Int = 0,
    val bestPaceSecPerKm: Int = 0,
    val layoutMode: RunLayoutMode = RunLayoutMode.FOCUS,
    val visualStyle: RunVisualStyle = RunVisualStyle.STRAVA_MAP,
    val uiTheme: RunUiTheme = RunUiTheme.STRAVA,
    val timerOnStop: RunTimerOnStop = RunTimerOnStop.PAUSE,
    val runnerProfile: RunnerProfile = RunnerProfile(),
    val prefsLoaded: Boolean = false,
    val savedSummary: RunSession? = null,
    val savedSummarySplits: List<KmSplit> = emptyList(),
    val savedSummaryGapSecPerKm: Int = 0
)

class RunViewModel(
    private val runEngine: RunTrackerEngine,
    private val habitRepository: HabitRepository,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val savedSummary = MutableStateFlow<RunSession?>(null)
    private val savedSummarySplits = MutableStateFlow<List<KmSplit>>(emptyList())
    private val savedSummaryGap = MutableStateFlow(0)

    val uiState: StateFlow<RunUiState> = combine(
        runEngine.snapshot,
        habitRepository.observeRuns(),
        preferencesRepository.preferences,
        savedSummary,
        savedSummarySplits,
        savedSummaryGap
    ) { values ->
        val active = values[0] as ActiveRunSnapshot
        @Suppress("UNCHECKED_CAST")
        val history = values[1] as List<RunSession>
        val prefs = values[2] as com.noir.habittracker.domain.model.UserPreferences
        val summary = values[3] as RunSession?
        @Suppress("UNCHECKED_CAST")
        val splits = values[4] as List<KmSplit>
        val gap = values[5] as Int

        runEngine.updateProfile(prefs.runnerProfile)
        runEngine.updateTimerOnStop(prefs.runTimerOnStop)
        val totalKm = history.sumOf { it.distanceKm }
        val bestPace = history
            .map { it.avgPaceSecPerKm }
            .filter { it in 120..1800 }
            .minOrNull() ?: 0
        RunUiState(
            active = active,
            history = history,
            totalKm = totalKm,
            totalRuns = history.size,
            bestPaceSecPerKm = bestPace,
            layoutMode = prefs.runLayoutMode,
            visualStyle = prefs.runVisualStyle,
            uiTheme = prefs.runUiTheme,
            timerOnStop = prefs.runTimerOnStop,
            runnerProfile = prefs.runnerProfile,
            prefsLoaded = true,
            savedSummary = summary,
            savedSummarySplits = splits,
            savedSummaryGapSecPerKm = gap
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RunUiState()
    )

    fun selectLayoutMode(mode: RunLayoutMode) {
        viewModelScope.launch { preferencesRepository.setRunLayoutMode(mode) }
    }

    fun selectVisualStyle(style: RunVisualStyle) {
        viewModelScope.launch { preferencesRepository.setRunVisualStyle(style) }
    }

    fun selectUiTheme(theme: RunUiTheme) {
        viewModelScope.launch { preferencesRepository.setRunUiTheme(theme) }
    }

    fun selectTimerOnStop(mode: RunTimerOnStop) {
        runEngine.updateTimerOnStop(mode)
        viewModelScope.launch { preferencesRepository.setRunTimerOnStop(mode) }
    }

    fun selectActivityMode(mode: RunMode) = runEngine.setIdleActivityMode(mode)

    fun saveRunnerProfile(profile: RunnerProfile) {
        runEngine.updateProfile(profile.copy(isConfigured = true))
        viewModelScope.launch { preferencesRepository.setRunnerProfile(profile) }
    }

    fun startRun(hasLocationPermission: Boolean) = runEngine.start(
        hasLocationPermission = hasLocationPermission,
        profile = uiState.value.runnerProfile
    )

    fun pauseRun() = runEngine.pause()

    fun resumeRun(hasLocationPermission: Boolean) = runEngine.resume(hasLocationPermission)

    fun finishAndSave(title: String) {
        val gapPace = runEngine.snapshot.value.let { snap ->
            if (snap.elevationGainMeters >= 5.0) snap.gradeAdjustedPaceSecPerKm else 0
        }
        val (session, splits) = runEngine.finishAndBuildSession(note = title) ?: return
        viewModelScope.launch {
            val id = habitRepository.saveRun(session)
            savedSummarySplits.value = splits
            savedSummaryGap.value = gapPace
            savedSummary.value = session.copy(id = id)
        }
    }

    fun discardRun() = runEngine.discard()

    fun dismissSummary() {
        savedSummary.value = null
        savedSummarySplits.value = emptyList()
        savedSummaryGap.value = 0
    }

    fun deleteRun(id: Long) {
        viewModelScope.launch { habitRepository.deleteRun(id) }
    }
}
