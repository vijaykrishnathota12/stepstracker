package com.steptracker.data.repository

import android.content.Context
import com.steptracker.data.db.AppDatabase
import com.steptracker.data.model.*
import com.steptracker.notifications.NotificationHelper
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class FitnessRepository(private val db: AppDatabase, private val context: Context) {

    private val fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd")
    private val today get() = LocalDate.now().format(fmt)
    private val prefs get() = context.getSharedPreferences("orbitra_prefs", Context.MODE_PRIVATE)

    // ── Preferences (theme) ──────────────────────────────────────────────────
    fun isDarkTheme(): Boolean = prefs.getBoolean("dark_theme", true)

    fun setDarkTheme(isDark: Boolean) {
        prefs.edit().putBoolean("dark_theme", isDark).apply()
    }

    // ── Steps ──────────────────────────────────────────────────────────────
    fun getTodaySteps(): Flow<StepEntry?> =
        db.stepDao().getStepEntry(today)

    fun getWeeklySteps(): Flow<List<StepEntry>> {
        val from = LocalDate.now().minusDays(6).format(fmt)
        return db.stepDao().getStepsFrom(from)
    }

    fun getAllStepEntries(): Flow<List<StepEntry>> =
        db.stepDao().getAllStepEntries()

    suspend fun getStepsInRange(fromDate: String, toDate: String): List<StepEntry> =
        db.stepDao().getStepEntriesInRange(fromDate, toDate)

    fun getTotalStepsAllTime(): Flow<Int?> = db.stepDao().getTotalStepsAllTime()

    fun getFirstEntryDate(): Flow<String?> = db.stepDao().getFirstEntryDate()

    // TYPE_STEP_COUNTER counts steps since the last device reboot, so a raw
    // "sensorTotal - baseline" delta breaks the moment the phone restarts —
    // the sensor total drops back near zero while our stored baseline stays
    // high, undercounting every step until the sensor catches back up.
    // `step_offset` carries forward whatever we'd already recorded today so a
    // reboot can't lose steps, and a new baseline is taken from the
    // post-reboot sensor reading.
    suspend fun addSteps(totalSensorSteps: Int) {
        val savedDate = prefs.getString("baseline_date", "")
        val baseline  = prefs.getInt("step_baseline", -1)
        val offset    = prefs.getInt("step_offset", 0)

        val (newBaseline, newOffset) = when {
            baseline == -1 || savedDate != today ->
                totalSensorSteps to 0
            totalSensorSteps < baseline -> {
                val stepsSoFarToday = db.stepDao().getStepEntryOnce(today)?.steps ?: 0
                totalSensorSteps to stepsSoFarToday
            }
            else -> baseline to offset
        }

        if (newBaseline != baseline || newOffset != offset || savedDate != today) {
            prefs.edit()
                .putInt("step_baseline", newBaseline)
                .putInt("step_offset", newOffset)
                .putString("baseline_date", today)
                .apply()
        }

        val todaySteps = newOffset + (totalSensorSteps - newBaseline).coerceAtLeast(0)
        db.stepDao().upsertStepEntry(
            StepEntry(
                dateKey        = today,
                steps          = todaySteps,
                distanceKm     = todaySteps * 0.000714f,
                caloriesBurned = (todaySteps * 0.04f).toInt(),
                activeMinutes  = todaySteps / 110
            )
        )
    }

    fun hasStepSensor(): Boolean {
        val sm = context.getSystemService(android.hardware.SensorManager::class.java)
        return sm?.getDefaultSensor(android.hardware.Sensor.TYPE_STEP_COUNTER) != null
    }


    // ── Water ──────────────────────────────────────────────────────────────
    suspend fun logWater(amountMl: Int) {
        if (amountMl > 0) {
            db.waterDao().logWater(
                WaterEntry(dateKey = today, amountMl = amountMl)
            )
        } else {
            db.waterDao().removeLastEntry(today)
        }
    }

    fun getTodayWaterMl(): Flow<Int?> =
        db.waterDao().getTotalWaterForDay(today)

    fun getWeeklyWaterTotals(): Flow<List<DailyTotal>> {
        val from = LocalDate.now().minusDays(6).format(fmt)
        return db.waterDao().getDailyWaterFrom(from)
    }

    suspend fun getWaterInRange(fromDate: String, toDate: String): List<DailyTotal> =
        db.waterDao().getDailyWaterInRange(fromDate, toDate)

    // ── Goals ──────────────────────────────────────────────────────────────
    fun getUserGoals(): Flow<UserGoals?> =
        db.goalsDao().getGoals()

    suspend fun saveGoals(goals: UserGoals) =
        db.goalsDao().saveGoals(goals)

    // ── Profile ────────────────────────────────────────────────────────────
    fun getProfile(): Flow<UserProfile?> =
        db.profileDao().getProfile()

    suspend fun saveProfile(profile: UserProfile) =
        db.profileDao().saveProfile(profile)

    // ── Weight ─────────────────────────────────────────────────────────────
    suspend fun logWeight(weightKg: Float) {
        db.weightDao().logWeight(
            WeightEntry(dateKey = today, weightKg = weightKg)
        )
    }

    fun getRecentWeights(): Flow<List<WeightEntry>> =
        db.weightDao().getRecentWeights()

    fun getWeightsFrom(fromDate: String): Flow<List<WeightEntry>> =
        db.weightDao().getWeightsFrom(fromDate)

    fun getTodayWeight(): Flow<WeightEntry?> =
        db.weightDao().getWeightForDay(today)

    suspend fun getWeightsInRange(fromDate: String, toDate: String): List<WeightEntry> =
        db.weightDao().getWeightsInRange(fromDate, toDate)

    // ── Reminders ──────────────────────────────────────────────────────────
    fun getReminders(): Flow<List<ReminderConfig>> =
        db.reminderDao().getAll()

    suspend fun getRemindersOnce(): List<ReminderConfig> =
        db.reminderDao().getAllOnce()

    suspend fun setReminderEnabled(id: Int, enabled: Boolean) {
        val current = db.reminderDao().getAllOnce().firstOrNull { it.id == id } ?: return
        val updated = current.copy(enabled = enabled)
        db.reminderDao().update(updated)
        NotificationHelper.scheduleReminder(context, updated)
    }
}