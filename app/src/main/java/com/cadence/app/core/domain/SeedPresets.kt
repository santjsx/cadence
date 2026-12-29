package com.cadence.app.core.domain

import java.time.LocalDate

data class PresetBundle(
    val logs: Map<String, Set<String>>,
    val aiTicks: Set<String>,
    val aiTools: List<AiToolItem>,
    val suggestedTodayIso: String? = null
)

object SeedPresets {

    fun build(preset: DemoPreset, year: Int = LocalDate.now().year): PresetBundle {
        return when (preset) {
            DemoPreset.BLANK -> PresetBundle(emptyMap(), emptySet(), emptyList())
            DemoPreset.MISSED -> buildMissedWeek(year)
            DemoPreset.SUPERHUMAN -> buildSuperhuman(year)
            DemoPreset.BALANCED -> buildBalanced(year)
        }
    }

    private fun buildMissedWeek(year: Int): PresetBundle {
        val entries = mapOf(
            8 to setOf("mind_walk", "mind_attention", "mind_reading", "body_fitness", "body_sleep", "career_depth"),
            9 to setOf("mind_walk", "mind_reading", "body_sleep", "body_food", "career_depth"),
            10 to setOf("mind_walk", "mind_attention", "mind_reading", "body_fitness", "body_food"),
            11 to setOf("mind_walk", "mind_attention", "body_sleep", "career_depth", "career_breadth"),
            12 to setOf("mind_walk", "mind_attention", "mind_reading", "body_sleep", "body_food", "career_depth"),
            13 to setOf("mind_walk", "mind_reading", "body_fitness", "career_depth"),
            14 to setOf("mind_walk", "mind_attention", "mind_reading", "body_sleep", "body_food", "career_depth"),
            15 to setOf("mind_walk", "mind_attention", "mind_reading", "body_sleep", "career_depth"),
            16 to setOf("mind_walk", "mind_reading", "body_fitness", "body_food", "career_depth"),
            17 to setOf("mind_walk", "mind_attention", "body_sleep", "body_food"),
            18 to setOf("mind_walk", "mind_attention", "mind_reading", "body_sleep", "career_depth"),
            19 to setOf("mind_walk", "mind_attention", "body_fitness", "career_depth")
        )
        val logs = entries.mapKeys { (day, _) -> ScoringEngine.isoOf(year, 0, day) }
        return PresetBundle(logs, emptySet(), emptyList(), suggestedTodayIso = ScoringEngine.isoOf(year, 0, 19))
    }

    private fun buildSuperhuman(year: Int): PresetBundle {
        val all8 = CanonicalHabits.ALL.map { it.id }.toSet()
        val janYm = ScoringEngine.yearMonthKey(year, 0)
        val logs = (1..31).associate { day ->
            ScoringEngine.isoOf(year, 0, day) to if (day % 6 == 0) all8 - "body_food" else all8
        }
        val tools = listOf(
            AiToolItem(
                id = "t1",
                yearMonth = janYm,
                name = "Cursor",
                category = "Coding",
                status = AiToolStatus.TESTING,
                notes = "Multi-file edits cutting boilerplate.",
                createdAtIso = "${ScoringEngine.isoOf(year, 0, 10)}T20:00:00Z"
            ),
            AiToolItem(
                id = "t2",
                yearMonth = janYm,
                name = "Perplexity",
                category = "Research",
                status = AiToolStatus.EXPLORED,
                notes = "Clean citations for architecture reviews.",
                createdAtIso = "${ScoringEngine.isoOf(year, 0, 14)}T20:00:00Z"
            )
        )
        return PresetBundle(logs, emptySet(), tools, suggestedTodayIso = ScoringEngine.isoOf(year, 0, 31))
    }

    private fun buildBalanced(year: Int): PresetBundle {
        val patterns = listOf(
            setOf("mind_walk", "mind_attention", "mind_reading", "body_fitness", "body_sleep", "body_food", "career_depth"),
            setOf("mind_walk", "mind_attention", "mind_reading", "body_sleep", "body_food", "career_depth", "career_breadth"),
            setOf("mind_walk", "mind_reading", "body_fitness", "body_sleep", "career_depth"),
            setOf("mind_walk", "mind_attention", "body_sleep", "body_food", "career_depth"),
            setOf("mind_walk", "mind_attention", "mind_reading", "body_food", "career_depth"),
            setOf("mind_walk", "mind_attention", "body_fitness", "body_sleep", "career_breadth"),
            setOf("mind_walk", "mind_reading", "body_sleep", "body_food")
        )

        val logs = mutableMapOf<String, Set<String>>()
        for (m in 0 until 6) {
            for (d in 1..ScoringEngine.daysInMonth(year, m)) {
                val iso = ScoringEngine.isoOf(year, m, d)
                logs[iso] = when {
                    m == 0 && d <= 19 -> patterns[(d - 1) % patterns.size]
                    m == 3 && d == 29 -> setOf("mind_walk", "mind_attention", "mind_reading", "body_fitness", "career_depth")
                    m == 3 && d == 30 -> setOf("mind_walk", "mind_reading", "body_sleep", "body_food")
                    else -> {
                        val base = patterns[(d + m * 2) % patterns.size]
                        if ((d + m) % 5 == 0) base + "career_breadth" else base
                    }
                }
            }
        }

        val janYm = ScoringEngine.yearMonthKey(year, 0)
        val febYm = ScoringEngine.yearMonthKey(year, 1)
        val tools = listOf(
            AiToolItem("ai1", janYm, "NotebookLM", "Research", AiToolStatus.TESTING, "Synthesizing dense specs and PDFs.", "${ScoringEngine.isoOf(year, 0, 5)}T19:00:00Z"),
            AiToolItem("ai2", janYm, "Raycast AI", "Productivity", AiToolStatus.TESTING, "Inline edits without leaving the keyboard.", "${ScoringEngine.isoOf(year, 0, 11)}T19:00:00Z"),
            AiToolItem("ai3", janYm, "Whisper Flow", "Voice", AiToolStatus.EXPLORED, "Fast voice dictation for nightly notes.", "${ScoringEngine.isoOf(year, 0, 15)}T19:00:00Z"),
            AiToolItem("ai4", febYm, "Claude Code", "Coding", AiToolStatus.ARSENAL, "Daily terminal collaborator for refactors.", "${ScoringEngine.isoOf(year, 1, 8)}T19:00:00Z")
        )

        return PresetBundle(logs, setOf(febYm), tools, suggestedTodayIso = ScoringEngine.isoOf(year, 0, 19))
    }
}
