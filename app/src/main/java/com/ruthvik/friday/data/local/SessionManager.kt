package com.ruthvik.friday.data.local

import android.content.Context
import android.content.SharedPreferences

import com.ruthvik.friday.data.model.DailyAnalytics
import com.ruthvik.friday.data.model.UserProfile
import kotlinx.serialization.json.Json
import kotlinx.serialization.encodeToString

class SessionManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("LifeOS_Prefs", Context.MODE_PRIVATE)

    companion object {
        private const val USER_ID_KEY = "user_id"
        private const val ONBOARDING_COMPLETE_KEY = "onboarding_complete"
        private const val USER_PROFILE_KEY = "user_profile"
        private const val LATEST_ANALYTICS_KEY = "latest_analytics"
    }

    fun saveUserId(userId: String) {
        prefs.edit().putString(USER_ID_KEY, userId).apply()
        prefs.edit().putBoolean(ONBOARDING_COMPLETE_KEY, true).apply()
    }

    fun saveUserProfile(profile: UserProfile) {
        val json = Json.encodeToString(profile)
        prefs.edit().putString(USER_PROFILE_KEY, json).apply()
    }

    fun saveLatestAnalytics(analytics: DailyAnalytics) {
        val json = Json.encodeToString(analytics)
        prefs.edit().putString(LATEST_ANALYTICS_KEY, json).apply()
    }

    fun getUserProfile(): UserProfile? {
        val json = prefs.getString(USER_PROFILE_KEY, null) ?: return null
        return try {
            Json.decodeFromString<UserProfile>(json)
        } catch (e: Exception) {
            null
        }
    }

    fun getLatestAnalytics(): DailyAnalytics? {
        val json = prefs.getString(LATEST_ANALYTICS_KEY, null) ?: return null
        return try {
            Json.decodeFromString<DailyAnalytics>(json)
        } catch (e: Exception) {
            null
        }
    }

    fun getUserId(): String? {
        return prefs.getString(USER_ID_KEY, null)
    }

    fun isOnboardingComplete(): Boolean {
        return prefs.getBoolean(ONBOARDING_COMPLETE_KEY, false)
    }

    fun logout() {
        prefs.edit().clear().apply()
    }
}
