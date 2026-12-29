package com.tracker2027

import com.tracker2027.core.domain.AiToolItem
import com.tracker2027.core.domain.AiToolStatus
import com.tracker2027.core.domain.CanonicalHabits
import com.tracker2027.core.domain.DemoPreset
import com.tracker2027.core.domain.PeriodType
import com.tracker2027.core.domain.Pillar
import com.tracker2027.core.domain.ScoringEngine
import com.tracker2027.core.domain.SeedPresets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.roundToInt

class ScoringEngineTest {

    private val allHabitIds = CanonicalHabits.ALL.map { it.id }.toSet()

    private fun fillDays(startDay: Int, endDay: Int, monthIndex0: Int, habits: Set<String> = allHabitIds): Map<String, Set<String>> {
        val map = mutableMapOf<String, Set<String>>()
        for (d in startDay..endDay) {
            map[ScoringEngine.isoOf(2027, monthIndex0, d)] = habits
        }
        return map
    }

    @Test
    fun calendar2027Has365DaysAndNonLeapFeb() {
        assertEquals(365, ScoringEngine.DAYS_IN_MONTH_2027.sum())
        assertEquals(28, ScoringEngine.DAYS_IN_MONTH_2027[1])
        val febWeeks = ScoringEngine.monthWeeks(1)
        assertEquals(4, febWeeks.size)
        assertEquals(28, febWeeks.last().endDay)
    }

    @Test
    fun aprilWeek5Is2DaysAndAppliesProRataCapping() {
        val aprWeeks = ScoringEngine.monthWeeks(3)
        assertEquals(5, aprWeeks.size)
        assertEquals(2, aprWeeks[4].days)

        // Log both days of April Week 5 (Apr 29 & 30) for Fitness (3/wk uncapped) and Walk (7/wk capped)
        val logs = fillDays(29, 30, 3, setOf("body_fitness", "mind_walk"))
        val eval = ScoringEngine.evaluatePeriod(PeriodType.WEEK, 3, 5, logs, emptySet(), "2027-04-30")

        val fit = eval.habitStats.getValue("body_fitness")
        // Target = 3 * 2 / 7 = 6/7; rawPct = 2 / (6/7) * 100 = 233.333...%;
        // Wait: 1 tick -> 1 / (6/7) = 116.6667%
        val oneTickLogs = mapOf("2027-04-29" to setOf("body_fitness", "mind_walk"))
        val oneEval = ScoringEngine.evaluatePeriod(PeriodType.WEEK, 3, 5, oneTickLogs, emptySet(), "2027-04-30")
        assertEquals(3.0 * (2.0 / 7.0), oneEval.habitStats.getValue("body_fitness").target, 1e-9)
        assertEquals(116.6666667, oneEval.habitStats.getValue("body_fitness").pct, 1e-4)
        assertFalse(oneEval.habitStats.getValue("body_fitness").isCapped)

        // 2 ticks of Walk = 2 / 2 = 100%, capped even if hypothetically exceeded
        assertEquals(2.0, eval.habitStats.getValue("mind_walk").target, 1e-9)
        assertEquals(100.0, eval.habitStats.getValue("mind_walk").pct, 1e-6)
        assertEquals(233.3333333, fit.pct, 1e-4)
    }

    @Test
    fun janWeek5Is3Days() {
        val janWeeks = ScoringEngine.monthWeeks(0)
        assertEquals(5, janWeeks.size)
        assertEquals(3, janWeeks[4].days)
        assertEquals(29, janWeeks[4].startDay)
        assertEquals(31, janWeeks[4].endDay)
    }

    @Test
    fun theoreticalMaxScoreWithAll7DaysAndAiIs186Point72() {
        val logs = fillDays(1, 7, 0, allHabitIds)
        val eval = ScoringEngine.evaluatePeriod(PeriodType.MONTH, 0, null, emptyMap(), emptySet(), "2027-01-31")
        assertEquals("WORK_HARD", eval.grade.code)

        // Full 31 days in January (every habit every day) + AI tick
        val fullJan = fillDays(1, 31, 0, allHabitIds)
        val maxEval = ScoringEngine.evaluatePeriod(PeriodType.MONTH, 0, null, fullJan, setOf("2027-01"), "2027-01-31")
        // Mind capped 100%; Body = (7/3 + 7/5 + 7/5)/3 * 100 = 171.111...%;
        // Career = (7/5 + 7/2)/2 * 100 = 245%; AI = 100%.
        // Total = 0.2*100 + 0.2*171.1111 + 0.5*245 + 0.1*100 = 186.7222%
        assertEquals(186.72, maxEval.totalScore, 0.02)
        assertEquals("SUPERHUMAN", maxEval.grade.code)
    }

