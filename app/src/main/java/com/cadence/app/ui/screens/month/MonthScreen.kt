package com.cadence.app.ui.screens.month

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cadence.app.core.domain.CanonicalHabits
import com.cadence.app.core.domain.PacePoint
import com.cadence.app.core.domain.PeriodEvaluation
import com.cadence.app.core.domain.PeriodType
import com.cadence.app.core.domain.Pillar
import com.cadence.app.core.domain.ScoringEngine
import com.cadence.app.core.domain.WeekBlock
import com.cadence.app.ui.components.CircleIconButton
import com.cadence.app.ui.components.GroupedCard
import com.cadence.app.ui.components.InstrumentSegmentedControl
import com.cadence.app.ui.components.SectionHeader
import com.cadence.app.ui.components.StatusPill
import com.cadence.app.ui.navigation.MonthSubView
import com.cadence.app.ui.theme.TrackerTheme
import com.cadence.app.ui.viewmodel.TrackerUiState
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun MonthScreen(
    uiState: TrackerUiState,
    listState: LazyListState,
    onChangeMonth: (Int) -> Unit,
    onSelectSubView: (MonthSubView) -> Unit,
    onToggleMatrixCell: (String, String) -> Unit,
    onToggleWeekExpanded: (Int) -> Unit
) {
    val c = TrackerTheme.colors
    val year = uiState.nav.activeYear
    val m0 = uiState.nav.activeMonthIndex0
    val logs = uiState.effectiveLogs
    val aiTicks = uiState.effectiveAiTicks

    // Linked highlight state between weighted composition bar & pillar rows (affectUI pattern)
    var highlightedPillar by remember(m0) { mutableStateOf<Pillar?>(null) }

    AnimatedContent(
        targetState = m0,
        transitionSpec = {
            val dir = if (targetState > initialState) 1 else -1
            (slideInHorizontally(tween(240)) { dir * it / 5 } + fadeIn(tween(200))) togetherWith
                (slideOutHorizontally(tween(180)) { -dir * it / 5 } + fadeOut(tween(160)))
        },
        label = "monthPager"
    ) { monthIdx ->
        val eval = ScoringEngine.evaluatePeriod(PeriodType.MONTH, year, monthIdx, null, logs, aiTicks, uiState.todayIso)
        val wkList = ScoringEngine.monthWeeks(year, monthIdx)
        val maxComposite = max(100.0, eval.totalScore)
        val delta = eval.totalScore - eval.expectedPace

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .background(c.canvas),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp)
        ) {
            item(key = "pager") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircleIconButton(
                        icon = Icons.Rounded.ChevronLeft,
                        contentDescription = "Previous month",
                        enabled = monthIdx > 0,
                        onClick = { onChangeMonth(monthIdx - 1) }
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(ScoringEngine.MONTH_NAMES[monthIdx], style = TrackerTheme.PagerTitle, color = c.ink)
                        Text(
                            "$year · ${wkList.size} weeks · ${ScoringEngine.daysInMonth(year, monthIdx)} days",
                            fontSize = 12.sp,
                            color = c.inkTertiary,
                            style = TrackerTheme.tabular(TextStyle(fontSize = 12.sp))
                        )
                    }
                    CircleIconButton(
                        icon = Icons.Rounded.ChevronRight,
                        contentDescription = "Next month",
                        enabled = monthIdx < 11,
                        onClick = { onChangeMonth(monthIdx + 1) }
                    )
                }
            }

            // Month Hero Score Card with linked weighted composition bar
            item(key = "hero") {
                GroupedCard {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            "${ScoringEngine.MONTH_NAMES[monthIdx].uppercase()} OVERALL",
                            style = TrackerTheme.SectionHeader,
                            color = c.inkTertiary
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(eval.totalScore.roundToInt().toString(), style = TrackerTheme.HeroNumber, color = c.ink)
                                Text("%", fontSize = 20.sp, fontWeight = FontWeight.Medium, color = c.inkTertiary, modifier = Modifier.padding(bottom = 5.dp))
                            }
                            StatusPill(eval.grade.label, eval.grade.tone)
                        }
                        Spacer(Modifier.height(14.dp))
                        // Weighted composition bar (tap segments to inspect points contributed!)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape)
                                .background(c.fillSubtle),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Pillar.entries.forEach { pillar ->
                                val pts = eval.areaScores.getValue(pillar) * pillar.weight
                                val frac = (pts / maxComposite).toFloat().coerceAtLeast(0f)
                                val alphaVal by animateFloatAsState(
                                    targetValue = if (highlightedPillar == null || highlightedPillar == pillar) 1f else 0.25f,
                                    animationSpec = tween(160),
                                    label = "segAlpha"
                                )
                                if (frac > 0.002f) {
                                    Box(
                                        modifier = Modifier
                                            .weight(frac)
                                            .fillMaxHeight()
                                            .alpha(alphaVal)
                                            .clip(CircleShape)
                                            .background(c.colorFor(pillar))
                                            .clickable {
                                                highlightedPillar = if (highlightedPillar == pillar) null else pillar
                                            }
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (highlightedPillar != null) {
                                val p = highlightedPillar!!
                                val score = eval.areaScores.getValue(p)
                                "${p.displayName}: ${score.roundToInt()}% × ${(p.weight * 100).roundToInt()}% = %.1f pts".format(score * p.weight)
                            } else if (eval.hasStarted) {
                                "${ScoringEngine.formatSignedDelta(delta)} vs ${eval.expectedPace.roundToInt()}% pace due · Tap pillar"
                            } else {
                                "Month not started"
                            },
                            fontSize = 12.sp,
                            color = if (highlightedPillar != null) c.ink else c.inkTertiary,
                            style = TrackerTheme.tabular(TextStyle(fontSize = 12.sp))
                        )
                        Spacer(Modifier.height(12.dp))
                        HorizontalDivider(thickness = 0.5.dp, color = c.separatorSubtle)
                        Spacer(Modifier.height(12.dp))
                        Row(modifier = Modifier.fillMaxWidth()) {
                            StatCell("Green Days", eval.greenDays.toString(), c.greenInk, Modifier.weight(1f))
                            StatCell("Avg Pulse", "%.1f /8".format(eval.avgPulse), c.ink, Modifier.weight(1f))
                            StatCell("Pace Due", "${eval.expectedPace.roundToInt()}%", c.ink, Modifier.weight(1f))
                        }
                    }
                }
            }

            // By Pillar breakdown (linked highlight + honest red flagging even at Superhuman!)
            item(key = "pillars") {
                Spacer(Modifier.height(12.dp))
                SectionHeader(title = "By Pillar", trailing = "Linked alerts")
                GroupedCard {
                    Pillar.entries.forEachIndexed { idx, pillar ->
                        val score = eval.areaScores.getValue(pillar)
                        val grade = eval.areaGrades.getValue(pillar)
                        val isHl = highlightedPillar == pillar
                        val rowAlpha by animateFloatAsState(
                            if (highlightedPillar == null || isHl) 1f else 0.45f,
                            tween(160),
                            label = "pAlpha"
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .alpha(rowAlpha)
                                .background(if (isHl) c.fillSubtle else Color.Transparent)
                                .clickable { highlightedPillar = if (isHl) null else pillar }
                                .padding(horizontal = 16.dp, vertical = 13.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Text(pillar.displayName, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
                                    Text("${(pillar.weight * 100).roundToInt()}% · ${pillar.capLabel}", fontSize = 12.sp, color = c.inkTertiary)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    StatusPill(grade.shortLabel, grade.tone)
                                    Text(
                                        "${score.roundToInt()}%",
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = c.ink,
                                        modifier = Modifier.width(44.dp),
                                        textAlign = TextAlign.End,
                                        style = TrackerTheme.tabular(TextStyle(fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold))
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(CircleShape)
                                    .background(c.fillSubtle)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth((score / 100.0).toFloat().coerceIn(0f, 1f))
                                        .fillMaxHeight()
                                        .clip(CircleShape)
                                        .background(c.colorFor(grade.tone))
                                )
                            }
                        }
                        if (idx < Pillar.entries.lastIndex) {
                            HorizontalDivider(Modifier.padding(start = 16.dp), thickness = 0.5.dp, color = c.separatorSubtle)
                        }
                    }
                }
            }

            // Segmented Control: Matrix | Weeks | Pace
            item(key = "sub_seg") {
                Spacer(Modifier.height(16.dp))
                InstrumentSegmentedControl(
                    options = MonthSubView.entries.map { it.label },
                    selectedIndex = MonthSubView.entries.indexOf(uiState.nav.monthSubView),
                    onSelected = { onSelectSubView(MonthSubView.entries[it]) }
                )
                Spacer(Modifier.height(12.dp))
            }

            // Active Sub-View
            item(key = "sub_body_${uiState.nav.monthSubView.name}") {
                when (uiState.nav.monthSubView) {
                    MonthSubView.MATRIX -> DotMatrixCard(
                        year = year,
                        monthIdx = monthIdx,
                        weeks = wkList,
                        eval = eval,
                        logs = logs,
                        todayIso = uiState.todayIso,
                        onToggleCell = onToggleMatrixCell
                    )
                    MonthSubView.WEEKS -> WeeksBreakdownCard(
                        year = year,
                        monthIdx = monthIdx,
                        weeks = wkList,
                        logs = logs,
                        aiTicks = aiTicks,
                        todayIso = uiState.todayIso,
                        expandedWeek = uiState.nav.expandedWeekIndex,
                        onToggleExpand = onToggleWeekExpanded
                    )
                    MonthSubView.PACE -> PaceCurveCard(
                        year = year,
                        monthIdx = monthIdx,
                        eval = eval,
                        points = ScoringEngine.computeMonthPaceSeries(year, monthIdx, logs, aiTicks, uiState.todayIso)
                    )
                }
            }
        }
    }
}

