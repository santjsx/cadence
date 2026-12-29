package com.tracker2027.ui.screens.ai

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tracker2027.core.domain.AiToolStatus
import com.tracker2027.core.domain.CanonicalHabits
import com.tracker2027.core.domain.GradeTone
import com.tracker2027.core.domain.ScoringEngine
import com.tracker2027.core.domain.TRACKER_YEAR
import com.tracker2027.ui.components.CircleIconButton
import com.tracker2027.ui.components.GroupedCard
import com.tracker2027.ui.components.InstrumentSegmentedControl
import com.tracker2027.ui.components.StatusPill
import com.tracker2027.ui.components.StretchingSwitch
import com.tracker2027.ui.navigation.AiFilter
import com.tracker2027.ui.theme.TrackerTheme
import com.tracker2027.ui.viewmodel.TrackerUiState

@Composable
fun AiArsenalScreen(
    uiState: TrackerUiState,
    listState: LazyListState,
    onChangeMonth: (Int) -> Unit,
    onToggleMilestone: (Int) -> Unit,
    onFilterChange: (AiFilter) -> Unit,
    onQueryChange: (String) -> Unit,
    onOpenAdd: () -> Unit,
    onEditTool: (String) -> Unit
) {
    val c = TrackerTheme.colors
    val m0 = uiState.nav.aiMonthIndex0
    val ym = ScoringEngine.yearMonthKey(m0)
    val isFutureMonth = ym > uiState.todayIso.take(7)
    val ticked = !isFutureMonth && ym in uiState.aiTicks

    val monthTools = uiState.aiTools.filter { it.yearMonth == ym }
    val allArsenal = uiState.aiTools.filter { it.status == AiToolStatus.ARSENAL }
    val testingCount = monthTools.count { it.status == AiToolStatus.TESTING }
    val query = uiState.nav.aiQuery.trim().lowercase()

    val baseList = when (uiState.nav.aiFilter) {
        AiFilter.MONTH -> monthTools
        AiFilter.TESTING -> monthTools.filter { it.status == AiToolStatus.TESTING }
        AiFilter.ARSENAL -> allArsenal
    }
    val visibleTools = if (query.isEmpty()) baseList else baseList.filter {
        it.name.lowercase().contains(query) || it.category.lowercase().contains(query) || it.notes.lowercase().contains(query)
    }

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
                    enabled = m0 > 0,
                    onClick = { onChangeMonth(m0 - 1) }
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("AI Arsenal", style = TrackerTheme.PagerTitle, color = c.ink)
                    Text("${ScoringEngine.MONTH_NAMES[m0]} $TRACKER_YEAR · 10% Pillar", fontSize = 12.sp, color = c.inkTertiary)
                }
                CircleIconButton(
                    icon = Icons.Rounded.ChevronRight,
                    contentDescription = "Next month",
                    enabled = m0 < 11,
                    onClick = { onChangeMonth(m0 + 1) }
                )
            }
        }

        // Milestone Toggle Card
        item(key = "milestone") {
            GroupedCard(borderColor = if (ticked) c.greenLine else c.separator) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${ScoringEngine.MONTH_SHORT[m0].uppercase()} MILESTONE", style = TrackerTheme.SectionHeader, color = c.inkTertiary)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Added ≥ 1 tool to long-term Arsenal",
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = c.ink,
                                lineHeight = 20.sp
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                if (isFutureMonth) "Unlocks when this month begins." else CanonicalHabits.AI_MILESTONE_NOTE,
                                fontSize = 12.sp,
                                color = c.inkSecondary
                            )
                        }
                        StretchingSwitch(
                            checked = ticked,
                            onCheckedChange = { onToggleMilestone(m0) },
                            enabled = !isFutureMonth
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(thickness = 0.5.dp, color = c.separatorSubtle)
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            text = when {
                                isFutureMonth -> "Score: Locked"
                                ticked -> "Score: 100%"
                                else -> "Score: 0%"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = when {
                                isFutureMonth -> c.inkTertiary
                                ticked -> c.greenInk
                                else -> c.red
                            }
                        )
                        Text("Daily Pulse unchanged", fontSize = 12.sp, color = c.inkTertiary)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        // Exploration Counter Card
        item(key = "counter") {
            GroupedCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("EXPLORED IN ${ScoringEngine.MONTH_SHORT[m0].uppercase()}", style = TrackerTheme.SectionHeader, color = c.inkSecondary)
                        Text(
                            "${monthTools.size} of 20",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = c.ink,
                            style = TrackerTheme.tabular(TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold))
                        )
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
                                .fillMaxWidth((monthTools.size / 20f).coerceIn(0f, 1f))
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(c.green)
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(c.ink)
                            .clickable { onOpenAdd() },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Log Tool", fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = c.canvas)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }

        // Search Bar
        item(key = "search") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(c.surface)
                    .border(0.5.dp, c.separator, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = c.inkTertiary, modifier = Modifier.size(16.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (uiState.nav.aiQuery.isEmpty()) {
                        Text("Search tools, categories, or notes…", fontSize = 13.sp, color = c.inkTertiary)
                    }
                    BasicTextField(
                        value = uiState.nav.aiQuery,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = TextStyle(color = c.ink, fontSize = 13.sp),
                        cursorBrush = SolidColor(c.green),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        // Filter Segmented Control
        item(key = "filter") {
            InstrumentSegmentedControl(
                options = listOf(
                    "${ScoringEngine.MONTH_SHORT[m0]} (${monthTools.size})",
                    "Testing ($testingCount)",
                    "Arsenal (${allArsenal.size})"
                ),
                selectedIndex = AiFilter.entries.indexOf(uiState.nav.aiFilter),
                onSelected = { onFilterChange(AiFilter.entries[it]) }
            )
            Spacer(Modifier.height(12.dp))
        }

        // Vault List or Actionable Empty State
        item(key = "list") {
            GroupedCard {
                if (visibleTools.isEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 30.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            if (query.isNotEmpty()) "No matching tools" else "No tools in ${ScoringEngine.MONTH_SHORT[m0]} yet",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = c.ink
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            if (query.isNotEmpty()) "Try another keyword or clear search." else "Log tools you test toward your 20-tool monthly goal.",
                            fontSize = 12.5.sp,
                            color = c.inkTertiary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(14.dp))
                        Box(
                            modifier = Modifier
                                .height(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(c.fillSubtle)
                                .border(0.5.dp, c.separator, RoundedCornerShape(10.dp))
                                .clickable { if (query.isNotEmpty()) onQueryChange("") else onOpenAdd() }
                                .padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(if (query.isNotEmpty()) "Clear Search" else "+ Log First Tool", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = c.ink)
                        }
                    }
                } else {
                    visibleTools.forEachIndexed { idx, tool ->
                        val tone = when (tool.status) {
                            AiToolStatus.ARSENAL -> GradeTone.GREEN
                            AiToolStatus.TESTING -> GradeTone.AMBER
                            AiToolStatus.EXPLORED -> GradeTone.MUTED
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onEditTool(tool.id) }
                                .padding(horizontal = 15.dp, vertical = 13.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    tool.name,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = c.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                                )
                                StatusPill(tool.status.label, tone)
                            }
                            Spacer(Modifier.height(2.dp))
                            Text("${tool.category} · ${tool.yearMonth}", fontSize = 12.sp, color = c.inkTertiary)
                            if (tool.notes.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(tool.notes, fontSize = 13.sp, color = c.inkSecondary)
                            }
                        }
                        if (idx < visibleTools.lastIndex) {
                            HorizontalDivider(Modifier.padding(start = 15.dp), thickness = 0.5.dp, color = c.separatorSubtle)
                        }
                    }
                }
            }
        }
    }
}
