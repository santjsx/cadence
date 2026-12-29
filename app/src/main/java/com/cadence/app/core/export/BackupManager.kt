package com.cadence.app.core.export

import com.cadence.app.core.domain.AiToolItem
import com.cadence.app.core.domain.CanonicalHabits
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class CadenceBackupPayload(
    val version: Int = 2,
    val exportedYear: Int = LocalDate.now().year,
    val logs: Map<String, List<String>> = emptyMap(),
    val aiTicks: List<String> = emptyList(),
    val aiTools: List<AiToolItem> = emptyList()
)

@Singleton
class BackupManager @Inject constructor(
    private val json: Json
) {
    fun exportJson(
        logs: Map<String, Set<String>>,
        aiTicks: Set<String>,
        aiTools: List<AiToolItem>
    ): String {
        val payload = CadenceBackupPayload(
            version = 2,
            exportedYear = LocalDate.now().year,
            logs = logs.toSortedMap().mapValues { it.value.sorted() },
            aiTicks = aiTicks.sorted(),
            aiTools = aiTools
        )
        return json.encodeToString(payload)
    }

    fun importJson(raw: String): Result<Triple<Map<String, Set<String>>, Set<String>, List<AiToolItem>>> =
        runCatching {
            val payload = json.decodeFromString<CadenceBackupPayload>(raw)
            val logs = payload.logs.mapValues { it.value.toSet() }
            Triple(logs, payload.aiTicks.toSet(), payload.aiTools)
        }

    fun exportCsv(logs: Map<String, Set<String>>): String = buildString {
        val header = listOf("date_iso") + CanonicalHabits.ALL.map { it.id } + listOf("daily_pulse", "green_day")
        appendLine(header.joinToString(","))
        logs.keys.sorted().forEach { dateIso ->
            val set = logs[dateIso].orEmpty()
            val values = CanonicalHabits.ALL.map { if (it.id in set) 1 else 0 }
            val pulse = values.sum()
            appendLine((listOf(dateIso) + values + listOf(pulse, if (pulse >= 5) 1 else 0)).joinToString(","))
        }
    }
}
