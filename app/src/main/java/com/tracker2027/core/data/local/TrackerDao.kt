package com.tracker2027.core.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface TrackerDao {

    @Query("SELECT * FROM habits ORDER BY sort_order ASC")
    fun observeHabits(): Flow<List<HabitEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHabits(habits: List<HabitEntity>)

    @Query("SELECT COUNT(*) FROM habits")
    suspend fun countHabits(): Int

    @Query("SELECT * FROM daily_logs WHERE completed = 1")
    fun observeCompletedLogs(): Flow<List<DailyLogEntity>>

    @Query("SELECT * FROM daily_logs WHERE completed = 1")
    suspend fun getCompletedLogsSnapshot(): List<DailyLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLog(log: DailyLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLogs(logs: List<DailyLogEntity>)

    @Query("DELETE FROM daily_logs WHERE date_iso = :dateIso AND habit_id = :habitId")
    suspend fun deleteLog(dateIso: String, habitId: String)

    @Query("DELETE FROM daily_logs")
    suspend fun clearAllLogs()

    @Query("SELECT * FROM monthly_ai_ticks WHERE completed = 1")
    fun observeCompletedAiTicks(): Flow<List<MonthlyAiTickEntity>>

    @Query("SELECT * FROM monthly_ai_ticks WHERE completed = 1")
    suspend fun getCompletedAiTicksSnapshot(): List<MonthlyAiTickEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAiTick(tick: MonthlyAiTickEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAiTicks(ticks: List<MonthlyAiTickEntity>)

    @Query("DELETE FROM monthly_ai_ticks WHERE year_month = :yearMonth")
    suspend fun deleteAiTick(yearMonth: String)

    @Query("DELETE FROM monthly_ai_ticks")
    suspend fun clearAllAiTicks()

    @Query("SELECT * FROM ai_tools ORDER BY created_at DESC")
    fun observeAiTools(): Flow<List<AiToolEntity>>

    @Query("SELECT * FROM ai_tools ORDER BY created_at DESC")
    suspend fun getAiToolsSnapshot(): List<AiToolEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAiTool(tool: AiToolEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAiTools(tools: List<AiToolEntity>)

    @Query("DELETE FROM ai_tools WHERE id = :id")
    suspend fun deleteAiTool(id: String)

    @Query("DELETE FROM ai_tools")
    suspend fun clearAllAiTools()

    @Transaction
    suspend fun replaceAllData(
        logs: List<DailyLogEntity>,
        aiTicks: List<MonthlyAiTickEntity>,
        aiTools: List<AiToolEntity>
    ) {
        clearAllLogs()
        clearAllAiTicks()
        clearAllAiTools()
        if (logs.isNotEmpty()) upsertLogs(logs)
        if (aiTicks.isNotEmpty()) upsertAiTicks(aiTicks)
        if (aiTools.isNotEmpty()) upsertAiTools(aiTools)
    }
}
