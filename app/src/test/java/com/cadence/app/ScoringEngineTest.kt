package com.cadence.app

import com.cadence.app.core.domain.AiToolItem
import com.cadence.app.core.domain.AiToolStatus
import com.cadence.app.core.domain.CanonicalHabits
import com.cadence.app.core.domain.DemoPreset
import com.cadence.app.core.domain.PeriodType
import com.cadence.app.core.domain.Pillar
import com.cadence.app.core.domain.ScoringEngine
import com.cadence.app.core.domain.SeedPresets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.roundToInt

class ScoringEngineTest {

    private val allHabitIds = CanonicalHabits.ALL.map { it.id }.toSet()

    private fun fillDays(
        year: Int,
        startDay: Int,
        endDay: Int,
        monthIndex0: Int,
        habits: Set<String> = allHabitIds
    ): Map<String, Set<String>> {
        val map = mutableMapOf<String, Set<String>>()
        for (d in startDay..endDay) {
            map[ScoringEngine.isoOf(year, monthIndex0, d)] = habits
        }
        return map
    }

    @Test
    fun supportsNonLeapAndLeapYearsAccurately() {
        assertFalse(ScoringEngine.isLeapYear(2026))
        assertFalse(ScoringEngine.isLeapYear(2027))
        assertTrue(ScoringEngine.isLeapYear(2028))

        assertEquals(365, ScoringEngine.daysInYear(2027))
        assertEquals(28, ScoringEngine.daysInMonth(2027, 1))
        assertEquals(4, ScoringEngine.monthWeeks(2027, 1).size)
        assertEquals(28, ScoringEngine.monthWeeks(2027, 1).last().endDay)

        assertEquals(366, ScoringEngine.daysInYear(2028))
        assertEquals(29, ScoringEngine.daysInMonth(2028, 1))
        assertEquals(5, ScoringEngine.monthWeeks(2028, 1).size)
        assertEquals(1, ScoringEngine.monthWeeks(2028, 1).last().days)
    }

    @Test
    fun aprilWeek5Is2DaysAndAppliesProRataCapping() {
        val aprWeeks = ScoringEngine.monthWeeks(2027, 3)
        assertEquals(5, aprWeeks.size)
        assertEquals(2, aprWeeks[4].days)

        val logs = fillDays(2027, 29, 30, 3, setOf("body_fitness", "mind_walk"))
        val eval = ScoringEngine.evaluatePeriod(PeriodType.WEEK, 2027, 3, 5, logs, emptySet(), "2027-04-30")

        val fit = eval.habitStats.getValue("body_fitness")
        val oneTickLogs = mapOf("2027-04-29" to setOf("body_fitness", "mind_walk"))
        val oneEval = ScoringEngine.evaluatePeriod(PeriodType.WEEK, 2027, 3, 5, oneTickLogs, emptySet(), "2027-04-30")
        assertEquals(3.0 * (2.0 / 7.0), oneEval.habitStats.getValue("body_fitness").target, 1e-9)
        assertEquals(116.6666667, oneEval.habitStats.getValue("body_fitness").pct, 1e-4)
        assertFalse(oneEval.habitStats.getValue("body_fitness").isCapped)

        assertEquals(2.0, eval.habitStats.getValue("mind_walk").target, 1e-9)
        assertEquals(100.0, eval.habitStats.getValue("mind_walk").pct, 1e-6)
        assertEquals(233.3333333, fit.pct, 1e-4)
    }

    @Test
    fun janWeek5Is3Days() {
        val janWeeks = ScoringEngine.monthWeeks(2026, 0)
        assertEquals(5, janWeeks.size)
        assertEquals(3, janWeeks[4].days)
        assertEquals(29, janWeeks[4].startDay)
        assertEquals(31, janWeeks[4].endDay)
    }

    @Test
    fun theoreticalMaxScoreWithAll7DaysAndAiIs186Point72() {
        val emptyEval = ScoringEngine.evaluatePeriod(PeriodType.MONTH, 2027, 0, null, emptyMap(), emptySet(), "2027-01-31")
        assertEquals("WORK_HARD", emptyEval.grade.code)

        val fullJan = fillDays(2027, 1, 31, 0, allHabitIds)
        val maxEval = ScoringEngine.evaluatePeriod(PeriodType.MONTH, 2027, 0, null, fullJan, setOf("2027-01"), "2027-01-31")
        assertEquals(186.72, maxEval.totalScore, 0.02)
        assertEquals("SUPERHUMAN", maxEval.grade.code)
    }

    @Test
    fun superhumanMonthWithoutAiStillShowsRedAiAreaAlert() {
        val bundle = SeedPresets.build(DemoPreset.SUPERHUMAN, 2028)
        val eval = ScoringEngine.evaluatePeriod(
            PeriodType.MONTH, 2028, 0, null, bundle.logs, bundle.aiTicks, bundle.suggestedTodayIso ?: "2028-01-31"
        )
        assertEquals("SUPERHUMAN", eval.grade.code)
        assertFalse(eval.aiTicked)
        assertEquals("WORK_HARD", eval.areaGrades.getValue(Pillar.AI).code)
        assertEquals("You Need to Work on This", eval.areaGrades.getValue(Pillar.AI).label)
    }

    @Test
    fun missedWeekTakesPriorityEvenWhenMonthlyAiIsTicked() {
        val eval = ScoringEngine.evaluatePeriod(
            PeriodType.WEEK, 2027, 0, 1, emptyMap(), setOf("2027-01"), "2027-01-19"
        )
        assertEquals("MISSED_WEEK", eval.grade.code)
        assertEquals("You Missed the Week", eval.grade.label)
        assertEquals(0, eval.totalDailyTicks)
    }

