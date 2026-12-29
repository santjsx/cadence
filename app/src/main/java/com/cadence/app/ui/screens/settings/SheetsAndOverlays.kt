package com.cadence.app.ui.screens.settings

import android.app.TimePickerDialog
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cadence.app.core.domain.AiToolItem
import com.cadence.app.core.domain.AiToolStatus
import com.cadence.app.core.domain.CanonicalHabits
import com.cadence.app.core.domain.DemoPreset
import com.cadence.app.core.domain.GradeTone
import com.cadence.app.core.domain.PeriodType
import com.cadence.app.core.domain.ScoringEngine
import com.cadence.app.core.domain.ThemeMode
import com.cadence.app.ui.components.CircleIconButton
import com.cadence.app.ui.components.GroupedCard
import com.cadence.app.ui.components.InstrumentSegmentedControl
import com.cadence.app.ui.components.SectionHeader
import com.cadence.app.ui.components.StatusPill
import com.cadence.app.ui.components.StretchingSwitch
import com.cadence.app.ui.theme.TrackerTheme
import com.cadence.app.ui.viewmodel.TrackerUiState
import kotlin.math.roundToInt

private val AI_CATEGORIES = listOf("Coding", "Research", "Writing", "Design", "Productivity", "Voice")

private fun demoDatesFor(year: Int): List<Pair<String, String>> {
    val febDays = ScoringEngine.daysInMonth(year, 1)
    return listOf(
        ScoringEngine.isoOf(year, 0, 19) to "Jan 19, $year · Week 3",
        ScoringEngine.isoOf(year, 0, 31) to "Jan 31, $year · Month End",
        ScoringEngine.isoOf(year, 0, 5) to "Jan 5, $year · Week 1",
        ScoringEngine.isoOf(year, 1, febDays) to "Feb $febDays, $year · ${if (febDays == 29) "Leap Feb" else "4 Weeks"}",
        ScoringEngine.isoOf(year, 3, 30) to "Apr 30, $year · 2-Day Wk 5",
        ScoringEngine.isoOf(year, 5, 15) to "Jun 15, $year · Mid-Year"
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TrackerSheet(
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    val c = TrackerTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = c.canvas,
        contentColor = c.ink,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .width(38.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(c.inkQuaternary)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 32.dp)
        ) {
            content()
        }
    }
}

@Composable
private fun SheetHeader(title: String, onDismiss: () -> Unit) {
    val c = TrackerTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            fontSize = 21.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.5).sp,
            color = c.ink
        )
        CircleIconButton(
            icon = Icons.Rounded.Close,
            contentDescription = "Close",
            onClick = onDismiss,
            size = 32.dp
        )
    }
}

