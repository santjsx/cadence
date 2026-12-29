package com.cadence.app.core.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        HabitEntity::class,
        DailyLogEntity::class,
        MonthlyAiTickEntity::class,
        AiToolEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class TrackerDatabase : RoomDatabase() {
    abstract fun trackerDao(): TrackerDao
}
