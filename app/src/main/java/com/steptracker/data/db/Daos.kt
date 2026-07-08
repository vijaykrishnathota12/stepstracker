package com.steptracker.data.db

import androidx.room.*
import com.steptracker.data.model.*
import kotlinx.coroutines.flow.Flow

@Dao
interface StepDao {
    @Upsert
    suspend fun upsertStepEntry(entry: StepEntry)

    @Query("SELECT * FROM step_entries WHERE dateKey = :dateKey")
    fun getStepEntry(dateKey: String): Flow<StepEntry?>

    @Query("SELECT * FROM step_entries WHERE dateKey >= :fromDate ORDER BY dateKey ASC")
    fun getStepsFrom(fromDate: String): Flow<List<StepEntry>>

    @Query("SELECT * FROM step_entries WHERE dateKey = :dateKey")
    suspend fun getStepEntryOnce(dateKey: String): StepEntry?

    @Query("SELECT * FROM step_entries ORDER BY dateKey ASC")
    fun getAllStepEntries(): Flow<List<StepEntry>>

    @Query("SELECT * FROM step_entries WHERE dateKey BETWEEN :fromDate AND :toDate ORDER BY dateKey ASC")
    suspend fun getStepEntriesInRange(fromDate: String, toDate: String): List<StepEntry>

    @Query("SELECT SUM(steps) FROM step_entries")
    fun getTotalStepsAllTime(): Flow<Int?>

    @Query("SELECT MIN(dateKey) FROM step_entries")
    fun getFirstEntryDate(): Flow<String?>
}

@Dao
interface WaterDao {
    @Insert
    suspend fun logWater(entry: WaterEntry)

    @Query("DELETE FROM water_entries WHERE id = (SELECT MAX(id) FROM water_entries WHERE dateKey = :dateKey)")
    suspend fun removeLastEntry(dateKey: String)

    @Query("SELECT SUM(amountMl) FROM water_entries WHERE dateKey = :dateKey")
    fun getTotalWaterForDay(dateKey: String): Flow<Int?>

    @Query("SELECT * FROM water_entries WHERE dateKey = :dateKey ORDER BY timestamp ASC")
    fun getWaterEntriesForDay(dateKey: String): Flow<List<WaterEntry>>

    @Query("""
        SELECT dateKey, SUM(amountMl) as total FROM water_entries
        WHERE dateKey >= :fromDate GROUP BY dateKey ORDER BY dateKey ASC
    """)
    fun getDailyWaterFrom(fromDate: String): Flow<List<DailyTotal>>

    @Query("""
        SELECT dateKey, SUM(amountMl) as total FROM water_entries
        WHERE dateKey BETWEEN :fromDate AND :toDate GROUP BY dateKey ORDER BY dateKey ASC
    """)
    suspend fun getDailyWaterInRange(fromDate: String, toDate: String): List<DailyTotal>

    @Query("SELECT SUM(amountMl) FROM water_entries WHERE dateKey = :dateKey")
    suspend fun getTotalWaterForDayOnce(dateKey: String): Int?
}

@Dao
interface GoalsDao {
    @Upsert
    suspend fun saveGoals(goals: UserGoals)

    @Query("SELECT * FROM user_goals WHERE id = 1")
    fun getGoals(): Flow<UserGoals?>

    @Query("SELECT * FROM user_goals WHERE id = 1")
    suspend fun getGoalsOnce(): UserGoals?
}

// ── NEW: Profile DAO ──────────────────────────────────────────────────────────
@Dao
interface ProfileDao {
    @Upsert
    suspend fun saveProfile(profile: UserProfile)

    @Query("SELECT * FROM user_profile WHERE id = 1")
    fun getProfile(): Flow<UserProfile?>
}

// ── NEW: Weight DAO ───────────────────────────────────────────────────────────
@Dao
interface WeightDao {
    @Upsert
    suspend fun logWeight(entry: WeightEntry)

    @Query("SELECT * FROM weight_entries ORDER BY dateKey DESC LIMIT 30")
    fun getRecentWeights(): Flow<List<WeightEntry>>

    @Query("SELECT * FROM weight_entries WHERE dateKey >= :fromDate ORDER BY dateKey ASC")
    fun getWeightsFrom(fromDate: String): Flow<List<WeightEntry>>

    @Query("SELECT * FROM weight_entries WHERE dateKey = :dateKey")
    fun getWeightForDay(dateKey: String): Flow<WeightEntry?>

    @Query("SELECT * FROM weight_entries WHERE dateKey BETWEEN :fromDate AND :toDate ORDER BY dateKey ASC")
    suspend fun getWeightsInRange(fromDate: String, toDate: String): List<WeightEntry>
}

// ── Reminder DAO ───────────────────────────────────────────────────────────────
@Dao
interface ReminderDao {
    @Update
    suspend fun update(reminder: ReminderConfig)

    @Query("SELECT * FROM reminder_settings ORDER BY id ASC")
    fun getAll(): Flow<List<ReminderConfig>>

    @Query("SELECT * FROM reminder_settings ORDER BY id ASC")
    suspend fun getAllOnce(): List<ReminderConfig>
}