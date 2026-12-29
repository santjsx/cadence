package com.cadence.app.widget

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.cadence.app.MainActivity
import com.cadence.app.core.data.local.TrackerDatabase
import com.cadence.app.core.domain.PeriodType
import com.cadence.app.core.domain.ScoringEngine
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.runBlocking
import kotlin.math.roundToInt

@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntryPoint {
    fun database(): TrackerDatabase
}

data class WidgetSnapshot(
    val dateLabel: String,
    val pulse: Int,
    val weekIndex: Int,
    val monthPct: Int,
    val weekDots: List<Boolean> // true = green day
)

private fun loadSnapshot(context: Context): WidgetSnapshot = runBlocking {
    val db = EntryPointAccessors.fromApplication(context.applicationContext, WidgetEntryPoint::class.java).database()
    val dao = db.trackerDao()
    val logs = dao.getCompletedLogsSnapshot().groupBy { it.dateIso }.mapValues { (_, v) -> v.map { it.habitId }.toSet() }
    val aiTicks = dao.getCompletedAiTicksSnapshot().map { it.yearMonth }.toSet()
    val todayIso = java.time.LocalDate.now().toString()
    val parsed = ScoringEngine.parseIso(todayIso)
    val year = parsed.year
    val m0 = parsed.monthNumber - 1
    val wk = ScoringEngine.weekForDay(year, m0, parsed.dayOfMonth)
    val monthEval = ScoringEngine.evaluatePeriod(PeriodType.MONTH, year, m0, null, logs, aiTicks, todayIso)
    val dots = (wk.startDay..wk.endDay).map { day ->
        val iso = ScoringEngine.isoOf(year, m0, day)
        iso <= todayIso && ScoringEngine.isGreenDay(logs, iso)
    }
    WidgetSnapshot(
        dateLabel = "${ScoringEngine.MONTH_SHORT[m0]} ${parsed.dayOfMonth}",
        pulse = ScoringEngine.dailyPulse(logs, todayIso),
        weekIndex = wk.index,
        monthPct = monthEval.totalScore.roundToInt(),
        weekDots = dots
    )
}

object WidgetUpdater {
    suspend fun updateAll(context: Context) {
        runCatching { SmallPulseWidget().updateAll(context) }
        runCatching { MediumWeekWidget().updateAll(context) }
    }
}

class SmallPulseWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snap = loadSnapshot(context)
        val green = snap.pulse >= 5
        provideContent {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(if (green) Color(0xFF0E1D13) else Color(0xFF141416))
                    .clickable(actionStartActivity<MainActivity>())
                    .padding(14.dp),
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = snap.dateLabel.uppercase(),
                    style = TextStyle(color = ColorProvider(Color(0xFF9A9AA2)), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                )
                Spacer(GlanceModifier.defaultWeight())
                Column {
                    Text(
                        text = "${snap.pulse} / 8",
                        style = TextStyle(
                            color = ColorProvider(if (green) Color(0xFF34D960) else Color(0xFFF5F5F7)),
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = if (green) "Green Day" else "${5 - snap.pulse} left",
                        style = TextStyle(color = ColorProvider(Color(0xFFB5B5BD)), fontSize = 12.sp)
                    )
                }
            }
        }
    }
}

class MediumWeekWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snap = loadSnapshot(context)
        provideContent {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(Color(0xFF141416))
                    .clickable(actionStartActivity<MainActivity>())
                    .padding(16.dp),
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "WEEK ${snap.weekIndex} · ${snap.dateLabel.uppercase()}",
                        style = TextStyle(color = ColorProvider(Color(0xFF9A9AA2)), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    )
                    Spacer(GlanceModifier.defaultWeight())
                    Text(
                        text = "${snap.monthPct}%",
                        style = TextStyle(color = ColorProvider(Color(0xFF34D960)), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    )
                }
                Spacer(GlanceModifier.defaultWeight())
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.Start
                ) {
                    snap.weekDots.forEach { isG ->
                        Box(
                            modifier = GlanceModifier
                                .size(20.dp)
                                .background(if (isG) Color(0xFF30D158) else Color(0xFF28282E))
                        ) {}
                        Spacer(GlanceModifier.width(6.dp))
                    }
                }
                Spacer(GlanceModifier.defaultWeight())
                Text(
                    text = "${snap.pulse}/8 today · Tap to check in",
                    style = TextStyle(color = ColorProvider(Color(0xFFB5B5BD)), fontSize = 12.sp)
                )
            }
        }
    }
}

class SmallPulseWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SmallPulseWidget()
}

class MediumWeekWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MediumWeekWidget()
}
