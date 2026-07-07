package com.steptracker.data.db

import android.content.Context
import androidx.room.*
import com.steptracker.data.model.*

@Database(
    entities = [
        StepEntry::class,
        WaterEntry::class,
        UserGoals::class,
        UserProfile::class,
        WeightEntry::class
    ],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun stepDao(): StepDao
    abstract fun waterDao(): WaterDao
    abstract fun goalsDao(): GoalsDao
    abstract fun profileDao(): ProfileDao
    abstract fun weightDao(): WeightDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "steptracker.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}