@Composable
private fun StatCell(label: String, value: String, valueColor: Color, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(label, fontSize = 12.sp, color = TrackerTheme.colors.inkTertiary)
        Text(
            value,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = valueColor,
            style = TrackerTheme.tabular(TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold))
        )
    }
}

@Composable
private fun DotMatrixCard(
    year: Int,
    monthIdx: Int,
    weeks: List<WeekBlock>,
    eval: PeriodEvaluation,
    logs: Map<String, Set<String>>,
    todayIso: String,
    onToggleCell: (String, String) -> Unit
) {
    val c = TrackerTheme.colors
    val hScroll = rememberScrollState()

    GroupedCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Green column = ≥ 5 of 8", fontSize = 12.sp, color = c.inkTertiary)
            Text("${ScoringEngine.MONTH_SHORT[monthIdx]} $year", style = TrackerTheme.MonoMeta, color = c.inkTertiary)
        }
        HorizontalDivider(thickness = 0.5.dp, color = c.separatorSubtle)

        Row(modifier = Modifier.fillMaxWidth()) {
            // Sticky Left Habit Label Column
            Column(
                modifier = Modifier
                    .width(76.dp)
                    .background(c.surface)
                    .border(0.5.dp, c.separator)
            ) {
                Box(Modifier.height(48.dp).padding(start = 12.dp, bottom = 6.dp), contentAlignment = Alignment.BottomStart) {
                    Text("Habit", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = c.inkSecondary)
                }
                CanonicalHabits.ALL.forEach { habit ->
                    Box(Modifier.height(30.dp).padding(start = 12.dp), contentAlignment = Alignment.CenterStart) {
                        Text(habit.shortTitle, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = c.ink, maxLines = 1)
                    }
                }
                HorizontalDivider(thickness = 0.5.dp, color = c.separatorSubtle)
                Box(Modifier.height(34.dp).padding(start = 12.dp), contentAlignment = Alignment.CenterStart) {
                    Text("Pulse", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = c.inkSecondary)
                }
            }

            // Horizontally Scrollable W1..W5 Matrix Grid
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(hScroll)
            ) {
                weeks.forEachIndexed { wi, wk ->
                    Row(
                        modifier = if (wi > 0) Modifier.border(0.5.dp, c.separatorSubtle) else Modifier
                    ) {
                        Column {
                            // Week group header
                            Box(
                                modifier = Modifier
                                    .width((wk.days * 26).dp)
                                    .height(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("W${wk.index} · ${wk.startDay}–${wk.endDay}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = c.inkSecondary, maxLines = 1)
                            }
                            HorizontalDivider(Modifier.width((wk.days * 26).dp), thickness = 0.5.dp, color = c.separatorSubtle)
                            // Day numbers
                            Row {
                                for (d in wk.startDay..wk.endDay) {
                                    val iso = ScoringEngine.isoOf(year, monthIdx, d)
                                    val isToday = iso == todayIso
                                    Box(
                                        Modifier.width(26.dp).height(24.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = d.toString(),
                                            fontSize = 12.sp,
                                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isToday) c.greenInk else c.inkTertiary,
                                            style = TrackerTheme.tabular(TextStyle(fontSize = 12.sp))
                                        )
                                    }
                                }
                            }
                            // Habit dot rows
                            CanonicalHabits.ALL.forEach { habit ->
                                Row {
                                    for (d in wk.startDay..wk.endDay) {
                                        val iso = ScoringEngine.isoOf(year, monthIdx, d)
                                        val locked = iso > todayIso
                                        val done = logs[iso]?.contains(habit.id) == true
                                        val colGreen = !locked && ScoringEngine.isGreenDay(logs, iso)
                                        Box(
                                            modifier = Modifier
                                                .width(26.dp)
                                                .height(30.dp)
                                                .background(if (colGreen) c.greenWash else Color.Transparent)
                                                .clickable(enabled = !locked) { onToggleCell(iso, habit.id) },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (locked) {
                                                Text("–", fontSize = 12.sp, color = c.inkQuaternary)
                                            } else {
                                                Box(
                                                    modifier = Modifier
                                                        .size(20.dp)
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(c.fillSubtle),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(if (done) 9.dp else 4.5.dp)
                                                            .clip(CircleShape)
                                                            .background(
                                                                when {
                                                                    done && colGreen -> c.green
                                                                    done -> c.ink
                                                                    else -> c.inkQuaternary
                                                                }
                                                            )
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            HorizontalDivider(Modifier.width((wk.days * 26).dp), thickness = 0.5.dp, color = c.separatorSubtle)
                            // Pulse Footer Row
                            Row {
                                for (d in wk.startDay..wk.endDay) {
                                    val iso = ScoringEngine.isoOf(year, monthIdx, d)
                                    val locked = iso > todayIso
                                    val p = ScoringEngine.dailyPulse(logs, iso)
                                    val g = !locked && p >= 5
                                    Box(
                                        modifier = Modifier
                                            .width(26.dp)
                                            .height(34.dp)
                                            .background(if (g) c.greenWash else Color.Transparent),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(19.dp)
                                                .clip(RoundedCornerShape(5.dp))
                                                .background(if (g) c.greenSoft else Color.Transparent),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = if (locked) "–" else p.toString(),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (g) c.greenInk else c.inkTertiary,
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

            // Sticky Right Elapsed-Day Tally Column
            Column(
                modifier = Modifier
                    .width(50.dp)
                    .background(c.surface)
                    .border(0.5.dp, c.separator)
            ) {
                Box(Modifier.height(48.dp).fillMaxWidth().padding(bottom = 6.dp), contentAlignment = Alignment.BottomCenter) {
                    Text("Done", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = c.inkTertiary)
                }
                CanonicalHabits.ALL.forEach { habit ->
                    val stat = eval.habitStats.getValue(habit.id)
                    Box(Modifier.height(30.dp).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text(
                            "${stat.ticks}/${eval.elapsedDays}",
                            style = TrackerTheme.MonoMeta.copy(fontSize = 12.sp),
                            color = c.inkSecondary
                        )
                    }
                }
                HorizontalDivider(thickness = 0.5.dp, color = c.separatorSubtle)
                Box(Modifier.height(34.dp).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        "${eval.greenDays}g",
                        style = TrackerTheme.MonoMeta.copy(fontWeight = FontWeight.Bold),
                        color = c.greenInk
                    )
                }
            }
        }
    }
}

@Composable
private fun WeeksBreakdownCard(
    year: Int,
    monthIdx: Int,
    weeks: List<WeekBlock>,
    logs: Map<String, Set<String>>,
    aiTicks: Set<String>,
    todayIso: String,
    expandedWeek: Int?,
    onToggleExpand: (Int) -> Unit
) {
    val c = TrackerTheme.colors
    GroupedCard {
        weeks.forEachIndexed { idx, wk ->
            val wr = ScoringEngine.evaluatePeriod(PeriodType.WEEK, year, monthIdx, wk.index, logs, aiTicks, todayIso)
            val isOpen = expandedWeek == wk.index
            val rot by animateFloatAsState(if (isOpen) 90f else 0f, tween(200), label = "wkChev")

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleExpand(wk.index) }
                    .padding(horizontal = 15.dp, vertical = 13.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text("Week ${wk.index}", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
                            if (wk.days < 7) {
                                Text("· ${wk.days}d pro-rata", fontSize = 12.sp, color = c.inkTertiary)
                            }
                        }
                        Text(
                            "${ScoringEngine.MONTH_SHORT[monthIdx]} ${wk.startDay}–${wk.endDay} · ${wr.greenDays} green",
                            fontSize = 12.sp,
                            color = c.inkTertiary,
                            style = TrackerTheme.tabular(TextStyle(fontSize = 12.sp))
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusPill(wr.grade.shortLabel, wr.grade.tone)
                        Text(
                            "${wr.totalScore.roundToInt()}%",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = c.ink,
                            modifier = Modifier.width(42.dp),
                            textAlign = TextAlign.End,
                            style = TrackerTheme.tabular(TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold))
                        )
                        Icon(
                            Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = c.inkTertiary,
                            modifier = Modifier.size(16.dp).rotate(rot)
                        )
                    }
                }
                AnimatedVisibility(visible = isOpen) {
                    Column(modifier = Modifier.padding(top = 11.dp)) {
                        HorizontalDivider(thickness = 0.5.dp, color = c.separatorSubtle)
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            WeekTile("Mind", "${wr.areaScores.getValue(Pillar.MIND).roundToInt()}%", Modifier.weight(1f))
                            WeekTile("Body", "${wr.areaScores.getValue(Pillar.BODY).roundToInt()}%", Modifier.weight(1f))
                            WeekTile("Career", "${wr.areaScores.getValue(Pillar.CAREER).roundToInt()}%", Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "AI excluded (÷ 0.90) · Pace ${wr.expectedPace.roundToInt()}% · ${wr.grade.label}",
                            fontSize = 12.sp,
                            color = c.colorFor(wr.grade.tone),
                            style = TrackerTheme.tabular(TextStyle(fontSize = 12.sp))
                        )
                    }
                }
            }
            if (idx < weeks.lastIndex) {
                HorizontalDivider(Modifier.padding(start = 15.dp), thickness = 0.5.dp, color = c.separatorSubtle)
            }
        }
    }
}

@Composable
private fun WeekTile(label: String, value: String, modifier: Modifier = Modifier) {
    val c = TrackerTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(11.dp))
            .background(c.fillSubtle)
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(label, fontSize = 12.sp, color = c.inkTertiary)
        Text(value, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = c.ink, style = TrackerTheme.tabular(TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold)))
    }
}

@Composable
private fun PaceCurveCard(
    year: Int,
    monthIdx: Int,
    eval: PeriodEvaluation,
    points: List<PacePoint>
) {
    val c = TrackerTheme.colors
    val days = ScoringEngine.daysInMonth(year, monthIdx)
    val maxY = max(120.0, points.maxOfOrNull { it.actualScore } ?: 120.0).toFloat()
    val curveColor = c.colorFor(eval.grade.tone)

    GroupedCard {
        Column(modifier = Modifier.padding(16.dp)) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
            ) {
                val pL = 8.dp.toPx()
                val pR = 8.dp.toPx()
                val pT = 10.dp.toPx()
                val pB = 10.dp.toPx()
                val pW = size.width - pL - pR
                val pH = size.height - pT - pB

                fun sx(day: Int): Float = pL + ((day - 1).toFloat() / max(1, days - 1).toFloat()) * pW
                fun sy(score: Float): Float = pT + pH * (1f - (score / maxY).coerceIn(0f, 1f))

                // 100% horizontal reference
                drawLine(
                    color = c.separator,
                    start = Offset(pL, sy(100f)),
                    end = Offset(size.width - pR, sy(100f)),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                )
                // 100% diagonal pace line
                drawLine(
                    color = c.inkTertiary.copy(alpha = 0.55f),
                    start = Offset(sx(1), sy(0f)),
                    end = Offset(sx(days), sy(100f)),
                    strokeWidth = 1.2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
                )
                // 0.5x keep-up amber floor
                drawLine(
                    color = c.amber.copy(alpha = 0.7f),
                    start = Offset(sx(1), sy(0f)),
                    end = Offset(sx(days), sy(50f)),
                    strokeWidth = 1.2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 8f))
                )
                // Actual cumulative score curve
                if (points.isNotEmpty()) {
                    val path = Path().apply {
                        points.forEachIndexed { idx, pt ->
                            val x = sx(pt.day)
                            val y = sy(pt.actualScore.toFloat())
                            if (idx == 0) moveTo(x, y) else lineTo(x, y)
                        }
                    }
                    drawPath(
                        path = path,
                        color = curveColor,
                        style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    val last = points.last()
                    drawCircle(
                        color = curveColor,
                        radius = 4.5.dp.toPx(),
                        center = Offset(sx(last.day), sy(last.actualScore.toFloat()))
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("— Actual", fontSize = 12.sp, color = curveColor, fontWeight = FontWeight.SemiBold)
                Text("-- 100% Pace", fontSize = 12.sp, color = c.inkTertiary)
                Text("·· 0.5× Floor", fontSize = 12.sp, color = c.amber)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (eval.hasStarted) {
                    "Day ${eval.elapsedDays}/$days: expected pace %.1f%%, keep-up floor %.1f%%.".format(eval.expectedPace, eval.expectedPace * 0.5)
                } else {
                    "This month has not started yet."
                },
                fontSize = 12.sp,
                color = c.inkSecondary,
                style = TrackerTheme.tabular(TextStyle(fontSize = 12.sp))
            )
        }
    }
}
