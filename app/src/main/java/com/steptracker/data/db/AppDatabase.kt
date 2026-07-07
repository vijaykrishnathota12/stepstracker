package com.steptracker.data.db

import android.content.Context
import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.steptracker.data.model.*

@Database(
    entities = [
        StepEntry::class,
        WaterEntry::class,
        UserGoals::class,
        UserProfile::class,
        WeightEntry::class,
        ReminderConfig::class
    ],
    version = 5,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun stepDao(): StepDao
    abstract fun waterDao(): WaterDao
    abstract fun goalsDao(): GoalsDao
    abstract fun profileDao(): ProfileDao
    abstract fun weightDao(): WeightDao
    abstract fun reminderDao(): ReminderDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null

        private data class Reminder(
            val id: Int, val hour: Int, val minute: Int,
            val title: String, val message: String
        )

        private val DEFAULT_REMINDERS = listOf(
            Reminder(101, 7, 30, "Good morning!", "Start walking toward your step goal!"),
            Reminder(102, 12, 0, "Midday check-in", "How is your water intake?"),
            Reminder(103, 15, 0, "Afternoon nudge", "Take a short walk!"),
            Reminder(104, 20, 0, "Evening summary", "Check today's goal progress!"),
            Reminder(105, 21, 30, "Goal check", "How did you do today?"),
        )

        private fun seedDefaultReminders(db: SupportSQLiteDatabase) {
            DEFAULT_REMINDERS.forEach { r ->
                db.execSQL(
                    "INSERT OR IGNORE INTO reminder_settings (id, hour, minute, title, message, enabled) VALUES (?, ?, ?, ?, ?, 1)",
                    arrayOf(r.id, r.hour, r.minute, r.title, r.message)
                )
            }
        }

        // Existing installs upgrading from v3 get the table created + seeded here.
        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `reminder_settings` (
                        `id` INTEGER NOT NULL,
                        `hour` INTEGER NOT NULL,
                        `minute` INTEGER NOT NULL,
                        `title` TEXT NOT NULL,
                        `message` TEXT NOT NULL,
                        `enabled` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                seedDefaultReminders(db)
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE user_profile ADD COLUMN photoPath TEXT")
            }
        }

        // Brand-new installs never run the migration above — Room creates the
        // v4 schema directly from the entity definitions — so seed here too,
        // otherwise a fresh install would ship with zero reminders at all.
        private val SEED_CALLBACK = object : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                seedDefaultReminders(db)
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "steptracker.db"
                )
                    .addMigrations(MIGRATION_3_4, MIGRATION_4_5)
                    .addCallback(SEED_CALLBACK)
                    // Room tries addMigrations() first and only reaches this
                    // if a device is on some version we have no explicit path
                    // for (e.g. a stale install from an old test build) — in
                    // that case recreate rather than hard-crash the app.
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}