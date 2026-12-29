package com.cadence.app.core.domain

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Pure, deterministic scoring and grading engine for Cadence.
 * Supports any calendar year (including leap years) with unrounded Double intermediates,
 * rounding only at presentation.
 */
object ScoringEngine {

    private val BASE_DAYS_IN_MONTH = intArrayOf(31, 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)

    val MONTH_NAMES = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )
    val MONTH_SHORT = listOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )

    fun isLeapYear(year: Int): Boolean =
        (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)

    fun daysInMonth(year: Int, monthIndex0: Int): Int =
        if (monthIndex0 == 1 && isLeapYear(year)) 29 else BASE_DAYS_IN_MONTH[monthIndex0]

    fun daysInYear(year: Int): Int = if (isLeapYear(year)) 366 else 365

    fun isoOf(year: Int, monthIndex0: Int, day: Int): String =
        "%04d-%02d-%02d".format(year, monthIndex0 + 1, day)

    fun yearMonthKey(year: Int, monthIndex0: Int): String =
        "%04d-%02d".format(year, monthIndex0 + 1)

    fun parseIso(iso: String): LocalDate = LocalDate.parse(iso)

    fun dayOfWeek(iso: String): DayOfWeek = LocalDate.parse(iso).dayOfWeek

    fun daysBetween(startIso: String, endIso: String): Int =
        LocalDate.parse(startIso).daysUntil(LocalDate.parse(endIso))

    private fun LocalDate.daysUntil(other: LocalDate): Int =
        (other.toEpochDays() - this.toEpochDays())

    fun shiftIso(iso: String, deltaDays: Int): String {
        val date = LocalDate.parse(iso)
        return if (deltaDays >= 0) {
            date.plus(DatePeriod(days = deltaDays)).toString()
        } else {
            date.minus(DatePeriod(days = -deltaDays)).toString()
        }
    }

    /**
     * Fixed monthly week blocks anchored on Day 1.
     * Non-leap Feb has 4 exact weeks (28 days); leap Feb has a 1-day Week 5.
     */
    fun monthWeeks(year: Int, monthIndex0: Int): List<WeekBlock> {
        val maxDay = daysInMonth(year, monthIndex0)
        return buildList {
            for (w in 0 until 5) {
                val startDay = w * 7 + 1
                if (startDay > maxDay) break
                val endDay = min(maxDay, startDay + 6)
                add(
                    WeekBlock(
                        index = w + 1,
                        startDay = startDay,
                        endDay = endDay,
                        days = endDay - startDay + 1,
                        startIso = isoOf(year, monthIndex0, startDay),
                        endIso = isoOf(year, monthIndex0, endDay)
                    )
                )
            }
        }
    }

    fun weekForDay(year: Int, monthIndex0: Int, day: Int): WeekBlock {
        val idx = ((day - 1) / 7) + 1
        return monthWeeks(year, monthIndex0).first { it.index == idx }
    }

    /**
     * Daily Pulse counts strictly the 8 daily habits. Monthly AI is NEVER included.
     */
    fun dailyPulse(logs: Map<String, Set<String>>, dateIso: String): Int {
        val completed = logs[dateIso] ?: return 0
        return CanonicalHabits.ALL.count { it.id in completed }
    }

    fun isGreenDay(logs: Map<String, Set<String>>, dateIso: String): Boolean =
        dailyPulse(logs, dateIso) >= 5

    fun countHabitLogs(
        logs: Map<String, Set<String>>,
        habitId: String,
        startIso: String,
        endIso: String
    ): Int {
        if (endIso < startIso) return 0
        val start = LocalDate.parse(startIso)
        val end = LocalDate.parse(endIso)
        var count = 0
        var cur = start
        while (cur <= end) {
            if (logs[cur.toString()]?.contains(habitId) == true) count++
            cur = cur.plus(DatePeriod(days = 1))
        }
        return count
    }

    fun countTotalDailyLogs(
        logs: Map<String, Set<String>>,
        startIso: String,
        endIso: String
    ): Int {
        if (endIso < startIso) return 0
        val start = LocalDate.parse(startIso)
        val end = LocalDate.parse(endIso)
        var total = 0
        var cur = start
        while (cur <= end) {
            total += dailyPulse(logs, cur.toString())
            cur = cur.plus(DatePeriod(days = 1))
        }
        return total
    }

    /**
     * Consecutive Green-Day streak across month and year boundaries; preserves streak if today is pending.
     */
    fun greenDayStreak(logs: Map<String, Set<String>>, todayIso: String): Int {
        var streak = 0
        var cursor = if (isGreenDay(logs, todayIso)) todayIso else shiftIso(todayIso, -1)
        var guard = 0
        while (guard < 10_000 && isGreenDay(logs, cursor)) {
            streak++
            cursor = shiftIso(cursor, -1)
            guard++
        }
        return streak
    }

    /**
     * Consecutive single-habit streak across month and year boundaries; preserves streak if refIso is pending.
     */
    fun habitStreak(logs: Map<String, Set<String>>, habitId: String, refIso: String): Int {
        var streak = 0
        var cursor = if (logs[refIso]?.contains(habitId) == true) refIso else shiftIso(refIso, -1)
        var guard = 0
        while (guard < 10_000 && logs[cursor]?.contains(habitId) == true) {
            streak++
            cursor = shiftIso(cursor, -1)
            guard++
        }
        return streak
    }

    /**
     * Strict priority-ordered 8-state pace-adjusted grading state machine.
     */
    fun resolveGrade(
        score: Double,
        expectedPace: Double,
        totalDailyTicks: Int,
        hasStarted: Boolean,
        hasEnded: Boolean,
        isSingleArea: Boolean,
        isWeek: Boolean
    ): GradeResult {
        if (!hasStarted) {
            return GradeResult("NOT_STARTED", "Not Started", "Upcoming", GradeTone.MUTED)
        }
        if (!isSingleArea && isWeek && hasEnded && totalDailyTicks == 0) {
            return GradeResult("MISSED_WEEK", "You Missed the Week", "Missed Wk", GradeTone.RED)
        }
        val rounded = score.roundToInt()
        return when {
            rounded >= 150 -> GradeResult("SUPERHUMAN", "Superhuman", "Superhuman", GradeTone.INDIGO)
            rounded >= 101 -> GradeResult("OVERACHIEVER", "Overachiever", "Overach.", GradeTone.GREEN)
            rounded == 100 -> GradeResult("TARGET_ACHIEVED", "Target Achieved", "Target", GradeTone.GREEN)
            rounded >= 75 -> GradeResult("STRONG", "Strong", "Strong", GradeTone.TEAL)
            score >= 0.50 * expectedPace -> GradeResult("ON_TRACK", "On Track", "On Track", GradeTone.AMBER)
            else -> GradeResult(
                code = "WORK_HARD",
                label = if (isSingleArea) "You Need to Work on This" else "You Need to Work Hard",
                shortLabel = if (isSingleArea) "Work on" else "Work Hard",
                tone = GradeTone.RED
            )
        }
    }

    fun evaluatePeriod(
        type: PeriodType,
        year: Int,
        monthIndex0: Int,
        weekIndex: Int?,
        logs: Map<String, Set<String>>,
        aiTicks: Set<String>,
        todayIso: String
    ): PeriodEvaluation {
        val (startIso, endIso, days) = if (type == PeriodType.WEEK) {
            val w = monthWeeks(year, monthIndex0).first { it.index == requireNotNull(weekIndex) }
            Triple(w.startIso, w.endIso, w.days)
        } else {
            val maxDay = daysInMonth(year, monthIndex0)
            Triple(isoOf(year, monthIndex0, 1), isoOf(year, monthIndex0, maxDay), maxDay)
        }

        val hasStarted = todayIso >= startIso
        val hasEnded = todayIso > endIso
        val elapsedDays = if (hasStarted) (daysBetween(startIso, todayIso) + 1).coerceIn(0, days) else 0
        val expectedPace = if (hasStarted) (elapsedDays.toDouble() / days.toDouble()) * 100.0 else 0.0

        // Clamp upper bound to todayIso so raw future logs can never leak into calculations
        val capEnd = if (endIso < todayIso) endIso else todayIso
        val totalDailyTicks = if (hasStarted) countTotalDailyLogs(logs, startIso, capEnd) else 0

        val habitStats = CanonicalHabits.ALL.associate { habit ->
            val ticks = if (hasStarted) countHabitLogs(logs, habit.id, startIso, capEnd) else 0
            val target = habit.weeklyTarget * (days.toDouble() / 7.0)
            val raw = if (target > 0.0) (ticks.toDouble() / target) * 100.0 else 0.0
            val pct = if (habit.isCapped) min(100.0, raw) else raw
            habit.id to HabitPeriodStat(
                habitId = habit.id,
                ticks = ticks,
                target = target,
                rawPct = raw,
                pct = pct,
                isCapped = habit.isCapped && raw > 100.0
            )
        }

        val mind = (habitStats.getValue("mind_walk").pct +
            habitStats.getValue("mind_attention").pct +
            habitStats.getValue("mind_reading").pct) / 3.0
        val body = (habitStats.getValue("body_fitness").pct +
            habitStats.getValue("body_sleep").pct +
            habitStats.getValue("body_food").pct) / 3.0
        val career = (habitStats.getValue("career_depth").pct +
            habitStats.getValue("career_breadth").pct) / 2.0

        val ym = yearMonthKey(year, monthIndex0)
        val aiTicked = ym in aiTicks && ym <= todayIso.take(7)
        val ai = if (aiTicked) 100.0 else 0.0

        val totalScore = if (type == PeriodType.WEEK) {
            (0.20 * mind + 0.20 * body + 0.50 * career) / 0.90
        } else {
            0.20 * mind + 0.20 * body + 0.50 * career + 0.10 * ai
        }

        var greenDays = 0
        var pulseSum = 0
        if (hasStarted) {
            var cur = LocalDate.parse(startIso)
            val end = LocalDate.parse(capEnd)
            while (cur <= end) {
                val p = dailyPulse(logs, cur.toString())
                pulseSum += p
                if (p >= 5) greenDays++
                cur = cur.plus(DatePeriod(days = 1))
            }
        }

        val areaScores = mapOf(
            Pillar.MIND to mind,
            Pillar.BODY to body,
            Pillar.CAREER to career,
            Pillar.AI to ai
        )
        val areaGrades = mapOf(
            Pillar.MIND to resolveGrade(mind, expectedPace, totalDailyTicks, hasStarted, hasEnded, true, false),
            Pillar.BODY to resolveGrade(body, expectedPace, totalDailyTicks, hasStarted, hasEnded, true, false),
            Pillar.CAREER to resolveGrade(career, expectedPace, totalDailyTicks, hasStarted, hasEnded, true, false),
            Pillar.AI to resolveGrade(ai, expectedPace, if (aiTicked) 1 else 0, hasStarted, hasEnded, true, false)
        )

        return PeriodEvaluation(
            type = type,
            year = year,
            monthIndex0 = monthIndex0,
            weekIndex = weekIndex,
            daysInPeriod = days,
            elapsedDays = elapsedDays,
            expectedPace = expectedPace,
            hasStarted = hasStarted,
            hasEnded = hasEnded,
            totalDailyTicks = totalDailyTicks,
            habitStats = habitStats,
            areaScores = areaScores,
            areaGrades = areaGrades,
            aiTicked = aiTicked,
            totalScore = totalScore,
            grade = resolveGrade(
                score = totalScore,
                expectedPace = expectedPace,
                totalDailyTicks = totalDailyTicks,
                hasStarted = hasStarted,
                hasEnded = hasEnded,
                isSingleArea = false,
                isWeek = type == PeriodType.WEEK
            ),
            greenDays = greenDays,
            avgPulse = if (elapsedDays > 0) pulseSum.toDouble() / elapsedDays.toDouble() else 0.0
        )
    }

    fun computeMonthPaceSeries(
        year: Int,
        monthIndex0: Int,
        logs: Map<String, Set<String>>,
        aiTicks: Set<String>,
        todayIso: String
    ): List<PacePoint> {
        val days = daysInMonth(year, monthIndex0)
        val startIso = isoOf(year, monthIndex0, 1)
        val ym = yearMonthKey(year, monthIndex0)
        val aiTicked = ym in aiTicks && ym <= todayIso.take(7)

        return buildList {
            for (d in 1..days) {
                val iso = isoOf(year, monthIndex0, d)
                if (iso > todayIso) break
                val pcts = CanonicalHabits.ALL.associate { habit ->
                    val ticks = countHabitLogs(logs, habit.id, startIso, iso)
                    val target = habit.weeklyTarget * (days.toDouble() / 7.0)
                    val raw = (ticks.toDouble() / target) * 100.0
                    habit.id to (if (habit.isCapped) min(100.0, raw) else raw)
                }
                val mind = (pcts.getValue("mind_walk") + pcts.getValue("mind_attention") + pcts.getValue("mind_reading")) / 3.0
                val body = (pcts.getValue("body_fitness") + pcts.getValue("body_sleep") + pcts.getValue("body_food")) / 3.0
                val career = (pcts.getValue("career_depth") + pcts.getValue("career_breadth")) / 2.0
                val actual = 0.20 * mind + 0.20 * body + 0.50 * career + (if (aiTicked) 10.0 else 0.0)
                add(PacePoint(day = d, actualScore = actual, expectedPace = (d.toDouble() / days.toDouble()) * 100.0))
            }
        }
    }

    fun evaluateYear(
        year: Int,
        logs: Map<String, Set<String>>,
        aiTicks: Set<String>,
        aiTools: List<AiToolItem> = emptyList(),
        todayIso: String
    ): YearEvaluation {
        val months = (0 until 12).map { m ->
            evaluatePeriod(PeriodType.MONTH, year, m, null, logs, aiTicks, todayIso)
        }
        val areaScores = mapOf(
            Pillar.MIND to months.sumOf { it.areaScores.getValue(Pillar.MIND) } / 12.0,
            Pillar.BODY to months.sumOf { it.areaScores.getValue(Pillar.BODY) } / 12.0,
            Pillar.CAREER to months.sumOf { it.areaScores.getValue(Pillar.CAREER) } / 12.0,
            Pillar.AI to months.sumOf { it.areaScores.getValue(Pillar.AI) } / 12.0
        )
        val habitAverages = CanonicalHabits.ALL.associate { habit ->
            habit.id to (months.sumOf { it.habitStats.getValue(habit.id).pct } / 12.0)
        }
        val total = months.sumOf { it.totalScore } / 12.0
        val yearStartIso = isoOf(year, 0, 1)
        val yearEndIso = isoOf(year, 11, 31)
        val totalDaysInYear = daysInYear(year)
        val startedAny = todayIso >= yearStartIso
        val hasEnded = todayIso > yearEndIso
        val elapsedY = if (startedAny) (daysBetween(yearStartIso, todayIso) + 1).coerceIn(0, totalDaysInYear) else 0
        val yearPace = (elapsedY.toDouble() / totalDaysInYear.toDouble()) * 100.0

        return YearEvaluation(
            year = year,
            months = months,
            areaScores = areaScores,
            habitAverages = habitAverages,
            totalScore = total,
            grade = resolveGrade(total, yearPace, if (startedAny) 1 else 0, startedAny, hasEnded, false, false),
            aiMonthsDone = months.count { it.aiTicked },
            arsenalCount = aiTools.count { it.status == AiToolStatus.ARSENAL && it.yearMonth.startsWith("%04d-".format(year)) },
            activeMonths = months.count { it.hasStarted },
            elapsedDaysOfYear = elapsedY,
            daysInYear = totalDaysInYear
        )
    }

    fun formatSignedDelta(delta: Double): String {
        val r = delta.roundToInt()
        return if (r >= 0) "+$r%" else "$r%"
    }
}
