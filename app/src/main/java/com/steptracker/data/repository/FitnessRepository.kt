package com.steptracker.data.repository

import android.content.Context
import com.steptracker.data.db.AppDatabase
import com.steptracker.data.model.*
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class FitnessRepository(private val db: AppDatabase, private val context: Context) {

    private val fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd")
    private val today get() = LocalDate.now().format(fmt)

    // ── Steps ──────────────────────────────────────────────────────────────
    fun getTodaySteps(): Flow<StepEntry?> =
        db.stepDao().getStepEntry(today)

    fun getWeeklySteps(): Flow<List<StepEntry>> {
        val from = LocalDate.now().minusDays(6).format(fmt)
        return db.stepDao().getStepsFrom(from)
    }

    suspend fun addSteps(totalSensorSteps: Int) {
        val prefs     = context.getSharedPreferences("orbitra_prefs", android.content.Context.MODE_PRIVATE)
        val savedDate = prefs.getString("baseline_date", "")
        val baseline  = prefs.getInt("step_baseline", -1)

        if (baseline == -1 || savedDate != today) {
            // First reading of the day — set baseline, record 0 steps
            prefs.edit()
                .putInt("step_baseline", totalSensorSteps)
                .putString("baseline_date", today)
                .apply()

            db.stepDao().upsertStepEntry(
                StepEntry(
                    dateKey        = today,
                    steps          = 0,
                    distanceKm     = 0f,
                    caloriesBurned = 0,
                    activeMinutes  = 0
                )
            )
        } else {
            // Calculate steps walked today
            val todaySteps = (totalSensorSteps - baseline).coerceAtLeast(0)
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
}