    @Test
    fun superhumanMonthWithoutAiStillShowsRedAiAreaAlert() {
        val bundle = SeedPresets.build(DemoPreset.SUPERHUMAN)
        val eval = ScoringEngine.evaluatePeriod(
            PeriodType.MONTH, 0, null, bundle.logs, bundle.aiTicks, bundle.suggestedTodayIso ?: "2027-01-31"
        )
        assertEquals("SUPERHUMAN", eval.grade.code)
        assertFalse(eval.aiTicked)
        assertEquals("WORK_HARD", eval.areaGrades.getValue(Pillar.AI).code)
        assertEquals("You Need to Work on This", eval.areaGrades.getValue(Pillar.AI).label)
    }

    @Test
    fun missedWeekTakesPriorityEvenWhenMonthlyAiIsTicked() {
        val eval = ScoringEngine.evaluatePeriod(
            PeriodType.WEEK, 0, 1, emptyMap(), setOf("2027-01"), "2027-01-19"
        )
        assertEquals("MISSED_WEEK", eval.grade.code)
        assertEquals("You Missed the Week", eval.grade.label)
        assertEquals(0, eval.totalDailyTicks)
    }

    @Test
    fun dailyPulseNeverIncludesMonthlyAi() {
        val pulse = ScoringEngine.dailyPulse(emptyMap(), "2027-01-10")
        assertEquals(0, pulse)
        val logs = mapOf("2027-01-10" to setOf("mind_walk", "ai_monthly"))
        assertEquals(1, ScoringEngine.dailyPulse(logs, "2027-01-10"))
    }

    @Test
    fun greenDayThresholdIs5Of8() {
        val four = setOf("mind_walk", "mind_attention", "mind_reading", "body_fitness")
        val five = four + "career_depth"
        val logs = mapOf("2027-01-10" to four, "2027-01-11" to five)
        assertFalse(ScoringEngine.isGreenDay(logs, "2027-01-10"))
        assertTrue(ScoringEngine.isGreenDay(logs, "2027-01-11"))
    }

    @Test
    fun greenDayStreakCrossesMonthBoundaryAndPreservesPendingToday() {
        val five = setOf("mind_walk", "mind_attention", "mind_reading", "body_fitness", "career_depth")
        val logs = mapOf(
            "2027-01-30" to five,
            "2027-01-31" to five,
            "2027-02-01" to five
        )
        // Today Feb 2 is still pending -> streak preserved at 3
        assertEquals(3, ScoringEngine.greenDayStreak(logs, "2027-02-02"))
        // If Feb 2 is missed and today is Feb 3 -> streak broken to 0
        assertEquals(0, ScoringEngine.greenDayStreak(logs, "2027-02-03"))
        // If Feb 2 is completed -> streak becomes 4
        assertEquals(4, ScoringEngine.greenDayStreak(logs + ("2027-02-02" to five), "2027-02-02"))
    }

    @Test
    fun habitStreakCountsConsecutiveDaysAndPreservesPendingToday() {
        val logs = mapOf(
            "2027-01-17" to setOf("mind_walk"),
            "2027-01-18" to setOf("mind_walk")
        )
        assertEquals(2, ScoringEngine.habitStreak(logs, "mind_walk", "2027-01-19"))
        assertEquals(3, ScoringEngine.habitStreak(logs + ("2027-01-19" to setOf("mind_walk")), "mind_walk", "2027-01-19"))
        assertEquals(0, ScoringEngine.habitStreak(logs, "mind_walk", "2027-01-20"))
    }

    @Test
    fun gradeRoundingBoundariesMatchBlueprint() {
        assertEquals("WORK_HARD", ScoringEngine.resolveGrade(74.4, 150.0, 1, true, false, false, false).code)
        assertEquals("STRONG", ScoringEngine.resolveGrade(74.5, 100.0, 1, true, false, false, false).code)
        assertEquals("TARGET_ACHIEVED", ScoringEngine.resolveGrade(99.5, 100.0, 1, true, false, false, false).code)
        assertEquals("TARGET_ACHIEVED", ScoringEngine.resolveGrade(100.4, 100.0, 1, true, false, false, false).code)
        assertEquals("OVERACHIEVER", ScoringEngine.resolveGrade(100.5, 100.0, 1, true, false, false, false).code)
        assertEquals("OVERACHIEVER", ScoringEngine.resolveGrade(149.4, 100.0, 1, true, false, false, false).code)
        assertEquals("SUPERHUMAN", ScoringEngine.resolveGrade(149.5, 100.0, 1, true, false, false, false).code)
        assertEquals("ON_TRACK", ScoringEngine.resolveGrade(30.0, 60.0, 1, true, false, false, false).code)
        assertEquals("WORK_HARD", ScoringEngine.resolveGrade(29.9, 60.0, 1, true, false, false, false).code)
    }

