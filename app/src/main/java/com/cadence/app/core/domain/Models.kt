package com.cadence.app.core.domain

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

@Serializable
enum class Pillar(
    val displayName: String,
    val weight: Double,
    val capLabel: String
) {
    MIND("Mind", 0.20, "Capped 100%"),
    BODY("Body", 0.20, "Uncapped"),
    CAREER("Career", 0.50, "Uncapped"),
    AI("AI", 0.10, "Monthly");

    companion object {
        val dailyPillars: List<Pillar> = listOf(MIND, BODY, CAREER)
    }
}

@Serializable
@Immutable
data class HabitDefinition(
    val id: String,
    val pillar: Pillar,
    val title: String,
    val shortTitle: String,
    val weeklyTarget: Int,
    val isCapped: Boolean,
    val coachingNote: String,
    val coachingDetail: String,
    val externalLabel: String? = null,
    val externalUrl: String? = null,
    val sortOrder: Int
)

object CanonicalHabits {
    val ALL: List<HabitDefinition> = listOf(
        HabitDefinition(
            id = "mind_walk",
            pillar = Pillar.MIND,
            title = "20-min Walk",
            shortTitle = "Walk",
            weeklyTarget = 7,
            isCapped = true,
            coachingNote = "Close laptop and books, and take a 20-min walk.",
            coachingDetail = "Daily sunlight and unhurried movement clear cognitive noise and steady baseline energy.",
            sortOrder = 0
        ),
        HabitDefinition(
            id = "mind_attention",
            pillar = Pillar.MIND,
            title = "Attention",
            shortTitle = "Attention",
            weeklyTarget = 7,
            isCapped = true,
            coachingNote = "Train distraction-free focus (e.g., Matiks).",
            coachingDetail = "Brief daily focus sprints strengthen sustained attention against passive scrolling.",
            externalLabel = "Matiks",
            externalUrl = "https://www.matiks.in/",
            sortOrder = 1
        ),
        HabitDefinition(
            id = "mind_reading",
            pillar = Pillar.MIND,
            title = "Reading",
            shortTitle = "Reading",
            weeklyTarget = 7,
            isCapped = true,
            coachingNote = "10 pages/day compounds to 3,000+ pages/year.",
            coachingDetail = "Ten honest pages nightly beats sporadic marathons.",
            sortOrder = 2
        ),
        HabitDefinition(
            id = "body_fitness",
            pillar = Pillar.BODY,
            title = "Fitness",
            shortTitle = "Fitness",
            weeklyTarget = 3,
            isCapped = false,
            coachingNote = "Move every day, even 20 mins; consistency wins.",
            coachingDetail = "3 sessions/week hits 100%. Extra sessions compound into uncapped Superhuman credit.",
            sortOrder = 3
        ),
        HabitDefinition(
            id = "body_sleep",
            pillar = Pillar.BODY,
            title = "Sleep",
            shortTitle = "Sleep",
            weeklyTarget = 5,
            isCapped = false,
            coachingNote = "Go to bed on time to fix energy, mood, focus.",
            coachingDetail = "Consistent bedtime is the quiet multiplier behind Career Depth and emotional steadiness.",
            sortOrder = 4
        ),
        HabitDefinition(
            id = "body_food",
            pillar = Pillar.BODY,
            title = "Food",
            shortTitle = "Food",
            weeklyTarget = 5,
            isCapped = false,
            coachingNote = "Avoid food you know is bad for you.",
            coachingDetail = "Simple subtraction rule: no calorie math—just skip what drags you down.",
            sortOrder = 5
        ),
        HabitDefinition(
            id = "career_depth",
            pillar = Pillar.CAREER,
            title = "Depth",
            shortTitle = "Depth",
            weeklyTarget = 5,
            isCapped = false,
            coachingNote = "Core work (studies, job, clients); 80% of hours.",
            coachingDetail = "Focused output on your primary craft—half of your entire year.",
            sortOrder = 6
        ),
        HabitDefinition(
            id = "career_breadth",
            pillar = Pillar.CAREER,
            title = "Breadth",
            shortTitle = "Breadth",
            weeklyTarget = 2,
            isCapped = false,
            coachingNote = "New skill or side hustle; 3–4 new skills/year.",
            coachingDetail = "Deliberate exploration outside your main lane builds asymmetric leverage.",
            sortOrder = 7
        )
    )

    const val AI_MILESTONE_NOTE = "Try 20 tools, use good ones 1 wk, keep ≥ 1."

    fun byId(id: String): HabitDefinition = ALL.first { it.id == id }
    fun byPillar(pillar: Pillar): List<HabitDefinition> = ALL.filter { it.pillar == pillar }
}

@Serializable
enum class AiToolStatus(val label: String) {
    EXPLORED("Explored"),
    TESTING("Testing"),
    ARSENAL("Kept")
}

@Serializable
@Immutable
data class AiToolItem(
    val id: String,
    val yearMonth: String,
    val name: String,
    val category: String,
    val status: AiToolStatus,
    val notes: String,
    val createdAtIso: String
)

enum class GradeTone {
    MUTED, RED, AMBER, TEAL, GREEN, INDIGO
}

@Immutable
data class GradeResult(
    val code: String,
    val label: String,
    val shortLabel: String,
    val tone: GradeTone
)

enum class PeriodType { WEEK, MONTH }

@Immutable
data class WeekBlock(
    val index: Int,
    val startDay: Int,
    val endDay: Int,
    val days: Int,
    val startIso: String,
    val endIso: String
)

@Immutable
data class HabitPeriodStat(
    val habitId: String,
    val ticks: Int,
    val target: Double,
    val rawPct: Double,
    val pct: Double,
    val isCapped: Boolean
)

@Immutable
data class PeriodEvaluation(
    val type: PeriodType,
    val year: Int,
    val monthIndex0: Int,
    val weekIndex: Int?,
    val daysInPeriod: Int,
    val elapsedDays: Int,
    val expectedPace: Double,
    val hasStarted: Boolean,
    val hasEnded: Boolean,
    val totalDailyTicks: Int,
    val habitStats: Map<String, HabitPeriodStat>,
    val areaScores: Map<Pillar, Double>,
    val areaGrades: Map<Pillar, GradeResult>,
    val aiTicked: Boolean,
    val totalScore: Double,
    val grade: GradeResult,
    val greenDays: Int,
    val avgPulse: Double
)

@Immutable
data class PacePoint(
    val day: Int,
    val actualScore: Double,
    val expectedPace: Double
)

@Immutable
data class YearEvaluation(
    val year: Int,
    val months: List<PeriodEvaluation>,
    val areaScores: Map<Pillar, Double>,
    val habitAverages: Map<String, Double>,
    val totalScore: Double,
    val grade: GradeResult,
    val aiMonthsDone: Int,
    val arsenalCount: Int,
    val activeMonths: Int,
    val elapsedDaysOfYear: Int,
    val daysInYear: Int
)

enum class ThemeMode { SYSTEM, DARK, LIGHT }
enum class DemoPreset(val label: String) {
    BALANCED("Balanced Start"),
    SUPERHUMAN("Superhuman + AI Alert"),
    MISSED("Missed Week Test"),
    BLANK("Blank Year")
}
