package com.cadence.app.ui.viewmodel

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cadence.app.core.data.prefs.PreferencesManager
import com.cadence.app.core.data.prefs.UserPreferences
import com.cadence.app.core.data.repository.TrackerRepository
import com.cadence.app.core.domain.AiToolItem
import com.cadence.app.core.domain.AiToolStatus
import com.cadence.app.core.domain.CanonicalHabits
import com.cadence.app.core.domain.DemoPreset
import com.cadence.app.core.domain.ScoringEngine
import com.cadence.app.core.domain.SeedPresets
import com.cadence.app.core.domain.ThemeMode
import com.cadence.app.core.export.BackupManager
import com.cadence.app.core.haptics.FeedbackEngine
import com.cadence.app.core.haptics.FeedbackKind
import com.cadence.app.core.reminder.NightlyReminderWorker
import com.cadence.app.ui.navigation.AiFilter
import com.cadence.app.ui.navigation.AppTab
import com.cadence.app.ui.navigation.MonthSubView
import com.cadence.app.widget.WidgetUpdater
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID
import javax.inject.Inject

data class ToastState(
    val message: String,
    val actionLabel: String? = null,
    val actionId: Long = 0L
)

private val initialToday: LocalDate = LocalDate.now()

data class NavUiState(
    val tab: AppTab = AppTab.TODAY,
    val activeYear: Int = initialToday.year,
    val selectedDateIso: String = initialToday.toString(),
    val activeMonthIndex0: Int = initialToday.monthValue - 1,
    val monthSubView: MonthSubView = MonthSubView.MATRIX,
    val expandedWeekIndex: Int? = ScoringEngine.weekForDay(initialToday.year, initialToday.monthValue - 1, initialToday.dayOfMonth).index,
    val aiMonthIndex0: Int = initialToday.monthValue - 1,
    val aiFilter: AiFilter = AiFilter.MONTH,
    val aiQuery: String = "",
    val activePreset: DemoPreset = DemoPreset.BALANCED,
    val showSettings: Boolean = false,
    val showLegend: Boolean = false,
    val showCommandPalette: Boolean = false,
    val showOnboarding: Boolean = false,
    val coachingHabitId: String? = null,
    val editingAiToolId: String? = null,
    val showAddAiTool: Boolean = false,
    val futureShakeToken: Long = 0L,
    val toast: ToastState? = null
)

data class TrackerUiState(
    val logs: Map<String, Set<String>> = emptyMap(),
    val aiTicks: Set<String> = emptySet(),
    val aiTools: List<AiToolItem> = emptyList(),
    val prefs: UserPreferences = UserPreferences(),
    val nav: NavUiState = NavUiState(),
    val todayIso: String = initialToday.toString()
) {
    /** Strictly filtered logs <= todayIso so future entries never leak into UI or scores. */
    val effectiveLogs: Map<String, Set<String>>
        get() = logs.filterKeys { it <= todayIso }

    val effectiveAiTicks: Set<String>
        get() = aiTicks.filter { it <= todayIso.take(7) }.toSet()
}