    @Test
    fun futurePeriodReturnsNotStartedAndClampsRawFutureLogs() {
        val rawLogs = mapOf(
            "2027-01-10" to setOf("mind_walk"),
            "2027-01-25" to allHabitIds, // future leak test
            "2027-05-01" to allHabitIds  // future month test
        )
        val janEval = ScoringEngine.evaluatePeriod(PeriodType.MONTH, 0, null, rawLogs, setOf("2027-02"), "2027-01-19")
        assertEquals(1, janEval.totalDailyTicks)
        assertEquals(1, janEval.habitStats.getValue("mind_walk").ticks)

        val febEval = ScoringEngine.evaluatePeriod(PeriodType.MONTH, 1, null, rawLogs, setOf("2027-02"), "2027-01-19")
        assertFalse(febEval.hasStarted)
        assertFalse(febEval.aiTicked)
        assertEquals("NOT_STARTED", febEval.grade.code)
        assertEquals(0.0, febEval.totalScore, 1e-9)
    }

    @Test
    fun paceCurveEndsAtTodayAndMatchesEvaluatePeriodExactly() {
        val rawLogs = mapOf(
            "2027-01-02" to allHabitIds,
            "2027-01-10" to setOf("career_depth", "body_fitness", "mind_walk"),
            "2027-01-19" to setOf("career_depth", "mind_reading"),
            "2027-01-28" to allHabitIds // should be ignored
        )
        val series = ScoringEngine.computeMonthPaceSeries(0, rawLogs, setOf("2027-01"), "2027-01-19")
        val eval = ScoringEngine.evaluatePeriod(PeriodType.MONTH, 0, null, rawLogs, setOf("2027-01"), "2027-01-19")
        assertEquals(19, series.size)
        assertEquals(eval.totalScore, series.last().actualScore, 1e-9)
        assertEquals(eval.expectedPace, series.last().expectedPace, 1e-9)
    }

    @Test
    fun yearScoreIsExactAverageOfTwelveMonthsAndNullSafeTools() {
        val logs = fillDays(1, 31, 0, allHabitIds)
        val tools = listOf(
            AiToolItem("1", "2027-01", "Claude Code", "Coding", AiToolStatus.ARSENAL, "", "2027-01-01T00:00:00Z")
        )
        val yr = ScoringEngine.evaluateYear(logs, setOf("2027-01"), tools, "2027-01-31")
        val janScore = yr.months[0].totalScore
        assertEquals(janScore / 12.0, yr.totalScore, 1e-9)
        assertEquals(1, yr.aiMonthsDone)
        assertEquals(1, yr.arsenalCount)
        assertEquals(1, yr.activeMonths)
        assertEquals(31, yr.elapsedDaysOfYear)

        // Default empty tools list works without error
        val yrEmpty = ScoringEngine.evaluateYear(emptyMap(), emptySet(), todayIso = "2027-01-19")
        assertEquals(0, yrEmpty.arsenalCount)
        assertEquals(0.0, yrEmpty.totalScore, 1e-9)
    }

    @Test
    fun weeklyScoreNormalizesOverZeroPointNineAndExcludesAi() {
        // Every daily pillar at 100% -> weekly = (20+20+50)/0.9 = 100%
        val logs = mapOf(
            "2027-01-01" to allHabitIds,
            "2027-01-02" to allHabitIds,
            "2027-01-03" to setOf("mind_walk", "mind_attention", "mind_reading", "body_fitness", "body_sleep", "body_food", "career_depth"),
            "2027-01-04" to setOf("mind_walk", "mind_attention", "mind_reading", "body_sleep", "body_food", "career_depth"),
            "2027-01-05" to setOf("mind_walk", "mind_attention", "mind_reading", "body_sleep", "body_food", "career_depth"),
            "2027-01-06" to setOf("mind_walk", "mind_attention", "mind_reading"),
            "2027-01-07" to setOf("mind_walk", "mind_attention", "mind_reading")
        )
        val noAi = ScoringEngine.evaluatePeriod(PeriodType.WEEK, 0, 1, logs, emptySet(), "2027-01-07")
        val withAi = ScoringEngine.evaluatePeriod(PeriodType.WEEK, 0, 1, logs, setOf("2027-01"), "2027-01-07")
        assertEquals(noAi.totalScore, withAi.totalScore, 1e-9)
        assertEquals(100, withAi.totalScore.roundToInt())
    }

    @Test
    fun missedPresetProducesMissedWeek() {
        val bundle = SeedPresets.build(DemoPreset.MISSED)
        val eval = ScoringEngine.evaluatePeriod(
            PeriodType.WEEK, 0, 1, bundle.logs, bundle.aiTicks, bundle.suggestedTodayIso ?: "2027-01-19"
        )
        assertEquals("MISSED_WEEK", eval.grade.code)
    }

    @Test
    fun formatSignedDeltaHandlesPositiveZeroNegative() {
        assertEquals("+12%", ScoringEngine.formatSignedDelta(12.2))
        assertEquals("+0%", ScoringEngine.formatSignedDelta(0.0))
        assertEquals("-8%", ScoringEngine.formatSignedDelta(-8.4))
    }
}
