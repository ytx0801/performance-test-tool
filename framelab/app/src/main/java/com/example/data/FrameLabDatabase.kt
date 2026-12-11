package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [BenchmarkSessionEntity::class, TelemetrySampleEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class FrameLabDatabase : RoomDatabase() {
    abstract fun benchmarkDao(): BenchmarkDao

    companion object {
        @Volatile
        private var INSTANCE: FrameLabDatabase? = null

        fun getInstance(context: Context): FrameLabDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FrameLabDatabase::class.java,
                    "framelab_telemetry.db",
                ).build().also { INSTANCE = it }
            }
        }
    }
}
