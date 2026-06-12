package com.ruthvik.friday.ui.home.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ruthvik.friday.data.local.ActiveSessionManager
import com.ruthvik.friday.data.model.DailyAnalytics
import com.ruthvik.friday.data.model.PlannerItem
import com.ruthvik.friday.data.model.UserProfile
import com.ruthvik.friday.data.remote.SupabaseRepository
import com.ruthvik.friday.data.utils.HealthConnectHelper
import com.ruthvik.friday.data.utils.UsageStatsHelper
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.time.LocalDate

class HomeViewModel(application: Application) : AndroidViewModel(application) {
    private val sessionManager = com.ruthvik.friday.data.local.SessionManager(application)

    var userProfile by mutableStateOf<UserProfile?>(ActiveSessionManager.cachedProfile)
        private set

    var dailyAnalytics by mutableStateOf<DailyAnalytics?>(ActiveSessionManager.cachedAnalytics)
        private set

    var todayPlannerItems by mutableStateOf<List<PlannerItem>>(emptyList())
        private set

    var socialMinutes by mutableStateOf(0)
        private set

    var fitnessMinutes by mutableStateOf(0)
        private set

    init {
        loadInitialData()
        fetchScreenTime()
        fetchFitnessData()
        
        // Listen for global refresh signals (from timer stops, etc)
        viewModelScope.launch {
            SupabaseRepository.refreshTrigger.collectLatest {
                android.util.Log.d("LifeOS", "HomeViewModel: Signal Refreshing...")
                fetchScreenTime()
                fetchFitnessData()
                refreshDataImmediately()
                loadPlannerData()
            }
        }
    }

    private fun refreshDataImmediately() {
        viewModelScope.launch {
            val userId = ActiveSessionManager.currentUserId
            if (userId.isEmpty()) return@launch
            
            val profile = SupabaseRepository.getProfileById(userId)
            if (profile != null) {
                userProfile = profile
                ActiveSessionManager.cachedProfile = profile
                sessionManager.saveUserProfile(profile)
            }

            val today = LocalDate.now().toString()
            val result = SupabaseRepository.getDailyAnalytics(userId, today)
            if (result != null) {
                dailyAnalytics = result
                ActiveSessionManager.cachedAnalytics = result
                sessionManager.saveLatestAnalytics(result)
            }
        }
    }

    private fun loadPlannerData() {
        viewModelScope.launch {
            val userId = ActiveSessionManager.currentUserId
            if (userId.isEmpty()) return@launch
            val dayName = LocalDate.now().dayOfWeek.name.lowercase().replaceFirstChar { it.uppercase() }
            todayPlannerItems = SupabaseRepository.getPlannerItemsForDay(userId, dayName)
        }
    }

    private fun fetchScreenTime() {
        viewModelScope.launch {
            if (UsageStatsHelper.hasPermission(getApplication())) {
                socialMinutes = UsageStatsHelper.getTodaySocialMinutes(getApplication())
                
                val userId = ActiveSessionManager.currentUserId
                if (userId.isNotEmpty()) {
                    SupabaseRepository.updateSocialMinutes(userId, LocalDate.now().toString(), socialMinutes)
                }
            }
        }
    }

    private fun fetchFitnessData() {
        viewModelScope.launch {
            if (HealthConnectHelper.isAvailable(getApplication()) && HealthConnectHelper.hasAllPermissions(getApplication())) {
                fitnessMinutes = HealthConnectHelper.getTodayExerciseMinutes(getApplication())
                
                val userId = ActiveSessionManager.currentUserId
                if (userId.isNotEmpty()) {
                    SupabaseRepository.updateFitnessMinutes(userId, LocalDate.now().toString(), fitnessMinutes)
                }
            }
        }
    }

    fun triggerLocalRefresh() {
        SupabaseRepository.triggerLocalRefresh()
    }

    private fun loadInitialData() {
        viewModelScope.launch {
            val userId = ActiveSessionManager.currentUserId
            if (userId.isEmpty()) return@launch

            val profile = SupabaseRepository.getProfileById(userId)
            if (profile != null) {
                userProfile = profile
                ActiveSessionManager.cachedProfile = profile
                sessionManager.saveUserProfile(profile)
            }
            loadPlannerData()
            
            val today = LocalDate.now().toString()
            SupabaseRepository.streamDailyAnalytics(userId, today).collectLatest { analytics ->
                if (analytics != null) {
                    dailyAnalytics = analytics
                    ActiveSessionManager.cachedAnalytics = analytics
                    sessionManager.saveLatestAnalytics(analytics)
                }
            }
        }
    }
}
