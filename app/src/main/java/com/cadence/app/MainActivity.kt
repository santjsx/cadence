package com.cadence.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cadence.app.core.domain.ScoringEngine
import com.cadence.app.core.domain.ThemeMode
import com.cadence.app.ui.components.FloatingGlassTabBar
import com.cadence.app.ui.components.UndoToastPill
import com.cadence.app.ui.navigation.AppTab
import com.cadence.app.ui.navigation.MonthSubView
import com.cadence.app.ui.screens.ai.AiArsenalScreen
import com.cadence.app.ui.screens.month.MonthScreen
import com.cadence.app.ui.screens.onboarding.OnboardingOverlay
import com.cadence.app.ui.screens.settings.AiToolEditorSheet
import com.cadence.app.ui.screens.settings.CoachingBottomSheet
import com.cadence.app.ui.screens.settings.CommandPaletteSheet
import com.cadence.app.ui.screens.settings.GradeLegendSheet
import com.cadence.app.ui.screens.settings.QuickCommand
import com.cadence.app.ui.screens.settings.SettingsBottomSheet
import com.cadence.app.ui.screens.today.TodayScreen
import com.cadence.app.ui.screens.year.YearScreen
import com.cadence.app.ui.theme.CadenceTheme
import com.cadence.app.ui.theme.TrackerTheme
import com.cadence.app.ui.viewmodel.TrackerViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CadenceRoot()
        }
    }
}

