package com.steptracker.data.repository

import android.content.Context
import com.steptracker.data.db.AppDatabase
import com.steptracker.data.model.*
import com.steptracker.notifications.NotificationHelper
import com.steptracker.widget.WidgetUpdater
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** One-shot snapshot of today's numbers, used by the home-screen widgets. */
data class WidgetSnapshot(
    val steps: Int,
    val stepGoal: Int,
    val waterMl: Int,
    val waterGoalMl: Int,
    val calories: Int,
    val distanceKm: Float
)

@OptIn(ExperimentalCoroutinesApi::class)
class FitnessRepository(private val db: AppDatabase, private val context: Context) {

    private val fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd")
    private val today get() = LocalDate.now().format(fmt)
    private val prefs get() = context.getSharedPreferences("orbitra_prefs", Context.MODE_PRIVATE)

    // A Flow built from `today` once (e.g. `db.dao().query(today)`) stays bound to
    // whatever date it was created with — it never rolls over at midnight on its
    // own. Re-deriving the date on a timer and flatMapLatest-ing onto it means any
    // "today" query switches to the new date shortly after midnight even if the
    // app/process has been alive since the previous day.
    private fun currentDateFlow(): Flow<String> = flow {
        while (true) {
            emit(today)
            delay(30_000)
        }
    }.distinctUntilChanged()

    // ── Preferences (theme) ──────────────────────────────────────────────────
    fun isDarkTheme(): Boolean = prefs.getBoolean("dark_theme", true)

    fun setDarkTheme(isDark: Boolean) {
        prefs.edit().putBoolean("dark_theme", isDark).apply()
    }

    // ── Steps ──────────────────────────────────────────────────────────────
    fun getTodaySteps(): Flow<StepEntry?> =
        currentDateFlow().flatMapLatest { date -> db.stepDao().getStepEntry(date) }

    fun getWeeklySteps(): Flow<List<StepEntry>> =
        currentDateFlow().flatMapLatest {
            db.stepDao().getStepsFrom(LocalDate.now().minusDays(6).format(fmt))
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
    suspend fun addSteps(totalSensorSteps: Int): Int {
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
        WidgetUpdater.updateAll(context)
        return todaySteps
    }

    /** One-shot read for the home-screen widgets — avoids collecting live Flows from a BroadcastReceiver. */
    suspend fun getWidgetSnapshot(): WidgetSnapshot {
        val entry = db.stepDao().getStepEntryOnce(today)
        val goals = db.goalsDao().getGoalsOnce() ?: UserGoals()
        val waterMl = db.waterDao().getTotalWaterForDayOnce(today) ?: 0
        return WidgetSnapshot(
            steps      = entry?.steps ?: 0,
            stepGoal   = goals.dailyStepGoal,
            waterMl    = waterMl,
            waterGoalMl = goals.dailyWaterGoalMl,
            calories   = entry?.caloriesBurned ?: 0,
            distanceKm = entry?.distanceKm ?: 0f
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
        WidgetUpdater.updateAll(context)
    }

    fun getTodayWaterMl(): Flow<Int?> =
        currentDateFlow().flatMapLatest { date -> db.waterDao().getTotalWaterForDay(date) }

    fun getWeeklyWaterTotals(): Flow<List<DailyTotal>> =
        currentDateFlow().flatMapLatest {
            db.waterDao().getDailyWaterFrom(LocalDate.now().minusDays(6).format(fmt))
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
        currentDateFlow().flatMapLatest { date -> db.weightDao().getWeightForDay(date) }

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

    // ── Goal celebration (sound + share prompt) ───────────────────────────────
    // Guards the one-shot "you hit your goal" celebration so it fires once per
    // calendar day even if the app is reopened after already celebrating.
    fun hasCelebratedGoalToday(): Boolean =
        prefs.getString("goal_celebrated_date", "") == today

    fun markGoalCelebratedToday() {
        prefs.edit().putString("goal_celebrated_date", today).apply()
    }
}