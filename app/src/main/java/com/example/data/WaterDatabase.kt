package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [WaterLog::class, UserPreference::class], version = 1, exportSchema = false)
abstract class WaterDatabase : RoomDatabase() {
    abstract val waterDao: WaterDao

    companion object {
        @Volatile
        private var INSTANCE: WaterDatabase? = null

        fun getDatabase(context: Context): WaterDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    WaterDatabase::class.java,
                    "water_tracker_db"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
