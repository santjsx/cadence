package com.cadence.app.ui.screens.year

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.FormatListBulleted
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cadence.app.core.domain.Pillar
import com.cadence.app.core.domain.ScoringEngine
import com.cadence.app.ui.components.CircleIconButton
import com.cadence.app.ui.components.GroupedCard
import com.cadence.app.ui.components.SectionHeader
import com.cadence.app.ui.components.StatusPill
import com.cadence.app.ui.theme.TrackerTheme
import com.cadence.app.ui.viewmodel.TrackerUiState
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun YearScreen(
    uiState: TrackerUiState,
    listState: LazyListState,
    onOpenMonth: (Int) -> Unit,
    onChangeYear: (Int) -> Unit,
    onOpenLegend: () -> Unit
) {
    val c = TrackerTheme.colors
    val year = uiState.nav.activeYear
    val yearEval = ScoringEngine.evaluateYear(
        year = year,
        logs = uiState.effectiveLogs,
        aiTicks = uiState.effectiveAiTicks,
        aiTools = uiState.aiTools,
        todayIso = uiState.todayIso
    )
    var selectedBarMonth by remember { mutableStateOf<Int?>(null) }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .background(c.canvas),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp)
    ) {
        item(key = "header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text("YEAR LEDGER", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.5.sp, color = c.inkTertiary)
                    Spacer(Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircleIconButton(icon = Icons.Rounded.ChevronLeft, contentDescription = "Previous year", size = 30.dp, onClick = { onChangeYear(year - 1) })
                        Text(year.toString(), style = TrackerTheme.LargeTitle, color = c.ink)
                        CircleIconButton(icon = Icons.Rounded.ChevronRight, contentDescription = "Next year", size = 30.dp, onClick = { onChangeYear(year + 1) })
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        "${yearEval.activeMonths} active month${if (yearEval.activeMonths == 1) "" else "s"} · 12-month mean",
                        fontSize = 13.sp,
                        color = c.inkSecondary
                    )
                }
                CircleIconButton(
                    icon = Icons.Rounded.FormatListBulleted,
                    contentDescription = "Grade scale",
                    onClick = onOpenLegend
                )
            }
            Spacer(Modifier.height(6.dp))
        }

        // Year Score Hero + Interactive 12-Month Chart linked to Ledger
        item(key = "hero") {
            GroupedCard {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("ANNUAL SCORE", style = TrackerTheme.SectionHeader, color = c.inkTertiary)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(yearEval.totalScore.roundToInt().toString(), style = TrackerTheme.HeroNumber, color = c.ink)
                            Text("%", fontSize = 20.sp, fontWeight = FontWeight.Medium, color = c.inkTertiary, modifier = Modifier.padding(bottom = 5.dp))
                        }
                        StatusPill(yearEval.grade.label, yearEval.grade.tone)
                    }
                    Spacer(Modifier.height(14.dp))
                    val maxScore = max(155.0, yearEval.months.maxOfOrNull { it.totalScore } ?: 155.0).toFloat()
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(92.dp)
                            .pointerInput(yearEval.months) {
                                detectTapGestures { offset ->
                                    val idx = ((offset.x / size.width) * 12f).toInt().coerceIn(0, 11)
                                    selectedBarMonth = if (selectedBarMonth == idx) null else idx
                                }
                            }
                    ) {
                        val pT = 8.dp.toPx()
                        val pH = size.height - pT
                        val y100 = pT + pH * (1f - 100f / maxScore)
                        val y150 = pT + pH * (1f - 150f / maxScore)

                        drawLine(
                            color = c.indigo.copy(alpha = 0.35f),
                            start = Offset(0f, y150),
                            end = Offset(size.width, y150),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 6f))
                        )
                        drawLine(
                            color = c.inkTertiary.copy(alpha = 0.45f),
                            start = Offset(0f, y100),
                            end = Offset(size.width, y100),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(7f, 6f))
                        )

                        val slot = size.width / 12f
                        val barW = slot * 0.64f
                        yearEval.months.forEachIndexed { idx, mr ->
                            val x = idx * slot + (slot - barW) / 2f
                            val h = if (mr.hasStarted) max(4.dp.toPx(), (mr.totalScore.toFloat() / maxScore) * pH) else 3.dp.toPx()
                            val y = pT + pH - h
                            val dim = selectedBarMonth != null && selectedBarMonth != idx
                            val color = if (!mr.hasStarted) c.fill else c.colorFor(mr.grade.tone)
                            drawRoundRect(
                                color = color.copy(alpha = if (dim) 0.28f else 0.94f),
                                topLeft = Offset(x, y),
                                size = Size(barW, h),
                                cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(modifier = Modifier.fillMaxWidth()) {
                        ScoringEngine.MONTH_SHORT.forEachIndexed { idx, m ->
                            Text(
                                text = m.first().toString(),
                                fontSize = 12.sp,
                                color = if (selectedBarMonth == idx) c.ink else c.inkTertiary,
                                fontWeight = if (selectedBarMonth == idx) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.weight(1f),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val sel = selectedBarMonth?.let { yearEval.months[it] }
                        if (sel != null && sel.hasStarted) {
                            Text(
                                "${ScoringEngine.MONTH_SHORT[sel.monthIndex0]} · ${sel.totalScore.roundToInt()}%",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = c.ink,
                                style = TrackerTheme.tabular(TextStyle(fontSize = 12.sp))
                            )
                            Text(
                                "M ${sel.areaScores.getValue(Pillar.MIND).roundToInt()} · B ${sel.areaScores.getValue(Pillar.BODY).roundToInt()} · C ${sel.areaScores.getValue(Pillar.CAREER).roundToInt()} · AI ${sel.areaScores.getValue(Pillar.AI).roundToInt()}",
                                fontSize = 12.sp,
                                color = c.inkSecondary,
                                style = TrackerTheme.tabular(TextStyle(fontSize = 12.sp))
                            )
                        } else {
                            Text("Dashed: 100% Target · Tap bar", fontSize = 12.sp, color = c.inkTertiary)
                            Text("150% Superhuman", fontSize = 12.sp, color = c.indigo)
                        }
                    }
                }
            }
        }

        // 2x2 Pillar Progress Cards
        item(key = "pillars") {
            Spacer(Modifier.height(12.dp))
            SectionHeader(title = "Pillars", trailing = "12-month avg")
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    PillarSummaryCard(
                        title = "Mind",
                        dotColor = c.teal,
                        value = "${yearEval.areaScores.getValue(Pillar.MIND).roundToInt()}%",
                        rows = listOf(
                            "Walk" to "${yearEval.habitAverages.getValue("mind_walk").roundToInt()}%",
                            "Attention" to "${yearEval.habitAverages.getValue("mind_attention").roundToInt()}%",
                            "Reading" to "${yearEval.habitAverages.getValue("mind_reading").roundToInt()}%"
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    PillarSummaryCard(
                        title = "Body",
                        dotColor = c.green,
                        value = "${yearEval.areaScores.getValue(Pillar.BODY).roundToInt()}%",
                        rows = listOf(
                            "Fitness" to "${yearEval.habitAverages.getValue("body_fitness").roundToInt()}%",
                            "Sleep" to "${yearEval.habitAverages.getValue("body_sleep").roundToInt()}%",
                            "Food" to "${yearEval.habitAverages.getValue("body_food").roundToInt()}%"
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    PillarSummaryCard(
                        title = "Career",
                        dotColor = c.ink,
                        value = "${yearEval.areaScores.getValue(Pillar.CAREER).roundToInt()}%",
                        rows = listOf(
                            "Depth" to "${yearEval.habitAverages.getValue("career_depth").roundToInt()}%",
                            "Breadth" to "${yearEval.habitAverages.getValue("career_breadth").roundToInt()}%"
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    PillarSummaryCard(
                        title = "AI",
                        dotColor = c.indigo,
                        value = "${yearEval.areaScores.getValue(Pillar.AI).roundToInt()}%",
                        rows = listOf(
                            "Months" to "${yearEval.aiMonthsDone}/12",
                            "Arsenal" to "${yearEval.arsenalCount} kept"
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 12-Month Clickable Ledger
        item(key = "ledger") {
            Spacer(Modifier.height(12.dp))
            SectionHeader(title = "Monthly", trailing = "Tap row to open")
            GroupedCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text("MO", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = c.inkTertiary, modifier = Modifier.weight(1.3f))
                    Text("MIND", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = c.inkTertiary, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
                    Text("BODY", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = c.inkTertiary, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
                    Text("CAR.", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = c.inkTertiary, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
                    Text("AI", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = c.inkTertiary, modifier = Modifier.weight(0.9f), textAlign = TextAlign.End)
                    Text("TOT", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = c.inkTertiary, modifier = Modifier.weight(1.1f), textAlign = TextAlign.End)
                }
                HorizontalDivider(thickness = 0.5.dp, color = c.separatorSubtle)
                yearEval.months.forEachIndexed { idx, mr ->
                    val isHl = selectedBarMonth == idx
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(if (mr.hasStarted) 1f else 0.36f)
                            .background(if (isHl) c.fillSubtle else androidx.compose.ui.graphics.Color.Transparent)
                            .clickable { onOpenMonth(idx) }
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(modifier = Modifier.weight(1.3f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            Box(Modifier.size(6.dp).clip(CircleShape).background(if (mr.hasStarted) c.colorFor(mr.grade.tone) else c.inkQuaternary))
                            Text(ScoringEngine.MONTH_SHORT[idx], fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
                        }
                        LedgerNum(if (mr.hasStarted) "${mr.areaScores.getValue(Pillar.MIND).roundToInt()}%" else "–", c.inkSecondary, Modifier.weight(1f))
                        LedgerNum(if (mr.hasStarted) "${mr.areaScores.getValue(Pillar.BODY).roundToInt()}%" else "–", c.inkSecondary, Modifier.weight(1f))
                        LedgerNum(if (mr.hasStarted) "${mr.areaScores.getValue(Pillar.CAREER).roundToInt()}%" else "–", c.inkSecondary, Modifier.weight(1f))
                        val aiZero = mr.hasStarted && mr.areaScores.getValue(Pillar.AI) == 0.0
                        LedgerNum(if (mr.hasStarted) "${mr.areaScores.getValue(Pillar.AI).roundToInt()}%" else "–", if (aiZero) c.red else c.inkSecondary, Modifier.weight(0.9f))
                        LedgerNum(if (mr.hasStarted) "${mr.totalScore.roundToInt()}%" else "–", if (mr.hasStarted) c.ink else c.inkTertiary, Modifier.weight(1.1f), bold = true)
                    }
                    if (idx < 11) {
                        HorizontalDivider(thickness = 0.5.dp, color = c.separatorSubtle)
                    }
                }
            }
        }
    }
}

@Composable
private fun LedgerNum(text: String, color: androidx.compose.ui.graphics.Color, modifier: Modifier, bold: Boolean = false) {
    Text(
        text = text,
        color = color,
        fontSize = 13.sp,
        fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal,
        textAlign = TextAlign.End,
        modifier = modifier,
        style = TrackerTheme.tabular(TextStyle(fontSize = 13.sp))
    )
}

@Composable
private fun PillarSummaryCard(
    title: String,
    dotColor: androidx.compose.ui.graphics.Color,
    value: String,
    rows: List<Pair<String, String>>,
    modifier: Modifier = Modifier
) {
    val c = TrackerTheme.colors
    GroupedCard(modifier = modifier) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title.uppercase(), style = TrackerTheme.SectionHeader, color = c.inkSecondary)
                Box(Modifier.size(6.dp).clip(CircleShape).background(dotColor))
            }
            Spacer(Modifier.height(4.dp))
            Text(
                value,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = c.ink,
                style = TrackerTheme.tabular(TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.8).sp))
            )
            Spacer(Modifier.height(8.dp))
            rows.forEach { (label, pct) ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(label, fontSize = 12.sp, color = c.inkSecondary)
                    Text(pct, fontSize = 12.sp, color = c.inkSecondary, style = TrackerTheme.tabular(TextStyle(fontSize = 12.sp)))
                }
            }
        }
    }
}