@HiltViewModel
class TrackerViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: TrackerRepository,
    private val preferences: PreferencesManager,
    private val feedback: FeedbackEngine,
    private val backupManager: BackupManager
) : ViewModel() {

    private val navState = MutableStateFlow(NavUiState())
    private var pendingToastAction: (() -> Unit)? = null
    private var toastJob: Job? = null

    val uiState: StateFlow<TrackerUiState> = combine(
        repository.logsFlow,
        repository.aiTicksFlow,
        repository.aiToolsFlow,
        preferences.preferencesFlow,
        navState
    ) { logs, aiTicks, aiTools, prefs, nav ->
        val resolvedToday = resolveTodayIso(prefs)
        TrackerUiState(
            logs = logs,
            aiTicks = aiTicks,
            aiTools = aiTools,
            prefs = prefs,
            nav = nav,
            todayIso = resolvedToday
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TrackerUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            WidgetUpdater.updateAll(context)
        }
    }

    private fun resolveTodayIso(prefs: UserPreferences): String {
        prefs.simulatedTodayIso?.let { return it }
        val nowTime = LocalTime.now()
        val rawDate = LocalDate.now()
        val adjusted = if (prefs.graceCutoff2Am && nowTime.hour < 2) rawDate.minusDays(1) else rawDate
        return adjusted.toString()
    }

    fun selectTab(tab: AppTab) = navState.update { it.copy(tab = tab) }

    fun setYear(year: Int) {
        navState.update { it.copy(activeYear = year.coerceIn(2000, 2100), expandedWeekIndex = 1) }
    }

    fun selectDate(dateIso: String) {
        val state = uiState.value
        if (dateIso > state.todayIso) {
            feedback.play(FeedbackKind.WARNING, state.prefs.soundEffects)
            navState.update { it.copy(futureShakeToken = System.nanoTime()) }
            showToast("Future dates unlock each morning.")
            return
        }
        val parsed = ScoringEngine.parseIso(dateIso)
        navState.update {
            it.copy(
                activeYear = parsed.year,
                selectedDateIso = dateIso,
                activeMonthIndex0 = parsed.monthNumber - 1,
                expandedWeekIndex = ScoringEngine.weekForDay(parsed.year, parsed.monthNumber - 1, parsed.dayOfMonth).index
            )
        }
    }

    fun jumpToToday() {
        val today = uiState.value.todayIso
        val parsed = ScoringEngine.parseIso(today)
        navState.update {
            it.copy(
                tab = AppTab.TODAY,
                activeYear = parsed.year,
                selectedDateIso = today,
                activeMonthIndex0 = parsed.monthNumber - 1,
                aiMonthIndex0 = parsed.monthNumber - 1,
                expandedWeekIndex = ScoringEngine.weekForDay(parsed.year, parsed.monthNumber - 1, parsed.dayOfMonth).index
            )
        }
    }

    fun toggleHabit(dateIso: String, habitId: String, quietUnmark: Boolean = false) {
        val state = uiState.value
        if (dateIso > state.todayIso) {
            feedback.play(FeedbackKind.WARNING, state.prefs.soundEffects)
            navState.update { it.copy(futureShakeToken = System.nanoTime()) }
            showToast("Future dates unlock each morning.")
            return
        }

        val prevPulse = ScoringEngine.dailyPulse(state.effectiveLogs, dateIso)
        val wasDone = state.logs[dateIso]?.contains(habitId) == true
        val newDone = !wasDone

        viewModelScope.launch {
            repository.setHabitCompleted(dateIso, habitId, newDone)
            val newPulse = if (newDone) prevPulse + 1 else (prevPulse - 1).coerceAtLeast(0)
            when {
                newDone && prevPulse < 5 && newPulse == 5 -> {
                    feedback.play(FeedbackKind.GREEN_DAY, state.prefs.soundEffects)
                    showToast("5 of 8 · Green Day", "Undo") {
                        viewModelScope.launch {
                            repository.setHabitCompleted(dateIso, habitId, false)
                            WidgetUpdater.updateAll(context)
                        }
                    }
                }
                newDone -> feedback.play(FeedbackKind.TAP_ON, state.prefs.soundEffects)
                else -> {
                    feedback.play(FeedbackKind.TAP_OFF, state.prefs.soundEffects)
                    if (!quietUnmark) {
                        val title = CanonicalHabits.byId(habitId).title
                        showToast("Unmarked $title", "Undo") {
                            viewModelScope.launch {
                                repository.setHabitCompleted(dateIso, habitId, true)
                                WidgetUpdater.updateAll(context)
                            }
                        }
                    }
                }
            }
            WidgetUpdater.updateAll(context)
        }
    }

    fun setMonth(monthIndex0: Int) {
        navState.update { it.copy(activeMonthIndex0 = monthIndex0.coerceIn(0, 11), expandedWeekIndex = 1) }
    }

    fun openMonth(monthIndex0: Int) {
        navState.update {
            it.copy(
                tab = AppTab.MONTH,
                activeMonthIndex0 = monthIndex0.coerceIn(0, 11),
                expandedWeekIndex = 1
            )
        }
    }

    fun setMonthSubView(sub: MonthSubView) = navState.update { it.copy(monthSubView = sub) }

    fun toggleWeekExpanded(weekIndex: Int) = navState.update {
        it.copy(expandedWeekIndex = if (it.expandedWeekIndex == weekIndex) null else weekIndex)
    }

    fun setAiMonth(monthIndex0: Int) = navState.update { it.copy(aiMonthIndex0 = monthIndex0.coerceIn(0, 11)) }
    fun setAiFilter(filter: AiFilter) = navState.update { it.copy(aiFilter = filter) }
    fun setAiQuery(query: String) = navState.update { it.copy(aiQuery = query) }

    fun toggleMonthlyAi(year: Int, monthIndex0: Int) {
        val state = uiState.value
        val ym = ScoringEngine.yearMonthKey(year, monthIndex0)
        if (ym > state.todayIso.take(7)) {
            feedback.play(FeedbackKind.WARNING, state.prefs.soundEffects)
            showToast("Cannot log future months.")
            return
        }
        val willBeOn = ym !in state.aiTicks
        viewModelScope.launch {
            repository.setMonthlyAiTick(ym, willBeOn)
            feedback.play(if (willBeOn) FeedbackKind.GREEN_DAY else FeedbackKind.TAP_OFF, state.prefs.soundEffects)
            showToast(
                if (willBeOn) "${ScoringEngine.MONTH_SHORT[monthIndex0]} $year AI set to 100%"
                else "${ScoringEngine.MONTH_SHORT[monthIndex0]} $year AI cleared"
            )
            WidgetUpdater.updateAll(context)
        }
    }

    fun saveAiTool(
        existingId: String?,
        yearMonth: String,
        name: String,
        category: String,
        status: AiToolStatus,
        notes: String
    ) {
        val state = uiState.value
        val prevStatus = existingId?.let { id -> state.aiTools.find { it.id == id }?.status }
        val item = AiToolItem(
            id = existingId ?: UUID.randomUUID().toString(),
            yearMonth = yearMonth,
            name = name.trim(),
            category = category,
            status = status,
            notes = notes.trim(),
            createdAtIso = existingId?.let { id -> state.aiTools.find { it.id == id }?.createdAtIso }
                ?: Instant.now().toString()
        )
        val maxYm = state.todayIso.take(7)
        viewModelScope.launch {
            repository.upsertAiTool(item, autoTickIfArsenal = true, maxYearMonth = maxYm)
            if (status == AiToolStatus.ARSENAL && yearMonth <= maxYm) {
                feedback.play(FeedbackKind.GREEN_DAY, state.prefs.soundEffects)
                showToast("${item.name} kept · AI 100%")
            } else {
                feedback.play(FeedbackKind.TAP_ON, state.prefs.soundEffects)
                if (prevStatus == AiToolStatus.ARSENAL && status != AiToolStatus.ARSENAL) {
                    checkLastArsenalTool(yearMonth, excludingId = item.id)
                } else {
                    showToast("Saved ${item.name}")
                }
            }
            dismissAiEditor()
            WidgetUpdater.updateAll(context)
        }
    }

    fun deleteAiTool(item: AiToolItem) {
        viewModelScope.launch {
            repository.deleteAiTool(item.id)
            dismissAiEditor()
            showToast("Removed ${item.name}", "Undo") {
                viewModelScope.launch {
                    repository.upsertAiTool(item, autoTickIfArsenal = false, maxYearMonth = uiState.value.todayIso.take(7))
                }
            }
            delay(180)
            checkLastArsenalTool(item.yearMonth, excludingId = item.id)
        }
    }

    private fun checkLastArsenalTool(yearMonth: String, excludingId: String) {
        val state = uiState.value
        val stillHasKept = state.aiTools.any { it.id != excludingId && it.yearMonth == yearMonth && it.status == AiToolStatus.ARSENAL }
        if (!stillHasKept && yearMonth in state.aiTicks) {
            showToast("No kept tools left for $yearMonth", "Clear 10%") {
                viewModelScope.launch {
                    repository.setMonthlyAiTick(yearMonth, false)
                    WidgetUpdater.updateAll(context)
                }
            }
        }
    }

    // Sheet / Dialog Controls
    fun openCoaching(habitId: String) = navState.update { it.copy(coachingHabitId = habitId) }
    fun closeCoaching() = navState.update { it.copy(coachingHabitId = null) }
    fun openSettings() = navState.update { it.copy(showSettings = true) }
    fun closeSettings() = navState.update { it.copy(showSettings = false) }
    fun openLegend() = navState.update { it.copy(showLegend = true) }
    fun closeLegend() = navState.update { it.copy(showLegend = false) }
    fun openCommandPalette() = navState.update { it.copy(showCommandPalette = true) }
    fun closeCommandPalette() = navState.update { it.copy(showCommandPalette = false) }
    fun openOnboarding() = navState.update { it.copy(showOnboarding = true, showSettings = false) }
    fun closeOnboarding() {
        navState.update { it.copy(showOnboarding = false) }
        viewModelScope.launch { preferences.setOnboardingCompleted(true) }
    }
    fun openAddAiTool() = navState.update { it.copy(showAddAiTool = true, editingAiToolId = null) }
    fun openEditAiTool(id: String) = navState.update { it.copy(showAddAiTool = true, editingAiToolId = id) }
    fun dismissAiEditor() = navState.update { it.copy(showAddAiTool = false, editingAiToolId = null) }

    // Settings & Preferences
    fun setTheme(mode: ThemeMode) = viewModelScope.launch { preferences.setThemeMode(mode) }
    fun setGraceCutoff(enabled: Boolean) = viewModelScope.launch { preferences.setGraceCutoff2Am(enabled) }
    fun setSoundEffects(enabled: Boolean) = viewModelScope.launch {
        preferences.setSoundEffects(enabled)
        if (enabled) feedback.play(FeedbackKind.TAP_ON, true)
    }
    fun setMatiksShortcut(enabled: Boolean) = viewModelScope.launch { preferences.setMatiksShortcut(enabled) }
    fun setReminderTime(hour: Int, minute: Int) = viewModelScope.launch {
        preferences.setReminderTime(hour, minute)
        NightlyReminderWorker.schedule(context, hour, minute)
        showToast("Reminder set for %02d:%02d".format(hour, minute))
    }

    fun setSimulatedDate(iso: String?) = viewModelScope.launch {
        preferences.setSimulatedTodayIso(iso)
        val effectiveIso = iso ?: resolveTodayIso(uiState.value.prefs.copy(simulatedTodayIso = null))
        val parsed = ScoringEngine.parseIso(effectiveIso)
        navState.update {
            it.copy(
                activeYear = parsed.year,
                selectedDateIso = effectiveIso,
                activeMonthIndex0 = parsed.monthNumber - 1,
                aiMonthIndex0 = parsed.monthNumber - 1,
                expandedWeekIndex = ScoringEngine.weekForDay(parsed.year, parsed.monthNumber - 1, parsed.dayOfMonth).index
            )
        }
        WidgetUpdater.updateAll(context)
        showToast(if (iso == null) "Using live device date" else "Date set to $iso")
    }

    fun applyPreset(preset: DemoPreset) = viewModelScope.launch {
        val targetYear = uiState.value.nav.activeYear
        repository.applyPreset(preset, targetYear)
        val bundle = SeedPresets.build(preset, targetYear)
        bundle.suggestedTodayIso?.let { iso ->
            preferences.setSimulatedTodayIso(iso)
            val parsed = ScoringEngine.parseIso(iso)
            navState.update {
                it.copy(
                    activePreset = preset,
                    activeYear = parsed.year,
                    selectedDateIso = iso,
                    activeMonthIndex0 = parsed.monthNumber - 1,
                    aiMonthIndex0 = parsed.monthNumber - 1,
                    expandedWeekIndex = 1
                )
            }
        } ?: navState.update { it.copy(activePreset = preset) }
        WidgetUpdater.updateAll(context)
        showToast("Loaded ${preset.label}")
    }

    fun resetAllData() = viewModelScope.launch {
        repository.clearAllData()
        navState.update { it.copy(activePreset = DemoPreset.BLANK, showSettings = false) }
        WidgetUpdater.updateAll(context)
        showToast("Cleared all entries")
    }

    suspend fun buildJsonBackup(): String =
        backupManager.exportJson(
            repository.snapshotLogs(),
            repository.snapshotAiTicks(),
            repository.snapshotAiTools()
        )

    suspend fun buildCsvExport(): String = backupManager.exportCsv(repository.snapshotLogs())

    fun importJsonBackup(raw: String) = viewModelScope.launch {
        backupManager.importJson(raw).fold(
            onSuccess = { (logs, ticks, tools) ->
                repository.replaceAllData(logs, ticks, tools)
                navState.update { it.copy(showSettings = false) }
                WidgetUpdater.updateAll(context)
                showToast("Backup restored")
            },
            onFailure = {
                feedback.play(FeedbackKind.WARNING, uiState.value.prefs.soundEffects)
                showToast("Invalid JSON backup file")
            }
        )
    }

    fun openMatiks() {
        runCatching {
            val launch = context.packageManager.getLaunchIntentForPackage("com.matiks.app")
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launch)
            } else {
                val web = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.matiks.in/")).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(web)
            }
        }.onFailure {
            showToast("Matiks shortcut ready")
        }
    }

    fun showToast(message: String, actionLabel: String? = null, action: (() -> Unit)? = null) {
        pendingToastAction = action
        navState.update {
            it.copy(toast = ToastState(message, actionLabel, System.nanoTime()))
        }
        toastJob?.cancel()
        toastJob = viewModelScope.launch {
            delay(if (action != null) 3800L else 2100L)
            navState.update { it.copy(toast = null) }
            pendingToastAction = null
        }
    }

    fun triggerToastAction() {
        val action = pendingToastAction
        pendingToastAction = null
        toastJob?.cancel()
        navState.update { it.copy(toast = null) }
        action?.invoke()
    }
}
