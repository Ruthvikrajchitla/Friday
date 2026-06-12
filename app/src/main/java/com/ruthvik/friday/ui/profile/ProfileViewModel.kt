package com.ruthvik.friday.ui.profile

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ruthvik.friday.data.local.ActiveSessionManager
import com.ruthvik.friday.data.local.SessionManager
import com.ruthvik.friday.data.model.UserProfile
import com.ruthvik.friday.data.remote.SupabaseRepository
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.time.LocalDate

class ProfileViewModel(application: Application) : AndroidViewModel(application) {
    private val sessionManager = SessionManager(application)

    var userProfile by mutableStateOf<UserProfile?>(ActiveSessionManager.cachedProfile)
    var lifetimeHours by mutableStateOf("0h")
    var totalActivities by mutableStateOf("0")
    var uniqueCategories by mutableStateOf("0")
    var longestStreak by mutableStateOf("0d")
    var currentStreak by mutableStateOf("0-day streak")
    var averageProductiveTime by mutableStateOf("0h 0m")
    var lifeScore by mutableStateOf(0)
    var isLoading by mutableStateOf(false)
    var isUpdating by mutableStateOf(false)

    init {
        loadProfileData()
        viewModelScope.launch {
            SupabaseRepository.refreshTrigger.collectLatest {
                loadProfileData()
            }
        }
    }

    private fun loadProfileData() {
        val userId = ActiveSessionManager.currentUserId
        if (userId.isEmpty()) return

        viewModelScope.launch {
            isLoading = true
            val profile = SupabaseRepository.getProfileById(userId)
            if (profile != null) {
                userProfile = profile
                ActiveSessionManager.cachedProfile = profile
                sessionManager.saveUserProfile(profile)
            }
            
            val allAnalytics = SupabaseRepository.getAllAnalytics(userId)
            val allLogs = SupabaseRepository.getAllActivityLogs(userId)

            // Update latest analytics cache if available
            allAnalytics.sortedByDescending { it.date }.firstOrNull()?.let { latest ->
                ActiveSessionManager.cachedAnalytics = latest
                sessionManager.saveLatestAnalytics(latest)
            }
            
            calculateStats(allAnalytics, allLogs)
            isLoading = false
        }
    }

    private fun calculateStats(analytics: List<com.ruthvik.friday.data.model.DailyAnalytics>, logs: List<com.ruthvik.friday.data.model.ActivityLog>) {
        if (analytics.isEmpty()) return

        // Lifetime Hours
        val totalMinutes = analytics.sumOf { it.total_tracked_minutes }
        lifetimeHours = "${totalMinutes / 60}h"

        // Activities and Categories
        totalActivities = logs.size.toString()
        uniqueCategories = logs.map { it.category_name }.distinct().size.toString()

        // Average Productive Time
        val totalProductiveMinutes = analytics.sumOf { it.productive_minutes }
        val avgMins = if (analytics.isNotEmpty()) totalProductiveMinutes / analytics.size else 0
        averageProductiveTime = "${avgMins / 60}h ${avgMins % 60}m"

        // Latest Life Score
        lifeScore = analytics.sortedByDescending { it.date }.firstOrNull()?.life_score ?: 0

        // Streaks
        val activeDates = analytics.filter { it.total_tracked_minutes > 0 }
            .map { LocalDate.parse(it.date) }
            .sortedDescending()

        if (activeDates.isNotEmpty()) {
            // Current Streak
            var currentS = 0
            var checkDate = LocalDate.now()
            
            // Check if today is tracked, if not start from yesterday
            if (!activeDates.contains(checkDate)) {
                checkDate = checkDate.minusDays(1)
            }

            for (date in activeDates) {
                if (date == checkDate) {
                    currentS++
                    checkDate = checkDate.minusDays(1)
                } else if (date.isBefore(checkDate)) {
                    break
                }
            }
            currentStreak = "$currentS-day streak"

            // Longest Streak
            var maxS = 0
            var tempS = 0
            val sortedAsc = activeDates.sorted()
            if (sortedAsc.isNotEmpty()) {
                var expectedDate = sortedAsc[0]
                for (date in sortedAsc) {
                    if (date == expectedDate) {
                        tempS++
                    } else {
                        maxS = maxOf(maxS, tempS)
                        tempS = 1
                    }
                    expectedDate = date.plusDays(1)
                }
                maxS = maxOf(maxS, tempS)
            }
            longestStreak = "${maxS}d"
        }
    }

    fun updateProfile(name: String, age: Int) {
        val current = userProfile ?: return
        viewModelScope.launch {
            isUpdating = true
            val updated = current.copy(name = name, age = age)
            if (SupabaseRepository.updateProfile(updated)) {
                userProfile = updated
                ActiveSessionManager.cachedProfile = updated
                sessionManager.saveUserProfile(updated)
            }
            isUpdating = false
        }
    }
}
