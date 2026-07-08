package com.steptracker.viewmodel

import androidx.lifecycle.*
import com.steptracker.data.model.*
import com.steptracker.data.repository.FitnessRepository
import com.steptracker.data.repository.WeatherInfo
import com.steptracker.data.repository.WeatherRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate

/** One-shot event: the daily step goal was just reached for the first time today. */
data class DailyGoalReached(val steps: Int, val goal: Int)

data class FitnessUiState(
    val todaySteps    : Int     = 0,
    val stepGoal      : Int     = 10_000,
    val waterMl       : Int     = 0,
    val waterGoalMl   : Int     = 2_000,
    val calories      : Int     = 0,
    val distanceKm    : Float   = 0f,
    val activeMinutes : Int     = 0,
    val currentStreak : Int     = 0,
    val bestStreak    : Int     = 0,
    val weeklySteps   : List<Int> = List(7) { 0 },
    val weeklyWaterMl : List<Int> = List(7) { 0 },
    val hasStepSensor : Boolean = true,
    val isLoading     : Boolean = false,
    val isDarkTheme: Boolean = true,

    // Profile
    val userName      : String  = "",
    val userAge       : Int     = 0,
    val userHeightCm  : Float   = 0f,
    val userWeightKg  : Float   = 0f,
    val userGender    : String  = "Not specified",
    val userPhotoPath : String? = null,

    // Weight
    val todayWeightKg : Float   = 0f,
    val recentWeights : List<WeightEntry> = emptyList(),
    val bmi           : Float   = 0f,

    // Reminders
    val reminders     : List<ReminderConfig> = emptyList(),

    // Lifetime stats
    val totalStepsAllTime : Int    = 0,
    val memberSinceDate   : String? = null,

    // Weather (the app's one online feature — everything else stays local)
    val weather        : WeatherInfo? = null,
    val weatherLoading  : Boolean = false
)

