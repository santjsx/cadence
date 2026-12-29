package com.tracker2027.ui.screens.today

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tracker2027.core.domain.CanonicalHabits
import com.tracker2027.core.domain.GradeTone
import com.tracker2027.core.domain.HabitDefinition
import com.tracker2027.core.domain.PeriodType
import com.tracker2027.core.domain.Pillar
import com.tracker2027.core.domain.ScoringEngine
import com.tracker2027.core.domain.TRACKER_YEAR
import com.tracker2027.ui.components.ActivityPulseRing
import com.tracker2027.ui.components.AnimatedCheckCircle
import com.tracker2027.ui.components.CircleIconButton
import com.tracker2027.ui.components.GroupedCard
import com.tracker2027.ui.components.SectionHeader
import com.tracker2027.ui.components.StatusPill
import com.tracker2027.ui.theme.TrackerTheme
import com.tracker2027.ui.viewmodel.TrackerUiState
import kotlin.math.roundToInt

@Composable
fun TodayScreen(
    uiState: TrackerUiState,
    listState: LazyListState,
    onSelectDate: (String) -> Unit,
    onJumpToday: () -> Unit,
    onToggleHabit: (String, String) -> Unit,
    onOpenCoaching: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCommandPalette: () -> Unit,
    onOpenAiTab: () -> Unit,
    onOpenMatiks: () -> Unit
) {
    val c = TrackerTheme.colors
    val selIso = uiState.nav.selectedDateIso
    val parsed = ScoringEngine.parseIso(selIso)
    val monthIdx = parsed.monthNumber - 1
    val day = parsed.dayOfMonth
    val wk = ScoringEngine.weekForDay(monthIdx, day)
    val isToday = selIso == uiState.todayIso
    val logs = uiState.effectiveLogs
    val aiTicks = uiState.effectiveAiTicks

    val pulse = ScoringEngine.dailyPulse(logs, selIso)
    val isGreenDay = pulse >= 5
    val streak = ScoringEngine.greenDayStreak(logs, uiState.todayIso)
    val monthEval = ScoringEngine.evaluatePeriod(PeriodType.MONTH, monthIdx, null, logs, aiTicks, uiState.todayIso)
    val weekEval = ScoringEngine.evaluatePeriod(PeriodType.WEEK, monthIdx, wk.index, logs, aiTicks, uiState.todayIso)
    val aiDone = ScoringEngine.yearMonthKey(monthIdx) in aiTicks

    // Horizontal shake feedback when tapping locked future date
    val shakeOffset = remember { Animatable(0f) }
    LaunchedEffect(uiState.nav.futureShakeToken) {
        if (uiState.nav.futureShakeToken != 0L) {
            listOf(-12f, 12f, -8f, 8f, -4f, 0f).forEach { target ->
                shakeOffset.animateTo(target, tween(38))
            }
        }
    }

    val dowName = ScoringEngine.dayOfWeek(selIso).name.lowercase().replaceFirstChar { it.uppercase() }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .background(c.canvas),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp)
    ) {
        // Large Title Editorial Header
        item(key = "header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${dowName.take(3).uppercase()}, ${ScoringEngine.MONTH_SHORT[monthIdx].uppercase()} $day · WEEK ${wk.index}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.5.sp,
                        color = c.inkTertiary
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (isToday) "Today" else "${ScoringEngine.MONTH_SHORT[monthIdx]} $day",
                        style = TrackerTheme.LargeTitle,
                        color = c.ink
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isToday) {
                            Text(
                                text = "${ScoringEngine.MONTH_NAMES[monthIdx]} $TRACKER_YEAR",
                                fontSize = 13.sp,
                                color = c.inkSecondary
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(c.greenSoft)
                                    .clickable { onJumpToday() }
                                    .padding(horizontal = 9.dp, vertical = 2.dp)
                            ) {
                                Text("Return to Today", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = c.greenInk)
                            }
                        }
                        if (streak > 0) {
                            Text(
                                text = "· ${streak}-day streak",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = c.greenInk,
                                style = TrackerTheme.tabular(TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold))
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CircleIconButton(
                        icon = Icons.Rounded.Search,
                        contentDescription = "Quick jump",
                        onClick = onOpenCommandPalette
                    )
                    CircleIconButton(
                        icon = Icons.Rounded.Settings,
                        contentDescription = "Settings",
                        onClick = onOpenSettings
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
        }

        // 7-Day Horizontal Strip (Recessed Track + Lifted Cap)
        item(key = "week_strip") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
                    .clip(RoundedCornerShape(17.dp))
                    .background(c.fillSubtle)
                    .border(0.5.dp, c.separatorSubtle, RoundedCornerShape(17.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                for (d in wk.startDay..wk.endDay) {
                    val iso = ScoringEngine.isoOf(TRACKER_YEAR, monthIdx, d)
                    val isFuture = iso > uiState.todayIso
                    val selected = iso == selIso
                    val p = ScoringEngine.dailyPulse(logs, iso)
                    val dowChar = ScoringEngine.dayOfWeek(iso).name.first().toString()

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .alpha(if (isFuture) 0.36f else 1f)
                            .then(
                                if (selected && !c.isDark) Modifier.shadow(2.dp, RoundedCornerShape(13.dp))
                                else Modifier
                            )
                            .clip(RoundedCornerShape(13.dp))
                            .background(if (selected) c.surfaceElevated else Color.Transparent)
                            .clickable { onSelectDate(iso) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = dowChar,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (selected) c.inkSecondary else c.inkTertiary
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = d.toString(),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = c.ink,
                            style = TrackerTheme.tabular(TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold))
                        )
                        Spacer(Modifier.height(3.dp))
                        if (isFuture) {
                            Box(
                                modifier = Modifier
                                    .width(7.dp)
                                    .height(1.5.dp)
                                    .clip(CircleShape)
                                    .background(c.inkTertiary)
                            )
                        } else {
                            val dotColor = when {
                                p >= 5 -> c.green
                                p > 0 -> c.inkSecondary
                                else -> c.inkQuaternary
                            }
                            Box(
                                modifier = Modifier
                                    .size(if (p >= 5) 6.dp else 5.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        // Activity Ring Hero Card
        item(key = "pulse_hero") {
            val wDelta = weekEval.totalScore - weekEval.expectedPace
            GroupedCard(
                borderColor = if (isGreenDay) c.greenLine else c.separator
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    ActivityPulseRing(pulse = pulse)
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isGreenDay) "Green Day" else "Daily Pulse",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = c.ink,
                                letterSpacing = (-0.3).sp
                            )
                            StatusPill(
                                label = if (isGreenDay) "5+ Done" else "${5 - pulse} left",
                                tone = if (isGreenDay) GradeTone.GREEN else GradeTone.MUTED
                            )
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = if (isGreenDay) {
                                "${ScoringEngine.formatSignedDelta(wDelta)} vs Wk ${wk.index} pace (${weekEval.expectedPace.roundToInt()}%)"
                            } else {
                                "${5 - pulse} more to turn ${ScoringEngine.MONTH_SHORT[monthIdx]} $day green."
                            },
                            fontSize = 12.sp,
                            color = c.inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = TrackerTheme.tabular(TextStyle(fontSize = 12.sp))
                        )
                        Spacer(Modifier.height(10.dp))
                        HorizontalDivider(thickness = 0.5.dp, color = c.separatorSubtle)
                        Spacer(Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ScoringEngine.MONTH_SHORT[monthIdx], fontSize = 12.sp, color = c.inkTertiary)
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Box(Modifier.size(6.dp).clip(CircleShape).background(c.colorFor(monthEval.grade.tone)))
                                    Text(
                                        "${monthEval.totalScore.roundToInt()}%",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = c.ink,
                                        style = TrackerTheme.tabular(TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold))
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Week ${wk.index}", fontSize = 12.sp, color = c.inkTertiary)
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Box(Modifier.size(6.dp).clip(CircleShape).background(c.colorFor(weekEval.grade.tone)))
                                    Text(
                                        "${weekEval.totalScore.roundToInt()}%",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = c.ink,
                                        style = TrackerTheme.tabular(TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold))
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Grouped Pillar Cards (Mind, Body, Career)
        Pillar.dailyPillars.forEach { pillar ->
            val habits = CanonicalHabits.byPillar(pillar)
            val doneCount = habits.count { logs[selIso]?.contains(it.id) == true }

            item(key = "pillar_${pillar.name}") {
                Spacer(Modifier.height(12.dp))
                SectionHeader(
                    title = pillar.displayName,
                    weightLabel = "${(pillar.weight * 100).roundToInt()}%",
                    trailing = "$doneCount of ${habits.size}"
                )
                GroupedCard {
                    habits.forEachIndexed { idx, habit ->
                        HabitCheckRow(
                            habit = habit,
                            checked = logs[selIso]?.contains(habit.id) == true,
                            isGreenDay = isGreenDay,
                            weekTicks = weekEval.habitStats.getValue(habit.id).ticks,
                            weekTarget = weekEval.habitStats.getValue(habit.id).target,
                            weekPips = (wk.startDay..wk.endDay).map { d ->
                                val iso = ScoringEngine.isoOf(TRACKER_YEAR, monthIdx, d)
                                (logs[iso]?.contains(habit.id) == true) to ScoringEngine.isGreenDay(logs, iso)
                            },
                            streakDays = ScoringEngine.habitStreak(logs, habit.id, selIso),
                            showMatiks = habit.externalLabel != null && uiState.prefs.matiksShortcut,
                            onToggle = { onToggleHabit(selIso, habit.id) },
                            onInfo = { onOpenCoaching(habit.id) },
                            onMatiks = onOpenMatiks
                        )
                        if (idx < habits.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 55.dp),
                                thickness = 0.5.dp,
                                color = c.separatorSubtle
                            )
                        }
                    }
                }
            }
        }

        // Monthly AI Milestone Banner (Excluded from Daily Pulse)
        item(key = "ai_milestone") {
            Spacer(Modifier.height(12.dp))
            SectionHeader(title = "Monthly", weightLabel = "10%")
            GroupedCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenAiTab() }
                        .padding(horizontal = 15.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (aiDone) c.greenSoft else c.fillSubtle)
                            .border(0.5.dp, if (aiDone) c.greenLine else c.separator, RoundedCornerShape(9.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Inventory2,
                            contentDescription = null,
                            tint = if (aiDone) c.greenInk else c.inkSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("AI Arsenal", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = c.ink)
                        Text("Excluded from Daily Pulse", fontSize = 12.sp, color = c.inkTertiary)
                    }
                    StatusPill(
                        label = if (aiDone) "Done" else "Pending",
                        tone = if (aiDone) GradeTone.GREEN else GradeTone.RED
                    )
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = c.inkTertiary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun HabitCheckRow(
    habit: HabitDefinition,
    checked: Boolean,
    isGreenDay: Boolean,
    weekTicks: Int,
    weekTarget: Double,
    weekPips: List<Pair<Boolean, Boolean>>,
    streakDays: Int,
    showMatiks: Boolean,
    onToggle: () -> Unit,
    onInfo: () -> Unit,
    onMatiks: () -> Unit
) {
    val c = TrackerTheme.colors
    val targetLabel = if (weekTarget % 1.0 == 0.0) weekTarget.toInt().toString() else "%.1f".format(weekTarget)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(62.dp)
            .clickable { onToggle() }
            .padding(start = 14.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        AnimatedCheckCircle(checked = checked, isGreenDay = isGreenDay)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = habit.title,
                style = TrackerTheme.HabitTitle,
                color = c.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(3.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    weekPips.forEach { (on, colGreen) ->
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        on && colGreen -> c.green
                                        on -> c.inkSecondary
                                        else -> c.inkQuaternary
                                    }
                                )
                        )
                    }
                }
                Text(
                    text = "$weekTicks/$targetLabel wk",
                    fontSize = 12.sp,
                    color = c.inkTertiary,
                    style = TrackerTheme.tabular(TextStyle(fontSize = 12.sp))
                )
                if (streakDays >= 2) {
                    Text(
                        text = "${streakDays}d streak",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = c.greenInk,
                        style = TrackerTheme.tabular(TextStyle(fontSize = 12.sp))
                    )
                }
            }
        }
        if (showMatiks) {
            Row(
                modifier = Modifier
                    .height(28.dp)
                    .clip(CircleShape)
                    .background(c.fillSubtle)
                    .border(0.5.dp, c.separator, CircleShape)
                    .clickable { onMatiks() }
                    .padding(horizontal = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text("Matiks", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = c.inkSecondary)
                Icon(Icons.Rounded.NorthEast, contentDescription = "Open Matiks", tint = c.inkSecondary, modifier = Modifier.size(12.dp))
            }
        }
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .clickable { onInfo() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = "Details for ${habit.title}",
                tint = c.inkTertiary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
