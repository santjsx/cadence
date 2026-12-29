package com.tracker2027.core.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey val id: String,
    val area: String,
    val title: String,
    @ColumnInfo(name = "weekly_target") val weeklyTarget: Int,
    @ColumnInfo(name = "is_capped") val isCapped: Int,
    @ColumnInfo(name = "coaching_note") val coachingNote: String,
    @ColumnInfo(name = "external_url") val externalUrl: String?,
    @ColumnInfo(name = "sort_order") val sortOrder: Int
)

@Entity(
    tableName = "daily_logs",
    primaryKeys = ["date_iso", "habit_id"],
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habit_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["date_iso"]), Index(value = ["habit_id"])]
)
data class DailyLogEntity(
    @ColumnInfo(name = "date_iso") val dateIso: String,
    @ColumnInfo(name = "habit_id") val habitId: String,
    val completed: Int = 1,
    @ColumnInfo(name = "updated_at") val updatedAt: String
)

@Entity(tableName = "monthly_ai_ticks")
data class MonthlyAiTickEntity(
    @PrimaryKey @ColumnInfo(name = "year_month") val yearMonth: String,
    val completed: Int = 0,
    @ColumnInfo(name = "updated_at") val updatedAt: String
)

@Entity(
    tableName = "ai_tools",
    indices = [Index(value = ["year_month"])]
)
data class AiToolEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "year_month") val yearMonth: String,
    val name: String,
    val category: String,
    val status: String,
    val notes: String,
    @ColumnInfo(name = "created_at") val createdAt: String
)
