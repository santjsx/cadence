package com.tracker2027.ui.screens.onboarding

import android.app.TimePickerDialog
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tracker2027.core.domain.GradeTone
import com.tracker2027.core.domain.Pillar
import com.tracker2027.ui.components.AnimatedCheckCircle
import com.tracker2027.ui.components.GroupedCard
import com.tracker2027.ui.components.StatusPill
import com.tracker2027.ui.components.StretchingSwitch
import com.tracker2027.ui.theme.TrackerTheme

/**
 * 3-slide interactive onboarding matching v5:
 * 1) Four Pillars 20/20/50/10 composition bar + 2x2 legend
 * 2) Tap 5 habits live Green Day demo
 * 3) Nightly reminder time & Sound FX toggle
 */
@Composable
fun OnboardingOverlay(
    reminderFormatted: String,
    reminderHour: Int,
    reminderMinute: Int,
    soundEffects: Boolean,
    onSetReminderTime: (Int, Int) -> Unit,
    onSetSoundEffects: (Boolean) -> Unit,
    onFinish: () -> Unit
) {
    val c = TrackerTheme.colors
    val context = LocalContext.current
    var slide by remember { mutableIntStateOf(0) }
    val demoChecks = remember { mutableStateListOf(false, false, false, false, false) }
    val demoLabels = remember { listOf("20-min Walk", "Attention", "Reading", "Fitness", "Depth") }
    val greenDemo = demoChecks.count { it } >= 5

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(c.canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 22.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar with progress dots and Skip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(3) { i ->
                        val w by animateDpAsState(if (i == slide) 22.dp else 7.dp, tween(220), label = "dotW")
                        Box(
                            modifier = Modifier
                                .width(w)
                                .height(7.dp)
                                .clip(CircleShape)
                                .background(if (i == slide) c.ink else c.fillStrong)
                        )
                    }
                }
                Text(
                    text = "Skip",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = c.inkSecondary,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onFinish)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }

            // Slide Content
            AnimatedContent(
                targetState = slide,
                transitionSpec = {
                    val dir = if (targetState > initialState) 1 else -1
                    (slideInHorizontally(tween(260)) { dir * it / 3 } + fadeIn(tween(220))) togetherWith
                        (slideOutHorizontally(tween(200)) { -dir * it / 3 } + fadeOut(tween(150)))
                },
                modifier = Modifier.weight(1f),
                label = "onboardingSlide"
            ) { s ->
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center
                ) {
                    when (s) {
                        0 -> {
                            Text("2027 TRACKER", style = TrackerTheme.SectionHeader, color = c.inkTertiary)
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Four pillars.\nOne calm score.",
                                fontSize = 34.sp,
                                lineHeight = 37.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-1.2).sp,
                                color = c.ink
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "Every habit carries exact weight—Mind and Body ground your baseline while Career drives half the year.",
                                fontSize = 14.5.sp,
                                lineHeight = 21.sp,
                                color = c.inkSecondary
                            )
                            Spacer(Modifier.height(22.dp))
                            // Weighted 20/20/50/10 composition bar
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(14.dp)
                                    .clip(CircleShape),
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Box(Modifier.weight(0.20f).fillMaxHeight().background(c.colorFor(Pillar.MIND)))
                                Box(Modifier.weight(0.20f).fillMaxHeight().background(c.colorFor(Pillar.BODY)))
                                Box(Modifier.weight(0.50f).fillMaxHeight().background(c.colorFor(Pillar.CAREER)))
                                Box(Modifier.weight(0.10f).fillMaxHeight().background(c.colorFor(Pillar.AI)))
                            }
                            Spacer(Modifier.height(14.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    PillarLegendCard("Mind", "20%", "Capped 100%", c.colorFor(Pillar.MIND), Modifier.weight(1f))
                                    PillarLegendCard("Body", "20%", "Uncapped", c.colorFor(Pillar.BODY), Modifier.weight(1f))
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    PillarLegendCard("Career", "50%", "Uncapped", c.colorFor(Pillar.CAREER), Modifier.weight(1f))
                                    PillarLegendCard("AI", "10%", "Monthly", c.colorFor(Pillar.AI), Modifier.weight(1f))
                                }
                            }
                        }

                        1 -> {
                            Text("GREEN DAY RULE", style = TrackerTheme.SectionHeader, color = c.inkTertiary)
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Hit 5 of 8\nto turn green.",
                                fontSize = 34.sp,
                                lineHeight = 37.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-1.2).sp,
                                color = if (greenDemo) c.greenInk else c.ink
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "Tap all five habits below to feel the live check-in response.",
                                fontSize = 14.5.sp,
                                lineHeight = 21.sp,
                                color = c.inkSecondary
                            )
                            Spacer(Modifier.height(20.dp))
                            GroupedCard(
                                borderColor = if (greenDemo) c.greenLine else c.separator,
                                backgroundColor = if (greenDemo) c.greenWash else c.surface
                            ) {
                                demoLabels.forEachIndexed { idx, label ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { demoChecks[idx] = !demoChecks[idx] }
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        AnimatedCheckCircle(checked = demoChecks[idx], isGreenDay = greenDemo)
                                        Text(
                                            text = label,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = c.ink,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (demoChecks[idx]) {
                                            StatusPill(label = "Done", tone = if (greenDemo) GradeTone.GREEN else GradeTone.MUTED)
                                        }
                                    }
                                    if (idx < demoLabels.lastIndex) {
                                        HorizontalDivider(thickness = 0.5.dp, color = c.separatorSubtle, modifier = Modifier.padding(horizontal = 14.dp))
                                    }
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = if (greenDemo) "5 / 5 · Green Day unlocked." else "${demoChecks.count { it }} / 5 tapped",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (greenDemo) c.greenInk else c.inkTertiary
                            )
                        }

                        else -> {
                            Text("DAILY RHYTHM", style = TrackerTheme.SectionHeader, color = c.inkTertiary)
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "One gentle nudge\neach evening.",
                                fontSize = 34.sp,
                                lineHeight = 37.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-1.2).sp,
                                color = c.ink
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "Local notifications and optional haptic sound feedback stay completely private on your device.",
                                fontSize = 14.5.sp,
                                lineHeight = 21.sp,
                                color = c.inkSecondary
                            )
                            Spacer(Modifier.height(22.dp))
                            GroupedCard {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            TimePickerDialog(
                                                context,
                                                { _, h, m -> onSetReminderTime(h, m) },
                                                reminderHour,
                                                reminderMinute,
                                                true
                                            ).show()
                                        }
                                        .padding(horizontal = 16.dp, vertical = 15.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("Nightly Reminder", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = c.ink)
                                        Text("Tap to adjust time", fontSize = 12.sp, color = c.inkTertiary)
                                    }
                                    StatusPill(label = reminderFormatted, tone = GradeTone.INDIGO)
                                }
                                HorizontalDivider(thickness = 0.5.dp, color = c.separatorSubtle, modifier = Modifier.padding(horizontal = 16.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 15.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("Sound FX & Haptics", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = c.ink)
                                        Text("Tactile confirmation on check-ins", fontSize = 12.sp, color = c.inkTertiary)
                                    }
                                    StretchingSwitch(checked = soundEffects, onCheckedChange = onSetSoundEffects)
                                }
                            }
                        }
                    }
                }
            }

            // Bottom navigation buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (slide > 0) {
                    Box(
                        modifier = Modifier
                            .weight(0.36f)
                            .height(50.dp)
                            .clip(RoundedCornerShape(15.dp))
                            .background(c.surface)
                            .border(0.5.dp, c.separator, RoundedCornerShape(15.dp))
                            .clickable { slide-- },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Back", color = c.ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(if (slide > 0) 0.64f else 1f)
                        .height(50.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(c.ink)
                        .clickable {
                            if (slide < 2) slide++ else onFinish()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (slide < 2) "Continue" else "Begin 2027",
                        color = if (c.isDark) Color.Black else Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun PillarLegendCard(
    title: String,
    weight: String,
    cap: String,
    swatch: Color,
    modifier: Modifier = Modifier
) {
    val c = TrackerTheme.colors
    GroupedCard(modifier = modifier) {
        Column(modifier = Modifier.padding(13.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(9.dp)
                        .height(9.dp)
                        .clip(CircleShape)
                        .background(swatch)
                )
                Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = c.ink)
            }
            Spacer(Modifier.height(6.dp))
            Text(weight, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = c.ink)
            Text(cap, fontSize = 11.5.sp, color = c.inkTertiary)
        }
    }
}