    @Test
    fun dailyPulseNeverIncludesMonthlyAi() {
        assertEquals(0, ScoringEngine.dailyPulse(emptyMap(), "2027-01-10"))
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
    fun greenDayStreakCrossesMonthAndYearBoundariesAndPreservesPendingToday() {
        val five = setOf("mind_walk", "mind_attention", "mind_reading", "body_fitness", "career_depth")
        val logs = mapOf(
            "2026-12-30" to five,
            "2026-12-31" to five,
            "2027-01-01" to five,
            "2027-01-02" to five
        )
        // Jan 3 pending -> streak preserved across year boundary at 4
        assertEquals(4, ScoringEngine.greenDayStreak(logs, "2027-01-03"))
        assertEquals(0, ScoringEngine.greenDayStreak(logs, "2027-01-04"))
        assertEquals(5, ScoringEngine.greenDayStreak(logs + ("2027-01-03" to five), "2027-01-03"))
    }

    @Test
    fun habitStreakCountsConsecutiveDaysAcrossYearBoundary() {
        val logs = mapOf(
            "2026-12-31" to setOf("mind_walk"),
            "2027-01-01" to setOf("mind_walk")
        )
        assertEquals(2, ScoringEngine.habitStreak(logs, "mind_walk", "2027-01-02"))
        assertEquals(3, ScoringEngine.habitStreak(logs + ("2027-01-02" to setOf("mind_walk")), "mind_walk", "2027-01-02"))
        assertEquals(0, ScoringEngine.habitStreak(logs, "mind_walk", "2027-01-03"))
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
            "2027-01-25" to allHabitIds,
            "2027-05-01" to allHabitIds
        )
        val janEval = ScoringEngine.evaluatePeriod(PeriodType.MONTH, 2027, 0, null, rawLogs, setOf("2027-02"), "2027-01-19")
        assertEquals(1, janEval.totalDailyTicks)
        assertEquals(1, janEval.habitStats.getValue("mind_walk").ticks)

        val febEval = ScoringEngine.evaluatePeriod(PeriodType.MONTH, 2027, 1, null, rawLogs, setOf("2027-02"), "2027-01-19")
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
            "2027-01-28" to allHabitIds
        )
        val series = ScoringEngine.computeMonthPaceSeries(2027, 0, rawLogs, setOf("2027-01"), "2027-01-19")
        val eval = ScoringEngine.evaluatePeriod(PeriodType.MONTH, 2027, 0, null, rawLogs, setOf("2027-01"), "2027-01-19")
        assertEquals(19, series.size)
        assertEquals(eval.totalScore, series.last().actualScore, 1e-9)
        assertEquals(eval.expectedPace, series.last().expectedPace, 1e-9)
    }

    @Test
    fun yearScoreIsExactAverageOfTwelveMonthsAndFiltersToolsByYear() {
        val logs = fillDays(2028, 1, 31, 0, allHabitIds)
        val tools = listOf(
            AiToolItem("1", "2028-01", "Claude Code", "Coding", AiToolStatus.ARSENAL, "", "2028-01-01T00:00:00Z"),
            AiToolItem("2", "2027-01", "Old Tool", "Coding", AiToolStatus.ARSENAL, "", "2027-01-01T00:00:00Z")
        )
        val yr = ScoringEngine.evaluateYear(2028, logs, setOf("2028-01"), tools, "2028-01-31")
        assertEquals(yr.months[0].totalScore / 12.0, yr.totalScore, 1e-9)
        assertEquals(1, yr.aiMonthsDone)
        assertEquals(1, yr.arsenalCount)
        assertEquals(1, yr.activeMonths)
        assertEquals(31, yr.elapsedDaysOfYear)
        assertEquals(366, yr.daysInYear)

        val yrEmpty = ScoringEngine.evaluateYear(2029, emptyMap(), emptySet(), todayIso = "2029-01-19")
        assertEquals(0, yrEmpty.arsenalCount)
        assertEquals(0.0, yrEmpty.totalScore, 1e-9)
    }

    @Test
    fun weeklyScoreNormalizesOverZeroPointNineAndExcludesAi() {
        val logs = mapOf(
            "2027-01-01" to allHabitIds,
            "2027-01-02" to allHabitIds,
            "2027-01-03" to setOf("mind_walk", "mind_attention", "mind_reading", "body_fitness", "body_sleep", "body_food", "career_depth"),
            "2027-01-04" to setOf("mind_walk", "mind_attention", "mind_reading", "body_sleep", "body_food", "career_depth"),
            "2027-01-05" to setOf("mind_walk", "mind_attention", "mind_reading", "body_sleep", "body_food", "career_depth"),
            "2027-01-06" to setOf("mind_walk", "mind_attention", "mind_reading"),
            "2027-01-07" to setOf("mind_walk", "mind_attention", "mind_reading")
        )
        val noAi = ScoringEngine.evaluatePeriod(PeriodType.WEEK, 2027, 0, 1, logs, emptySet(), "2027-01-07")
        val withAi = ScoringEngine.evaluatePeriod(PeriodType.WEEK, 2027, 0, 1, logs, setOf("2027-01"), "2027-01-07")
        assertEquals(noAi.totalScore, withAi.totalScore, 1e-9)
        assertEquals(100, withAi.totalScore.roundToInt())
    }

    @Test
    fun missedPresetProducesMissedWeekForAnyYear() {
        val bundle = SeedPresets.build(DemoPreset.MISSED, 2029)
        val eval = ScoringEngine.evaluatePeriod(
            PeriodType.WEEK, 2029, 0, 1, bundle.logs, bundle.aiTicks, bundle.suggestedTodayIso ?: "2029-01-19"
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
