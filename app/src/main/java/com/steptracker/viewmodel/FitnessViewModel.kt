package com.steptracker.viewmodel

import androidx.lifecycle.*
import com.steptracker.data.model.*
import com.steptracker.data.repository.FitnessRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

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
    val weeklySteps   : List<Int> = emptyList(),
    val weeklyWaterMl : List<Int> = emptyList(),
    val isLoading     : Boolean = false,
    val isDarkTheme: Boolean = true,

    // Profile
    val userName      : String  = "",
    val userAge       : Int     = 0,
    val userHeightCm  : Float   = 0f,
    val userWeightKg  : Float   = 0f,
    val userGender    : String  = "Not specified",

    // Weight
    val todayWeightKg : Float   = 0f,
    val recentWeights : List<WeightEntry> = emptyList(),
    val bmi           : Float   = 0f
)

class FitnessViewModel(private val repo: FitnessRepository) : ViewModel() {

    private val _state = MutableStateFlow(FitnessUiState())
    val uiState: StateFlow<FitnessUiState> = _state.asStateFlow()

    init {
        observeTodaySteps()
        observeTodayWater()
        observeGoals()
        observeProfile()
        observeWeights()
        viewModelScope.launch {
            repo.getWeeklySteps().collect { entries ->
                _state.update { it.copy(weeklySteps = entries.map { e -> e.steps }) }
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
                    val bmi = if (p.heightCm > 0) {
                        val heightM = p.heightCm / 100f
                        p.weightKg / (heightM * heightM)
                    } else 0f

                    _state.update {
                        it.copy(
                            userName     = p.name,
                            userAge      = p.age,
                            userHeightCm = p.heightCm,
                            userWeightKg = p.weightKg,
                            userGender   = p.gender,
                            bmi          = bmi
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

    fun logWater(amountMl: Int) {
        viewModelScope.launch { repo.logWater(amountMl) }
    }

    fun addSteps(steps: Int) {
        viewModelScope.launch { repo.addSteps(steps) }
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
                    gender    = gender
                )
            )
            if (weightKg > 0) {
                repo.logWeight(weightKg)
            }
        }
    }

    fun logWeight(weightKg: Float) {
        viewModelScope.launch { repo.logWeight(weightKg) }
    }

    fun toggleTheme() {
        _state.update { it.copy(isDarkTheme = !it.isDarkTheme) }
    }
}

class FitnessViewModelFactory(
    private val repo: FitnessRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(FitnessViewModel::class.java))
            return FitnessViewModel(repo) as T
        throw IllegalArgumentException("Unknown ViewModel")
    }
}