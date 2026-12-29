package com.cadence.app.core.data.repository

import com.cadence.app.core.data.local.AiToolEntity
import com.cadence.app.core.data.local.DailyLogEntity
import com.cadence.app.core.data.local.HabitEntity
import com.cadence.app.core.data.local.MonthlyAiTickEntity
import com.cadence.app.core.data.local.TrackerDao
import com.cadence.app.core.domain.AiToolItem
import com.cadence.app.core.domain.AiToolStatus
import com.cadence.app.core.domain.CanonicalHabits
import com.cadence.app.core.domain.DemoPreset
import com.cadence.app.core.domain.SeedPresets
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TrackerRepository @Inject constructor(
    private val dao: TrackerDao
) {
    /** Map of dateIso -> Set<habitId> for completed habits. */
    val logsFlow: Flow<Map<String, Set<String>>> = dao.observeCompletedLogs().map { rows ->
        rows.groupBy { it.dateIso }
            .mapValues { (_, list) -> list.map { it.habitId }.toSet() }
    }

    /** Set of year-month strings ('YYYY-MM') where monthly AI milestone is ticked. */
    val aiTicksFlow: Flow<Set<String>> = dao.observeCompletedAiTicks().map { rows ->
        rows.map { it.yearMonth }.toSet()
    }

    val aiToolsFlow: Flow<List<AiToolItem>> = dao.observeAiTools().map { rows ->
        rows.map { entity ->
            AiToolItem(
                id = entity.id,
                yearMonth = entity.yearMonth,
                name = entity.name,
                category = entity.category,
                status = runCatching { AiToolStatus.valueOf(entity.status) }
                    .getOrDefault(AiToolStatus.EXPLORED),
                notes = entity.notes,
                createdAtIso = entity.createdAt
            )
        }
    }

    suspend fun ensureSeeded() {
        if (dao.countHabits() == 0) {
            dao.upsertHabits(CanonicalHabits.ALL.map { h ->
                HabitEntity(
                    id = h.id,
                    area = h.pillar.name,
                    title = h.title,
                    weeklyTarget = h.weeklyTarget,
                    isCapped = if (h.isCapped) 1 else 0,
                    coachingNote = h.coachingNote,
                    externalUrl = h.externalUrl,
                    sortOrder = h.sortOrder
                )
            })
            applyPreset(DemoPreset.BALANCED)
        }
    }

    suspend fun setHabitCompleted(dateIso: String, habitId: String, completed: Boolean) {
        if (completed) {
            dao.upsertLog(
                DailyLogEntity(
                    dateIso = dateIso,
                    habitId = habitId,
                    completed = 1,
                    updatedAt = Instant.now().toString()
                )
            )
        } else {
            dao.deleteLog(dateIso, habitId)
        }
    }

    suspend fun setMonthlyAiTick(yearMonth: String, completed: Boolean) {
        if (completed) {
            dao.upsertAiTick(
                MonthlyAiTickEntity(
                    yearMonth = yearMonth,
                    completed = 1,
                    updatedAt = Instant.now().toString()
                )
            )
        } else {
            dao.deleteAiTick(yearMonth)
        }
    }

    suspend fun upsertAiTool(item: AiToolItem, autoTickIfArsenal: Boolean, maxYearMonth: String) {
        dao.upsertAiTool(
            AiToolEntity(
                id = item.id,
                yearMonth = item.yearMonth,
                name = item.name,
                category = item.category,
                status = item.status.name,
                notes = item.notes,
                createdAt = item.createdAtIso
            )
        )
        if (autoTickIfArsenal && item.status == AiToolStatus.ARSENAL && item.yearMonth <= maxYearMonth) {
            setMonthlyAiTick(item.yearMonth, true)
        }
    }

    suspend fun deleteAiTool(id: String) {
        dao.deleteAiTool(id)
    }

    suspend fun applyPreset(preset: DemoPreset, year: Int = java.time.LocalDate.now().year) {
        val bundle = SeedPresets.build(preset, year)
        replaceAllData(bundle.logs, bundle.aiTicks, bundle.aiTools)
    }

    suspend fun replaceAllData(
        logs: Map<String, Set<String>>,
        aiTicks: Set<String>,
        aiTools: List<AiToolItem>
    ) {
        val now = Instant.now().toString()
        val logEntities = logs.flatMap { (dateIso, habits) ->
            habits.filter { hid -> CanonicalHabits.ALL.any { it.id == hid } }.map { hid ->
                DailyLogEntity(dateIso, hid, 1, now)
            }
        }
        val tickEntities = aiTicks.map { ym -> MonthlyAiTickEntity(ym, 1, now) }
        val toolEntities = aiTools.map { t ->
            AiToolEntity(t.id, t.yearMonth, t.name, t.category, t.status.name, t.notes, t.createdAtIso)
        }
        dao.replaceAllData(logEntities, tickEntities, toolEntities)
    }

    suspend fun clearAllData() {
        dao.replaceAllData(emptyList(), emptyList(), emptyList())
    }

    suspend fun snapshotLogs(): Map<String, Set<String>> =
        dao.getCompletedLogsSnapshot()
            .groupBy { it.dateIso }
            .mapValues { (_, list) -> list.map { it.habitId }.toSet() }

    suspend fun snapshotAiTicks(): Set<String> =
        dao.getCompletedAiTicksSnapshot().map { it.yearMonth }.toSet()

    suspend fun snapshotAiTools(): List<AiToolItem> =
        dao.getAiToolsSnapshot().map { e ->
            AiToolItem(
                id = e.id,
                yearMonth = e.yearMonth,
                name = e.name,
                category = e.category,
                status = runCatching { AiToolStatus.valueOf(e.status) }.getOrDefault(AiToolStatus.EXPLORED),
                notes = e.notes,
                createdAtIso = e.createdAt
            )
        }
}
