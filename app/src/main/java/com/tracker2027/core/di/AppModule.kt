package com.tracker2027.core.di

import android.content.Context
import androidx.room.Room
import com.tracker2027.core.data.local.TrackerDao
import com.tracker2027.core.data.local.TrackerDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): TrackerDatabase =
        Room.databaseBuilder(
            context,
            TrackerDatabase::class.java,
            "tracker_2027.db"
        ).fallbackToDestructiveMigration().build()

    @Provides
    fun provideDao(db: TrackerDatabase): TrackerDao = db.trackerDao()

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
}
