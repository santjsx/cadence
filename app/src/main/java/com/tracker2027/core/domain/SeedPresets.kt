package com.tracker2027.core.domain

data class PresetBundle(
    val logs: Map<String, Set<String>>,
    val aiTicks: Set<String>,
    val aiTools: List<AiToolItem>,
    val suggestedTodayIso: String? = null
)

object SeedPresets {

    fun build(preset: DemoPreset): PresetBundle {
        return when (preset) {
            DemoPreset.BLANK -> PresetBundle(emptyMap(), emptySet(), emptyList())
            DemoPreset.MISSED -> buildMissedWeek()
            DemoPreset.SUPERHUMAN -> buildSuperhuman()
            DemoPreset.BALANCED -> buildBalanced()
        }
    }

    private fun buildMissedWeek(): PresetBundle {
        val logs = mapOf(
            "2027-01-08" to setOf("mind_walk", "mind_attention", "mind_reading", "body_fitness", "body_sleep", "career_depth"),
            "2027-01-09" to setOf("mind_walk", "mind_reading", "body_sleep", "body_food", "career_depth"),
            "2027-01-10" to setOf("mind_walk", "mind_attention", "mind_reading", "body_fitness", "body_food"),
            "2027-01-11" to setOf("mind_walk", "mind_attention", "body_sleep", "career_depth", "career_breadth"),
            "2027-01-12" to setOf("mind_walk", "mind_attention", "mind_reading", "body_sleep", "body_food", "career_depth"),
            "2027-01-13" to setOf("mind_walk", "mind_reading", "body_fitness", "career_depth"),
            "2027-01-14" to setOf("mind_walk", "mind_attention", "mind_reading", "body_sleep", "body_food", "career_depth"),
            "2027-01-15" to setOf("mind_walk", "mind_attention", "mind_reading", "body_sleep", "career_depth"),
            "2027-01-16" to setOf("mind_walk", "mind_reading", "body_fitness", "body_food", "career_depth"),
            "2027-01-17" to setOf("mind_walk", "mind_attention", "body_sleep", "body_food"),
            "2027-01-18" to setOf("mind_walk", "mind_attention", "mind_reading", "body_sleep", "career_depth"),
            "2027-01-19" to setOf("mind_walk", "mind_attention", "body_fitness", "career_depth")
        )
        return PresetBundle(logs, emptySet(), emptyList(), suggestedTodayIso = "2027-01-19")
    }

    private fun buildSuperhuman(): PresetBundle {
        val all8 = CanonicalHabits.ALL.map { it.id }.toSet()
        val logs = (1..31).associate { day ->
            val iso = ScoringEngine.isoOf(2027, 0, day)
            iso to if (day % 6 == 0) all8 - "body_food" else all8
        }
        val tools = listOf(
            AiToolItem(
                id = "t1",
                yearMonth = "2027-01",
                name = "Cursor",
                category = "Coding",
                status = AiToolStatus.TESTING,
                notes = "Multi-file edits cutting boilerplate.",
                createdAtIso = "2027-01-10T20:00:00Z"
            ),
            AiToolItem(
                id = "t2",
                yearMonth = "2027-01",
                name = "Perplexity",
                category = "Research",
                status = AiToolStatus.EXPLORED,
                notes = "Clean citations for architecture reviews.",
                createdAtIso = "2027-01-14T20:00:00Z"
            )
        )
        return PresetBundle(logs, emptySet(), tools, suggestedTodayIso = "2027-01-31")
    }

