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
}

@Dao
interface GoalsDao {
    @Upsert
    suspend fun saveGoals(goals: UserGoals)

    @Query("SELECT * FROM user_goals WHERE id = 1")
    fun getGoals(): Flow<UserGoals?>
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
}