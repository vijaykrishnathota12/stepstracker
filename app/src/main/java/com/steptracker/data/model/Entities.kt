package com.steptracker.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "step_entries")
data class StepEntry(
    @PrimaryKey val dateKey: String,
    val steps: Int = 0,
    val distanceKm: Float = 0f,
    val caloriesBurned: Int = 0,
    val activeMinutes: Int = 0,
    val goalSteps: Int = 10_000,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "water_entries")
data class WaterEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateKey: String,
    val amountMl: Int,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "user_goals")
data class UserGoals(
    @PrimaryKey val id: Int = 1,
    val dailyStepGoal: Int = 10_000,
    val dailyWaterGoalMl: Int = 2_000
)

// ── NEW: User Profile ─────────────────────────────────────────────────────────
@Entity(tableName = "user_profile")
data class UserProfile(
    @PrimaryKey val id: Int = 1,
    val name: String = "",
    val age: Int = 0,
    val heightCm: Float = 0f,
    val weightKg: Float = 0f,
    val gender: String = "Not specified",
    val photoPath: String? = null
)

// ── NEW: Weight Entry (one per day) ───────────────────────────────────────────
@Entity(tableName = "weight_entries")
data class WeightEntry(
    @PrimaryKey val dateKey: String,   // "YYYY-MM-DD"
    val weightKg: Float,
    val timestamp: Long = System.currentTimeMillis()
)

// ── Reminder configuration (persisted, drives real AlarmManager scheduling) ───
@Entity(tableName = "reminder_settings")
data class ReminderConfig(
    @PrimaryKey val id: Int,
    val hour: Int,
    val minute: Int,
    val title: String,
    val message: String,
    val enabled: Boolean = true
)

// Aggregated per-day water total, used for weekly/range queries
data class DailyTotal(
    val dateKey: String,
    val total: Int
)