    private fun buildBalanced(): PresetBundle {
        val patterns = listOf(
            setOf("mind_walk", "mind_attention", "mind_reading", "body_fitness", "body_sleep", "body_food", "career_depth"),
            setOf("mind_walk", "mind_attention", "mind_reading", "body_sleep", "body_food", "career_depth", "career_breadth"),
            setOf("mind_walk", "mind_reading", "body_fitness", "body_sleep", "career_depth"),
            setOf("mind_walk", "mind_attention", "body_sleep", "body_food", "career_depth"),
            setOf("mind_walk", "mind_attention", "mind_reading", "body_food", "career_depth"),
            setOf("mind_walk", "mind_attention", "body_fitness", "body_sleep", "career_breadth"),
            setOf("mind_walk", "mind_reading", "body_sleep", "body_food")
        )

        val logs = mutableMapOf(
            "2027-01-01" to setOf("mind_walk", "mind_attention", "mind_reading", "body_fitness", "body_sleep", "body_food", "career_depth"),
            "2027-01-02" to setOf("mind_walk", "mind_attention", "mind_reading", "body_sleep", "body_food", "career_breadth"),
            "2027-01-03" to setOf("mind_walk", "mind_reading", "body_sleep", "body_food"),
            "2027-01-04" to setOf("mind_walk", "mind_attention", "mind_reading", "body_fitness", "body_sleep", "body_food", "career_depth"),
            "2027-01-05" to setOf("mind_walk", "mind_attention", "mind_reading", "body_sleep", "career_depth"),
            "2027-01-06" to setOf("mind_walk", "mind_attention", "mind_reading", "body_fitness", "body_sleep", "body_food", "career_depth"),
            "2027-01-07" to setOf("mind_walk", "mind_attention", "mind_reading", "body_sleep", "body_food", "career_depth", "career_breadth"),
            "2027-01-08" to setOf("mind_walk", "mind_attention", "mind_reading", "body_fitness", "body_sleep", "body_food", "career_depth"),
            "2027-01-09" to setOf("mind_walk", "mind_attention", "mind_reading", "body_sleep", "body_food", "career_breadth"),
            "2027-01-10" to setOf("mind_walk", "mind_reading", "body_fitness", "body_food"),
            "2027-01-11" to setOf("mind_walk", "mind_attention", "body_sleep", "body_food", "career_depth"),
            "2027-01-12" to setOf("mind_walk", "mind_attention", "mind_reading", "body_sleep", "career_depth"),
            "2027-01-13" to setOf("mind_walk", "mind_reading", "body_fitness", "body_food", "career_depth"),
            "2027-01-14" to setOf("mind_walk", "mind_attention", "body_sleep", "career_depth"),
            "2027-01-15" to setOf("mind_walk", "mind_attention", "mind_reading", "body_sleep", "body_food", "career_depth"),
            "2027-01-16" to setOf("mind_walk", "mind_attention", "mind_reading", "body_fitness", "body_food", "career_breadth"),
            "2027-01-17" to setOf("mind_walk", "mind_reading", "body_sleep", "body_food", "career_depth"),
            "2027-01-18" to setOf("mind_walk", "mind_attention", "mind_reading", "body_sleep", "body_food", "career_depth"),
            "2027-01-19" to setOf("mind_walk", "mind_attention", "mind_reading", "body_fitness", "career_depth")
        )

        for (m in 0 until 6) {
            for (d in 1..ScoringEngine.DAYS_IN_MONTH_2027[m]) {
                if (m == 0 && d <= 19) continue
                val iso = ScoringEngine.isoOf(2027, m, d)
                logs[iso] = when {
                    m == 3 && d == 29 -> setOf("mind_walk", "mind_attention", "mind_reading", "body_fitness", "career_depth")
                    m == 3 && d == 30 -> setOf("mind_walk", "mind_reading", "body_sleep", "body_food")
                    else -> {
                        val base = patterns[(d + m * 2) % patterns.size]
                        if ((d + m) % 5 == 0) base + "career_breadth" else base
                    }
                }
            }
        }

        val tools = listOf(
            AiToolItem("ai1", "2027-01", "NotebookLM", "Research", AiToolStatus.TESTING, "Synthesizing dense specs and PDFs.", "2027-01-05T19:00:00Z"),
            AiToolItem("ai2", "2027-01", "Raycast AI", "Productivity", AiToolStatus.TESTING, "Inline edits without leaving the keyboard.", "2027-01-11T19:00:00Z"),
            AiToolItem("ai3", "2027-01", "Whisper Flow", "Voice", AiToolStatus.EXPLORED, "Fast voice dictation for nightly notes.", "2027-01-15T19:00:00Z"),
            AiToolItem("ai4", "2027-02", "Claude Code", "Coding", AiToolStatus.ARSENAL, "Daily terminal collaborator for refactors.", "2027-02-08T19:00:00Z")
        )

        return PresetBundle(logs, setOf("2027-02"), tools, suggestedTodayIso = "2027-01-19")
    }
}