@Composable
private fun PrimarySheetButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color? = null,
    contentColor: Color? = null
) {
    val c = TrackerTheme.colors
    val bg = containerColor ?: c.ink
    val fg = contentColor ?: if (c.isDark) Color.Black else Color.White
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = fg,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun SecondarySheetButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    textColor: Color? = null
) {
    val c = TrackerTheme.colors
    Box(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(c.surface)
            .border(0.5.dp, c.separator, RoundedCornerShape(13.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = textColor ?: c.ink,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

/**
 * Habit coaching sheet with Week/Month breakdown, streak, and interactive monthly dot calendar.
 */
@Composable
fun CoachingBottomSheet(
    habitId: String,
    uiState: TrackerUiState,
    onToggleDay: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val c = TrackerTheme.colors
    val habit = remember(habitId) { CanonicalHabits.byId(habitId) }
    val selIso = uiState.nav.selectedDateIso
    val parsed = ScoringEngine.parseIso(selIso)
    val year = parsed.year
    val m0 = parsed.monthNumber - 1
    val wk = ScoringEngine.weekForDay(year, m0, parsed.dayOfMonth)
    val logs = uiState.effectiveLogs
    val aiTicks = uiState.effectiveAiTicks

    val wkEval = ScoringEngine.evaluatePeriod(PeriodType.WEEK, year, m0, wk.index, logs, aiTicks, uiState.todayIso)
    val moEval = ScoringEngine.evaluatePeriod(PeriodType.MONTH, year, m0, null, logs, aiTicks, uiState.todayIso)
    val wkStat = wkEval.habitStats.getValue(habit.id)
    val moStat = moEval.habitStats.getValue(habit.id)
    val streak = ScoringEngine.habitStreak(logs, habit.id, uiState.todayIso)
    val maxDay = ScoringEngine.daysInMonth(year, m0)
    val firstDowOffset = ScoringEngine.dayOfWeek(ScoringEngine.isoOf(year, m0, 1)).ordinal // MON=0

    TrackerSheet(onDismiss = onDismiss) {
        SheetHeader(title = habit.title, onDismiss = onDismiss)

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 12.dp)
        ) {
            StatusPill(
                label = "${habit.pillar.displayName} · ${habit.weeklyTarget}/wk",
                tone = GradeTone.MUTED
            )
            StatusPill(
                label = if (habit.isCapped) "Capped 100%" else "Uncapped",
                tone = if (habit.isCapped) GradeTone.TEAL else GradeTone.GREEN
            )
            if (streak > 0) {
                StatusPill(label = "$streak-day streak", tone = GradeTone.AMBER)
            }
        }

        GroupedCard(modifier = Modifier.padding(bottom = 14.dp)) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = habit.coachingNote,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = c.ink,
                    lineHeight = 20.sp
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = habit.coachingDetail,
                    fontSize = 13.sp,
                    color = c.inkSecondary,
                    lineHeight = 18.sp
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GroupedCard(modifier = Modifier.weight(1f)) {
                Column(modifier = Modifier.padding(13.dp)) {
                    Text(
                        text = "WEEK ${wk.index}",
                        style = TrackerTheme.SectionHeader,
                        color = c.inkTertiary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${wkStat.pct.roundToInt()}%",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = c.ink,
                        style = TrackerTheme.tabular(TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold))
                    )
                    Text(
                        text = "${wkStat.ticks} / %.1f".format(wkStat.target),
                        fontSize = 12.sp,
                        color = c.inkSecondary,
                        style = TrackerTheme.MonoMeta
                    )
                }
            }
            GroupedCard(modifier = Modifier.weight(1f)) {
                Column(modifier = Modifier.padding(13.dp)) {
                    Text(
                        text = ScoringEngine.MONTH_NAMES[m0].uppercase(),
                        style = TrackerTheme.SectionHeader,
                        color = c.inkTertiary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${moStat.pct.roundToInt()}%",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = c.ink,
                        style = TrackerTheme.tabular(TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold))
                    )
                    Text(
                        text = "${moStat.ticks} / %.1f".format(moStat.target),
                        fontSize = 12.sp,
                        color = c.inkSecondary,
                        style = TrackerTheme.MonoMeta
                    )
                }
            }
        }

        SectionHeader(
            title = "${ScoringEngine.MONTH_NAMES[m0]} Calendar",
            trailing = "Tap days to toggle"
        )
        GroupedCard(modifier = Modifier.padding(bottom = 16.dp)) {
            Column(modifier = Modifier.padding(12.dp)) {
                val weekdays = listOf("M", "T", "W", "T", "F", "S", "S")
                Row(modifier = Modifier.fillMaxWidth()) {
                    weekdays.forEach { d ->
                        Text(
                            text = d,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = c.inkTertiary
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                val totalCells = firstDowOffset + maxDay
                val rows = (totalCells + 6) / 7
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (r in 0 until rows) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            for (col in 0 until 7) {
                                val cellIdx = r * 7 + col
                                val day = cellIdx - firstDowOffset + 1
                                if (day < 1 || day > maxDay) {
                                    Spacer(modifier = Modifier.weight(1f).height(36.dp))
                                } else {
                                    val iso = ScoringEngine.isoOf(year, m0, day)
                                    val isFuture = iso > uiState.todayIso
                                    val isDone = logs[iso]?.contains(habit.id) == true
                                    val isToday = iso == uiState.todayIso
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                when {
                                                    isDone -> c.green
                                                    isFuture -> c.fillSubtle
                                                    else -> c.fill
                                                }
                                            )
                                            .border(
                                                width = if (isToday) 1.5.dp else 0.5.dp,
                                                color = if (isToday) c.ink else c.separatorSubtle,
                                                shape = RoundedCornerShape(10.dp)
                                            )
                                            .alpha(if (isFuture) 0.42f else 1f)
                                            .clickable(enabled = !isFuture) {
                                                onToggleDay(iso, habit.id)
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "$day",
                                            fontSize = 12.sp,
                                            fontWeight = if (isDone || isToday) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isDone) Color.White else c.ink,
                                            style = TrackerTheme.tabular(TextStyle(fontSize = 12.sp))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        PrimarySheetButton(label = "Done", onClick = onDismiss, modifier = Modifier.fillMaxWidth())
    }
}

/**
 * Settings sheet mirroring v5: theme switcher, live 2x2 & 4x2 widget previews, reminder time,
 * cutoff / sound / Matiks switches, demo date & dataset controls, backups, grade scale, reset.
 */
@Composable
fun SettingsBottomSheet(
    uiState: TrackerUiState,
    onSetTheme: (ThemeMode) -> Unit,
    onSetReminderTime: (Int, Int) -> Unit,
    onSetGraceCutoff: (Boolean) -> Unit,
    onSetSoundEffects: (Boolean) -> Unit,
    onSetMatiksShortcut: (Boolean) -> Unit,
    onSetSimulatedDate: (String) -> Unit,
    onApplyPreset: (DemoPreset) -> Unit,
    onOpenLegend: () -> Unit,
    onOpenOnboarding: () -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    onExportCsv: () -> Unit,
    onResetData: () -> Unit,
    onDismiss: () -> Unit
) {
    val c = TrackerTheme.colors
    val context = LocalContext.current
    val prefs = uiState.prefs
    val todayParsed = ScoringEngine.parseIso(uiState.todayIso)
    val todayYear = todayParsed.year
    val m0 = todayParsed.monthNumber - 1
    val wk = ScoringEngine.weekForDay(todayYear, m0, todayParsed.dayOfMonth)
    val pulse = ScoringEngine.dailyPulse(uiState.effectiveLogs, uiState.todayIso)
    val monthEval = ScoringEngine.evaluatePeriod(PeriodType.MONTH, todayYear, m0, null, uiState.effectiveLogs, uiState.effectiveAiTicks, uiState.todayIso)
    val weekDots = (wk.startDay..wk.endDay).map { d ->
        val iso = ScoringEngine.isoOf(todayYear, m0, d)
        iso <= uiState.todayIso && ScoringEngine.isGreenDay(uiState.effectiveLogs, iso)
    }

    var dateMenuExpanded by remember { mutableStateOf(false) }
    var presetMenuExpanded by remember { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }

    TrackerSheet(onDismiss = onDismiss) {
        SheetHeader(title = "Settings", onDismiss = onDismiss)

        SectionHeader(title = "Appearance")
        GroupedCard(modifier = Modifier.padding(bottom = 14.dp)) {
            Column(modifier = Modifier.padding(12.dp)) {
                val modes = listOf(ThemeMode.LIGHT, ThemeMode.DARK, ThemeMode.SYSTEM)
                val labels = listOf("Warm Paper", "OLED Black", "System")
                InstrumentSegmentedControl(
                    options = labels,
                    selectedIndex = modes.indexOf(prefs.themeMode).coerceAtLeast(0),
                    onSelected = { onSetTheme(modes[it]) }
                )
            }
        }

        SectionHeader(title = "Home Screen Widgets Preview")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 2x2 Small Pulse Preview
            Column(
                modifier = Modifier
                    .weight(0.42f)
                    .height(106.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(if (pulse >= 5) Color(0xFF0E1D13) else Color(0xFF141416))
                    .border(0.5.dp, c.separator, RoundedCornerShape(20.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${ScoringEngine.MONTH_SHORT[m0]} ${todayParsed.dayOfMonth}".uppercase(),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF9A9AA2)
                )
                Column {
                    Text(
                        text = "$pulse / 8",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (pulse >= 5) Color(0xFF34D960) else Color(0xFFF5F5F7),
                        style = TrackerTheme.tabular(TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold))
                    )
                    Text(
                        text = if (pulse >= 5) "Green Day" else "${5 - pulse} left",
                        fontSize = 11.sp,
                        color = Color(0xFFB5B5BD)
                    )
                }
            }
            // 4x2 Medium Week Preview
            Column(
                modifier = Modifier
                    .weight(0.58f)
                    .height(106.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF141416))
                    .border(0.5.dp, c.separator, RoundedCornerShape(20.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "WEEK ${wk.index} · ${ScoringEngine.MONTH_SHORT[m0].uppercase()} ${todayParsed.dayOfMonth}",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF9A9AA2),
                        maxLines = 1
                    )
                    Text(
                        text = "${monthEval.totalScore.roundToInt()}%",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF34D960)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    weekDots.forEach { isG ->
                        Box(
                            modifier = Modifier
                                .size(15.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(if (isG) Color(0xFF30D158) else Color(0xFF28282E))
                        )
                    }
                }
                Text(
                    text = "$pulse/8 today · Glance Ready",
                    fontSize = 11.sp,
                    color = Color(0xFFB5B5BD)
                )
            }
        }

        SectionHeader(title = "Preferences")
        GroupedCard(modifier = Modifier.padding(bottom = 14.dp)) {
            SettingsRow(
                title = "Nightly Reminder",
                subtitle = "Daily local nudge via WorkManager",
                onClick = {
                    TimePickerDialog(
                        context,
                        { _, h, m -> onSetReminderTime(h, m) },
                        prefs.reminderHour,
                        prefs.reminderMinute,
                        true
                    ).show()
                },
                trailing = {
                    StatusPill(label = prefs.reminderFormatted, tone = GradeTone.INDIGO)
                }
            )
            HorizontalDivider(thickness = 0.5.dp, color = c.separatorSubtle, modifier = Modifier.padding(horizontal = 14.dp))
            SettingsRow(
                title = "02:00 AM Grace Cutoff",
                subtitle = "Late check-ins count toward yesterday",
                trailing = {
                    StretchingSwitch(checked = prefs.graceCutoff2Am, onCheckedChange = onSetGraceCutoff)
                }
            )
            HorizontalDivider(thickness = 0.5.dp, color = c.separatorSubtle, modifier = Modifier.padding(horizontal = 14.dp))
            SettingsRow(
                title = "Sound FX & Haptics",
                subtitle = "Subtle tones on check-in & Green Day",
                trailing = {
                    StretchingSwitch(checked = prefs.soundEffects, onCheckedChange = onSetSoundEffects)
                }
            )
            HorizontalDivider(thickness = 0.5.dp, color = c.separatorSubtle, modifier = Modifier.padding(horizontal = 14.dp))
            SettingsRow(
                title = "Matiks Shortcut",
                subtitle = "Show quick link on Attention habit",
                trailing = {
                    StretchingSwitch(checked = prefs.matiksShortcut, onCheckedChange = onSetMatiksShortcut)
                }
            )
        }

        SectionHeader(title = "Simulation Controls")
        GroupedCard(modifier = Modifier.padding(bottom = 14.dp)) {
            Box {
                SettingsRow(
                    title = "Simulated Date",
                    subtitle = demoDatesFor(uiState.nav.activeYear).find { it.first == uiState.todayIso }?.second ?: uiState.todayIso,
                    onClick = { dateMenuExpanded = true },
                    trailing = {
                        StatusPill(label = uiState.todayIso, tone = GradeTone.TEAL)
                    }
                )
                DropdownMenu(
                    expanded = dateMenuExpanded,
                    onDismissRequest = { dateMenuExpanded = false }
                ) {
                    demoDatesFor(uiState.nav.activeYear).forEach { (iso, label) ->
                        DropdownMenuItem(
                            text = { Text(label) },
                            onClick = {
                                dateMenuExpanded = false
                                onSetSimulatedDate(iso)
                            }
                        )
                    }
                }
            }
            HorizontalDivider(thickness = 0.5.dp, color = c.separatorSubtle, modifier = Modifier.padding(horizontal = 14.dp))
            Box {
                SettingsRow(
                    title = "Dataset Preset",
                    subtitle = "Load a test scenario instantly",
                    onClick = { presetMenuExpanded = true },
                    trailing = {
                        StatusPill(label = uiState.nav.activePreset.label, tone = GradeTone.AMBER)
                    }
                )
                DropdownMenu(
                    expanded = presetMenuExpanded,
                    onDismissRequest = { presetMenuExpanded = false }
                ) {
                    DemoPreset.entries.forEach { preset ->
                        DropdownMenuItem(
                            text = { Text(preset.label) },
                            onClick = {
                                presetMenuExpanded = false
                                onApplyPreset(preset)
                            }
                        )
                    }
                }
            }
        }

        SectionHeader(title = "Data & Reference")
        GroupedCard(modifier = Modifier.padding(bottom = 14.dp)) {
            SettingsRow(title = "Grade Scale & Rules", subtitle = "8-state pace-adjusted priority table", onClick = onOpenLegend)
            HorizontalDivider(thickness = 0.5.dp, color = c.separatorSubtle, modifier = Modifier.padding(horizontal = 14.dp))
            SettingsRow(title = "Replay Interactive Tour", subtitle = "3-slide onboarding walkthrough", onClick = onOpenOnboarding)
            HorizontalDivider(thickness = 0.5.dp, color = c.separatorSubtle, modifier = Modifier.padding(horizontal = 14.dp))
            SettingsRow(title = "Export JSON Backup", subtitle = "Logs, AI ticks & Arsenal tools", onClick = onExportJson)
            HorizontalDivider(thickness = 0.5.dp, color = c.separatorSubtle, modifier = Modifier.padding(horizontal = 14.dp))
            SettingsRow(title = "Import JSON Backup", subtitle = "Restore from a saved backup", onClick = onImportJson)
            HorizontalDivider(thickness = 0.5.dp, color = c.separatorSubtle, modifier = Modifier.padding(horizontal = 14.dp))
            SettingsRow(title = "Export CSV", subtitle = "Daily habit matrix spreadsheet", onClick = onExportCsv)
        }

        AnimatedVisibility(visible = confirmReset) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SecondarySheetButton(
                    label = "Cancel",
                    onClick = { confirmReset = false },
                    modifier = Modifier.weight(1f)
                )
                PrimarySheetButton(
                    label = "Confirm Erase",
                    onClick = {
                        confirmReset = false
                        onResetData()
                    },
                    containerColor = c.red,
                    contentColor = Color.White,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        if (!confirmReset) {
            SecondarySheetButton(
                label = "Reset All Data",
                onClick = { confirmReset = true },
                textColor = c.red,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun SettingsRow(
    title: String,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    val c = TrackerTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(text = title, fontSize = 14.5.sp, fontWeight = FontWeight.Medium, color = c.ink)
            if (subtitle != null) {
                Text(text = subtitle, fontSize = 12.sp, color = c.inkTertiary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        trailing?.invoke()
    }
}

/**
 * 8-state priority-ordered Grade Scale sheet matching v5 verbatim.
 */
@Composable
fun GradeLegendSheet(onDismiss: () -> Unit) {
    val c = TrackerTheme.colors
    val rules = remember {
        listOf(
            Triple("Not Started", "Start > Today", GradeTone.MUTED),
            Triple("Missed Week", "Ended & 0 daily ticks", GradeTone.RED),
            Triple("Superhuman", "≥ 150% rounded", GradeTone.INDIGO),
            Triple("Overachiever", "101–149%", GradeTone.GREEN),
            Triple("Target Achieved", "100% rounded", GradeTone.GREEN),
            Triple("Strong", "75–99%", GradeTone.TEAL),
            Triple("On Track", "< 75% & ≥ 0.5× pace", GradeTone.AMBER),
            Triple("Work Hard", "< 75% & < 0.5× pace", GradeTone.RED)
        )
    }
    TrackerSheet(onDismiss = onDismiss) {
        SheetHeader(title = "Grade Scale", onDismiss = onDismiss)
        Text(
            text = "Priority-ordered rules. Neglected pillars still show red alerts during Superhuman months.",
            fontSize = 13.sp,
            color = c.inkSecondary,
            lineHeight = 18.sp,
            modifier = Modifier.padding(bottom = 14.dp)
        )
        GroupedCard(modifier = Modifier.padding(bottom = 16.dp)) {
            rules.forEachIndexed { idx, (label, rule, tone) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(label = label, tone = tone)
                    Text(
                        text = rule,
                        fontSize = 12.5.sp,
                        color = c.inkSecondary,
                        style = TrackerTheme.tabular(TextStyle(fontSize = 12.5.sp))
                    )
                }
                if (idx < rules.lastIndex) {
                    HorizontalDivider(thickness = 0.5.dp, color = c.separatorSubtle, modifier = Modifier.padding(horizontal = 14.dp))
                }
            }
        }
        PrimarySheetButton(label = "Done", onClick = onDismiss, modifier = Modifier.fillMaxWidth())
    }
}

/**
 * Add / Edit AI tool modal sheet.
 */
@Composable
fun AiToolEditorSheet(
    existingTool: AiToolItem?,
    defaultYear: Int,
    defaultMonthIndex0: Int,
    onSave: (id: String?, yearMonth: String, name: String, category: String, status: AiToolStatus, notes: String) -> Unit,
    onDelete: (AiToolItem) -> Unit,
    onDismiss: () -> Unit
) {
    val c = TrackerTheme.colors
    var name by remember(existingTool) { mutableStateOf(existingTool?.name ?: "") }
    var category by remember(existingTool) { mutableStateOf(existingTool?.category ?: AI_CATEGORIES.first()) }
    var status by remember(existingTool) { mutableStateOf(existingTool?.status ?: AiToolStatus.EXPLORED) }
    var notes by remember(existingTool) { mutableStateOf(existingTool?.notes ?: "") }
    var categoryMenu by remember { mutableStateOf(false) }
    val yearMonth = existingTool?.yearMonth ?: ScoringEngine.yearMonthKey(defaultYear, defaultMonthIndex0)

    TrackerSheet(onDismiss = onDismiss) {
        SheetHeader(title = if (existingTool == null) "Log AI Tool" else "Edit AI Tool", onDismiss = onDismiss)

        SectionHeader(title = "Tool Name", trailing = yearMonth)
        GroupedCard(modifier = Modifier.padding(bottom = 12.dp)) {
            BasicTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                textStyle = TextStyle(color = c.ink, fontSize = 15.sp, fontWeight = FontWeight.Medium),
                cursorBrush = SolidColor(c.ink),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                decorationBox = { inner ->
                    if (name.isEmpty()) Text("e.g. Cursor, NotebookLM…", color = c.inkTertiary, fontSize = 15.sp)
                    inner()
                }
            )
        }

        SectionHeader(title = "Category")
        GroupedCard(modifier = Modifier.padding(bottom = 12.dp)) {
            Box {
                SettingsRow(
                    title = category,
                    subtitle = "Tap to change category",
                    onClick = { categoryMenu = true },
                    trailing = { StatusPill(label = "Change", tone = GradeTone.MUTED) }
                )
                DropdownMenu(expanded = categoryMenu, onDismissRequest = { categoryMenu = false }) {
                    AI_CATEGORIES.forEach { cat ->
                        DropdownMenuItem(
                            text = { Text(cat) },
                            onClick = {
                                category = cat
                                categoryMenu = false
                            }
                        )
                    }
                }
            }
        }

        SectionHeader(title = "Status", trailing = "Kept auto-ticks 10%")
        GroupedCard(modifier = Modifier.padding(bottom = 12.dp)) {
            Column(modifier = Modifier.padding(10.dp)) {
                val statuses = listOf(AiToolStatus.EXPLORED, AiToolStatus.TESTING, AiToolStatus.ARSENAL)
                InstrumentSegmentedControl(
                    options = statuses.map { it.label },
                    selectedIndex = statuses.indexOf(status),
                    onSelected = { status = statuses[it] }
                )
            }
        }

        SectionHeader(title = "Notes")
        GroupedCard(modifier = Modifier.padding(bottom = 16.dp)) {
            BasicTextField(
                value = notes,
                onValueChange = { notes = it },
                minLines = 3,
                textStyle = TextStyle(color = c.ink, fontSize = 14.sp, lineHeight = 20.sp),
                cursorBrush = SolidColor(c.ink),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                decorationBox = { inner ->
                    if (notes.isEmpty()) Text("What workflow did it speed up?", color = c.inkTertiary, fontSize = 14.sp)
                    inner()
                }
            )
        }

        PrimarySheetButton(
            label = if (existingTool == null) "Save Tool" else "Save Changes",
            onClick = {
                if (name.isNotBlank()) {
                    onSave(existingTool?.id, yearMonth, name, category, status, notes)
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .alpha(if (name.isNotBlank()) 1f else 0.45f)
        )

        if (existingTool != null) {
            Spacer(Modifier.height(10.dp))
            SecondarySheetButton(
                label = "Remove Tool",
                onClick = { onDelete(existingTool) },
                textColor = c.red,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

data class QuickCommand(
    val label: String,
    val shortcut: String,
    val action: () -> Unit
)

/**
 * Filterable quick-jump command palette mirroring v5's ⌘K menu.
 */
@Composable
fun CommandPaletteSheet(
    commands: List<QuickCommand>,
    onDismiss: () -> Unit
) {
    val c = TrackerTheme.colors
    var query by remember { mutableStateOf("") }
    val filtered = remember(query, commands) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) commands else commands.filter { it.label.lowercase().contains(q) }
    }

    TrackerSheet(onDismiss = onDismiss) {
        SheetHeader(title = "Quick Jump", onDismiss = onDismiss)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(c.surface)
                .border(0.5.dp, c.separator, RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Rounded.Search, contentDescription = null, tint = c.inkTertiary, modifier = Modifier.size(18.dp))
            BasicTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                textStyle = TextStyle(color = c.ink, fontSize = 14.5.sp),
                cursorBrush = SolidColor(c.ink),
                modifier = Modifier.weight(1f),
                decorationBox = { inner ->
                    if (query.isEmpty()) Text("Type a view or action…", color = c.inkTertiary, fontSize = 14.5.sp)
                    inner()
                }
            )
        }

        GroupedCard(modifier = Modifier.heightIn(max = 360.dp)) {
            if (filtered.isEmpty()) {
                Text(
                    text = "No matching commands.",
                    color = c.inkTertiary,
                    fontSize = 13.5.sp,
                    modifier = Modifier.padding(18.dp)
                )
            } else {
                filtered.forEachIndexed { idx, cmd ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onDismiss()
                                cmd.action()
                            }
                            .padding(horizontal = 14.dp, vertical = 13.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = cmd.label, color = c.ink, fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(c.fillSubtle)
                                .border(0.5.dp, c.separatorSubtle, RoundedCornerShape(7.dp))
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = cmd.shortcut,
                                color = c.inkTertiary,
                                fontSize = 11.sp,
                                style = TrackerTheme.MonoMeta
                            )
                        }
                    }
                    if (idx < filtered.lastIndex) {
                        HorizontalDivider(thickness = 0.5.dp, color = c.separatorSubtle, modifier = Modifier.padding(horizontal = 14.dp))
                    }
                }
            }
        }
    }
}