class FitnessViewModel(
    private val repo: FitnessRepository,
    private val weatherRepo: WeatherRepository
) : ViewModel() {

    private val _state = MutableStateFlow(
        FitnessUiState(
            isDarkTheme  = repo.isDarkTheme(),
            hasStepSensor = repo.hasStepSensor()
        )
    )
    val uiState: StateFlow<FitnessUiState> = _state.asStateFlow()

    private val _goalCelebrations = Channel<DailyGoalReached>(Channel.BUFFERED)
    val goalCelebrations: Flow<DailyGoalReached> = _goalCelebrations.receiveAsFlow()

    init {
        observeTodaySteps()
        observeTodayWater()
        observeGoals()
        observeProfile()
        observeWeights()
        observeReminders()
        observeWeeklySteps()
        observeWeeklyWater()
        observeStreaks()
        observeLifetimeStats()
        observeBmi()
        observeGoalCelebration()
    }

    // Fires once per calendar day, the moment steps cross the goal — guarded by
    // a persisted "already celebrated today" flag so reopening the app later
    // the same day (once steps are already >= goal) doesn't replay it.
    private fun observeGoalCelebration() {
        viewModelScope.launch {
            combine(repo.getTodaySteps(), repo.getUserGoals()) { entry, goals ->
                (entry?.steps ?: 0) to (goals?.dailyStepGoal ?: 10_000)
            }.collect { (steps, goal) ->
                if (steps > 0 && steps >= goal && !repo.hasCelebratedGoalToday()) {
                    repo.markGoalCelebratedToday()
                    _goalCelebrations.send(DailyGoalReached(steps, goal))
                }
            }
        }
    }

    // Single source of truth for BMI, shared by Home/Profile/Weight screens.
    // Weight can be updated from two places — the profile form and the
    // dedicated weight log — so BMI must be derived from whichever is more
    // recent (the latest logged weight entry) rather than from profile.weightKg
    // alone, or logging a new weight there wouldn't move the BMI shown elsewhere.
    private fun observeBmi() {
        viewModelScope.launch {
            combine(repo.getProfile(), repo.getRecentWeights()) { profile, weights ->
                val heightCm = profile?.heightCm ?: 0f
                val latestWeightKg = weights.firstOrNull()?.weightKg ?: profile?.weightKg ?: 0f
                if (heightCm > 0 && latestWeightKg > 0) {
                    val heightM = heightCm / 100f
                    latestWeightKg / (heightM * heightM)
                } else 0f
            }.collect { bmi ->
                _state.update { it.copy(bmi = bmi) }
            }
        }
    }

    private fun observeLifetimeStats() {
        viewModelScope.launch {
            repo.getTotalStepsAllTime().collect { total ->
                _state.update { it.copy(totalStepsAllTime = total ?: 0) }
            }
        }
        viewModelScope.launch {
            repo.getFirstEntryDate().collect { date ->
                _state.update { it.copy(memberSinceDate = date) }
            }
        }
    }

    private fun observeTodaySteps() {
        viewModelScope.launch {
            repo.getTodaySteps().collect { entry ->
                _state.update {
                    it.copy(
                        todaySteps    = entry?.steps ?: 0,
                        calories      = entry?.caloriesBurned ?: 0,
                        distanceKm    = entry?.distanceKm ?: 0f,
                        activeMinutes = entry?.activeMinutes ?: 0
                    )
                }
            }
        }
    }

    private fun observeTodayWater() {
        viewModelScope.launch {
            repo.getTodayWaterMl().collect { ml ->
                _state.update { it.copy(waterMl = ml ?: 0) }
            }
        }
    }

    private fun observeGoals() {
        viewModelScope.launch {
            repo.getUserGoals().collect { goals ->
                goals?.let { g ->
                    _state.update {
                        it.copy(
                            stepGoal    = g.dailyStepGoal,
                            waterGoalMl = g.dailyWaterGoalMl
                        )
                    }
                }
            }
        }
    }

    private fun observeProfile() {
        viewModelScope.launch {
            repo.getProfile().collect { profile ->
                profile?.let { p ->
                    _state.update {
                        it.copy(
                            userName      = p.name,
                            userAge       = p.age,
                            userHeightCm  = p.heightCm,
                            userWeightKg  = p.weightKg,
                            userGender    = p.gender,
                            userPhotoPath = p.photoPath
                        )
                    }
                }
            }
        }
    }

    private fun observeWeights() {
        viewModelScope.launch {
            repo.getRecentWeights().collect { weights ->
                _state.update { it.copy(recentWeights = weights) }
            }
        }
        viewModelScope.launch {
            repo.getTodayWeight().collect { w ->
                _state.update { it.copy(todayWeightKg = w?.weightKg ?: 0f) }
            }
        }
    }

    private fun observeReminders() {
        viewModelScope.launch {
            repo.getReminders().collect { list ->
                _state.update { it.copy(reminders = list) }
            }
        }
    }

    // Rows are only returned for dates that have data, so any day the app
    // wasn't used is simply missing from the list — mapping by position
    // instead of by date would silently shift every later day's bar left.
    private fun observeWeeklySteps() {
        viewModelScope.launch {
            repo.getWeeklySteps().collect { entries ->
                val byDate = entries.associate { it.dateKey to it.steps }
                _state.update { it.copy(weeklySteps = alignToLastWeek(byDate)) }
            }
        }
    }

    private fun observeWeeklyWater() {
        viewModelScope.launch {
            repo.getWeeklyWaterTotals().collect { totals ->
                val byDate = totals.associate { it.dateKey to it.total }
                _state.update { it.copy(weeklyWaterMl = alignToLastWeek(byDate)) }
            }
        }
    }

    private fun alignToLastWeek(byDate: Map<String, Int>): List<Int> {
        val today = LocalDate.now()
        return (6 downTo 0).map { offset -> byDate[today.minusDays(offset.toLong()).toString()] ?: 0 }
    }

    private fun observeStreaks() {
        viewModelScope.launch {
            combine(repo.getAllStepEntries(), repo.getUserGoals()) { entries, goals ->
                entries to (goals?.dailyStepGoal ?: 10_000)
            }.collect { (entries, goal) ->
                val goalDays = entries.filter { it.steps >= goal }
                    .map { LocalDate.parse(it.dateKey) }
                    .toSet()
                _state.update {
                    it.copy(
                        currentStreak = currentStreak(goalDays),
                        bestStreak    = bestStreak(goalDays)
                    )
                }
            }
        }
    }

    private fun currentStreak(goalDays: Set<LocalDate>): Int {
        // A streak in progress today shouldn't look "broken" before the day is over.
        var date = LocalDate.now()
        if (date !in goalDays) date = date.minusDays(1)
        var streak = 0
        while (date in goalDays) {
            streak++
            date = date.minusDays(1)
        }
        return streak
    }

    private fun bestStreak(goalDays: Set<LocalDate>): Int {
        if (goalDays.isEmpty()) return 0
        val sorted = goalDays.sorted()
        var best = 1
        var current = 1
        for (i in 1 until sorted.size) {
            current = if (sorted[i] == sorted[i - 1].plusDays(1)) current + 1 else 1
            if (current > best) best = current
        }
        return best
    }

    fun logWater(amountMl: Int) {
        viewModelScope.launch { repo.logWater(amountMl) }
    }

    fun updateGoals(newStepGoal: Int, newWaterGoalMl: Int) {
        viewModelScope.launch {
            repo.saveGoals(
                UserGoals(
                    dailyStepGoal    = newStepGoal,
                    dailyWaterGoalMl = newWaterGoalMl
                )
            )
            _state.update {
                it.copy(
                    stepGoal    = newStepGoal,
                    waterGoalMl = newWaterGoalMl
                )
            }
        }
    }

    fun saveProfile(
        name: String, age: Int,
        heightCm: Float, weightKg: Float, gender: String
    ) {
        viewModelScope.launch {
            repo.saveProfile(
                UserProfile(
                    name      = name,
                    age       = age,
                    heightCm  = heightCm,
                    weightKg  = weightKg,
                    gender    = gender,
                    photoPath = _state.value.userPhotoPath
                )
            )
            if (weightKg > 0) {
                repo.logWeight(weightKg)
            }
        }
    }

    /** Updates just the photo, preserving the rest of the profile fields already in state. */
    fun updatePhoto(photoPath: String?) {
        viewModelScope.launch {
            val s = _state.value
            repo.saveProfile(
                UserProfile(
                    name      = s.userName,
                    age       = s.userAge,
                    heightCm  = s.userHeightCm,
                    weightKg  = s.userWeightKg,
                    gender    = s.userGender,
                    photoPath = photoPath
                )
            )
        }
    }

    fun logWeight(weightKg: Float) {
        viewModelScope.launch { repo.logWeight(weightKg) }
    }

    fun toggleTheme() {
        val newValue = !_state.value.isDarkTheme
        repo.setDarkTheme(newValue)
        _state.update { it.copy(isDarkTheme = newValue) }
    }

    fun setReminderEnabled(id: Int, enabled: Boolean) {
        viewModelScope.launch { repo.setReminderEnabled(id, enabled) }
    }

    // Called once from Home after the location permission is resolved (granted
    // or not — fetchCurrentWeather() itself returns null gracefully if denied).
    fun loadWeather() {
        if (_state.value.weatherLoading) return
        viewModelScope.launch {
            _state.update { it.copy(weatherLoading = true) }
            val result = weatherRepo.fetchCurrentWeather()
            _state.update { it.copy(weather = result, weatherLoading = false) }
        }
    }

    /** One-shot load of a past date range, for screens browsing history (weekly/monthly views). */
    suspend fun getStepsInRange(fromDate: String, toDate: String) = repo.getStepsInRange(fromDate, toDate)
    suspend fun getWaterInRange(fromDate: String, toDate: String) = repo.getWaterInRange(fromDate, toDate)
    suspend fun getWeightsInRange(fromDate: String, toDate: String) = repo.getWeightsInRange(fromDate, toDate)
}

class FitnessViewModelFactory(
    private val repo: FitnessRepository,
    private val weatherRepo: WeatherRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(FitnessViewModel::class.java))
            return FitnessViewModel(repo, weatherRepo) as T
        throw IllegalArgumentException("Unknown ViewModel")
    }
}