@Composable
private fun CadenceRoot(viewModel: TrackerViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val view = LocalView.current

    val isDark = when (uiState.prefs.themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    SideEffect {
        val activity = view.context as? ComponentActivity ?: return@SideEffect
        WindowCompat.getInsetsController(activity.window, view).apply {
            isAppearanceLightStatusBars = !isDark
            isAppearanceLightNavigationBars = !isDark
        }
    }

    // Request notification permission on Android 13+ once
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { /* handled gracefully */ }
    )
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Storage Access Framework launchers for JSON backup & CSV export
    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val payload = viewModel.buildJsonBackup()
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        view.context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(payload.toByteArray(Charsets.UTF_8))
                        }
                    }.isSuccess
                }
                viewModel.showToast(if (ok) "JSON backup exported" else "Export failed")
            }
        }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val raw = withContext(Dispatchers.IO) {
                    runCatching {
                        view.context.contentResolver.openInputStream(uri)?.use { input ->
                            input.readBytes().toString(Charsets.UTF_8)
                        }
                    }.getOrNull()
                }
                if (raw != null) viewModel.importJsonBackup(raw)
                else viewModel.showToast("Could not read file")
            }
        }
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val csv = viewModel.buildCsvExport()
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        view.context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(csv.toByteArray(Charsets.UTF_8))
                        }
                    }.isSuccess
                }
                viewModel.showToast(if (ok) "CSV exported" else "Export failed")
            }
        }
    }

    CadenceTheme(themeMode = uiState.prefs.themeMode) {
        val c = TrackerTheme.colors
        val todayListState = rememberLazyListState()
        val monthListState = rememberLazyListState()
        val yearListState = rememberLazyListState()
        val aiListState = rememberLazyListState()

        val activeListState = when (uiState.nav.tab) {
            AppTab.TODAY -> todayListState
            AppTab.MONTH -> monthListState
            AppTab.YEAR -> yearListState
            AppTab.AI -> aiListState
        }

        // Continuous scroll-linked progress (0f..1f) for frosted inline header
        val headerAlpha by remember(activeListState) {
            derivedStateOf {
                if (activeListState.firstVisibleItemIndex > 0) 1f
                else (activeListState.firstVisibleItemScrollOffset / 90f).coerceIn(0f, 1f)
            }
        }

        val inlineHeaderTitle = when (uiState.nav.tab) {
            AppTab.TODAY -> {
                val p = ScoringEngine.parseIso(uiState.nav.selectedDateIso)
                "${ScoringEngine.MONTH_SHORT[p.monthNumber - 1]} ${p.dayOfMonth}"
            }
            AppTab.MONTH -> "${ScoringEngine.MONTH_NAMES[uiState.nav.activeMonthIndex0]} ${uiState.nav.activeYear}"
            AppTab.YEAR -> "${uiState.nav.activeYear}"
            AppTab.AI -> "AI Arsenal"
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(c.canvas)
        ) {
            // 4-tab AnimatedContent switcher
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                AnimatedContent(
                    targetState = uiState.nav.tab,
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                    label = "tabSwitch"
                ) { tab ->
                    when (tab) {
                        AppTab.TODAY -> TodayScreen(
                            uiState = uiState,
                            listState = todayListState,
                            onSelectDate = viewModel::selectDate,
                            onJumpToday = viewModel::jumpToToday,
                            onToggleHabit = { iso, id -> viewModel.toggleHabit(iso, id) },
                            onOpenCoaching = viewModel::openCoaching,
                            onOpenSettings = viewModel::openSettings,
                            onOpenCommandPalette = viewModel::openCommandPalette,
                            onOpenAiTab = { viewModel.selectTab(AppTab.AI) },
                            onOpenMatiks = viewModel::openMatiks
                        )

                        AppTab.MONTH -> MonthScreen(
                            uiState = uiState,
                            listState = monthListState,
                            onChangeMonth = viewModel::setMonth,
                            onSelectSubView = viewModel::setMonthSubView,
                            onToggleMatrixCell = { iso, id -> viewModel.toggleHabit(iso, id, quietUnmark = true) },
                            onToggleWeekExpanded = viewModel::toggleWeekExpanded
                        )

                        AppTab.YEAR -> YearScreen(
                            uiState = uiState,
                            listState = yearListState,
                            onOpenMonth = viewModel::openMonth,
                            onChangeYear = viewModel::setYear,
                            onOpenLegend = viewModel::openLegend
                        )

                        AppTab.AI -> AiArsenalScreen(
                            uiState = uiState,
                            listState = aiListState,
                            onChangeMonth = viewModel::setAiMonth,
                            onToggleMilestone = { y, m -> viewModel.toggleMonthlyAi(y, m) },
                            onFilterChange = viewModel::setAiFilter,
                            onQueryChange = viewModel::setAiQuery,
                            onOpenAdd = viewModel::openAddAiTool,
                            onEditTool = viewModel::openEditAiTool
                        )
                    }
                }
            }

            // Continuous scroll-linked frosted inline header matching v5 .nav-bar
            if (headerAlpha > 0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(headerAlpha)
                        .background(c.glassHeader)
                        .statusBarsPadding()
                        .border(0.5.dp, c.glassBorder)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = inlineHeaderTitle,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = c.ink,
                        letterSpacing = (-0.3).sp
                    )
                }
            }

            // Floating Undo / Action toast pill positioned above the glass tab bar
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 84.dp)
            ) {
                AnimatedVisibility(
                    visible = uiState.nav.toast != null,
                    enter = slideInVertically(tween(220)) { it / 2 } + fadeIn(tween(180)),
                    exit = slideOutVertically(tween(140)) { it / 2 } + fadeOut(tween(120))
                ) {
                    uiState.nav.toast?.let { toast ->
                        UndoToastPill(
                            message = toast.message,
                            actionLabel = toast.actionLabel,
                            onAction = viewModel::triggerToastAction
                        )
                    }
                }
            }

            // Floating Liquid-Glass 4-Tab Bar (tapping active tab scrolls smoothly to top)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 14.dp)
            ) {
                FloatingGlassTabBar(
                    selectedTab = uiState.nav.tab,
                    onSelect = { tab ->
                        if (tab == uiState.nav.tab) {
                            scope.launch { activeListState.animateScrollToItem(0) }
                        } else {
                            viewModel.selectTab(tab)
                        }
                    }
                )
            }

            // Modal Bottom Sheets
            uiState.nav.coachingHabitId?.let { habitId ->
                CoachingBottomSheet(
                    habitId = habitId,
                    uiState = uiState,
                    onToggleDay = { iso, id -> viewModel.toggleHabit(iso, id, quietUnmark = true) },
                    onDismiss = viewModel::closeCoaching
                )
            }

            if (uiState.nav.showSettings) {
                SettingsBottomSheet(
                    uiState = uiState,
                    onSetTheme = viewModel::setTheme,
                    onSetReminderTime = viewModel::setReminderTime,
                    onSetGraceCutoff = viewModel::setGraceCutoff,
                    onSetSoundEffects = viewModel::setSoundEffects,
                    onSetMatiksShortcut = viewModel::setMatiksShortcut,
                    onSetSimulatedDate = viewModel::setSimulatedDate,
                    onApplyPreset = viewModel::applyPreset,
                    onOpenLegend = {
                        viewModel.closeSettings()
                        viewModel.openLegend()
                    },
                    onOpenOnboarding = viewModel::openOnboarding,
                    onExportJson = { exportJsonLauncher.launch("cadence-backup.json") },
                    onImportJson = { importJsonLauncher.launch(arrayOf("application/json", "*/*")) },
                    onExportCsv = { exportCsvLauncher.launch("cadence-logs.csv") },
                    onResetData = viewModel::resetAllData,
                    onDismiss = viewModel::closeSettings
                )
            }

            if (uiState.nav.showLegend) {
                GradeLegendSheet(onDismiss = viewModel::closeLegend)
            }

            if (uiState.nav.showAddAiTool) {
                val editing = uiState.nav.editingAiToolId?.let { id ->
                    uiState.aiTools.find { it.id == id }
                }
                AiToolEditorSheet(
                    existingTool = editing,
                    defaultYear = uiState.nav.activeYear,
                    defaultMonthIndex0 = uiState.nav.aiMonthIndex0,
                    onSave = viewModel::saveAiTool,
                    onDelete = viewModel::deleteAiTool,
                    onDismiss = viewModel::dismissAiEditor
                )
            }

            if (uiState.nav.showCommandPalette) {
                val commands = remember(isDark) {
                    listOf(
                        QuickCommand("Go to Today", "T") { viewModel.jumpToToday() },
                        QuickCommand("Open Month View", "2") { viewModel.selectTab(AppTab.MONTH) },
                        QuickCommand("Open Month Pace Curve", "P") {
                            viewModel.selectTab(AppTab.MONTH)
                            viewModel.setMonthSubView(MonthSubView.PACE)
                        },
                        QuickCommand("Open Year View", "3") { viewModel.selectTab(AppTab.YEAR) },
                        QuickCommand("Open AI Arsenal", "4") { viewModel.selectTab(AppTab.AI) },
                        QuickCommand("Log New AI Tool", "N") {
                            viewModel.selectTab(AppTab.AI)
                            viewModel.openAddAiTool()
                        },
                        QuickCommand(
                            if (isDark) "Switch to Warm Paper Theme" else "Switch to OLED Black Theme",
                            "D"
                        ) { viewModel.setTheme(if (isDark) ThemeMode.LIGHT else ThemeMode.DARK) },
                        QuickCommand("Open Grade Scale", "G") { viewModel.openLegend() },
                        QuickCommand("Open Settings", ",") { viewModel.openSettings() },
                        QuickCommand("Export JSON Backup", "E") {
                            exportJsonLauncher.launch("cadence-backup.json")
                        }
                    )
                }
                CommandPaletteSheet(
                    commands = commands,
                    onDismiss = viewModel::closeCommandPalette
                )
            }

            // 3-slide interactive onboarding overlay
            if (uiState.nav.showOnboarding) {
                OnboardingOverlay(
                    reminderFormatted = uiState.prefs.reminderFormatted,
                    reminderHour = uiState.prefs.reminderHour,
                    reminderMinute = uiState.prefs.reminderMinute,
                    soundEffects = uiState.prefs.soundEffects,
                    onSetReminderTime = viewModel::setReminderTime,
                    onSetSoundEffects = viewModel::setSoundEffects,
                    onFinish = viewModel::closeOnboarding
                )
            }
        }
    }
}
