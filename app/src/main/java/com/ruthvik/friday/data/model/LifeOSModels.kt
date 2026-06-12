package com.ruthvik.friday.data.model

import androidx.compose.ui.graphics.Color
import kotlinx.serialization.Serializable

@Serializable
data class UserProfile(
    val id: String = java.util.UUID.randomUUID().toString(),
    val name: String,
    val email: String,
    val age: Int
)

@Serializable
data class Activity(
    val id: String = java.util.UUID.randomUUID().toString(),
    val user_id: String? = null,
    val category_name: String,
    val name: String,
    val is_custom: Boolean = false
)

@Serializable
data class ActivityLog(
    val id: String? = null,
    val user_id: String,
    val activity_id: String? = null,
    val activity_name: String,
    val category_id: String? = null,
    val category_name: String,
    val start_time: String,
    val end_time: String? = null,
    val duration_minutes: Int,
    val date: String,
    val week: Int,
    val month: Int,
    val year: Int
)

@Serializable
data class DailyAnalytics(
    val user_id: String,
    val date: String,
    val total_tracked_minutes: Int = 0,
    val productive_minutes: Int = 0,
    val gaming_minutes: Int = 0,
    val fitness_minutes: Int = 0,
    val work_minutes: Int = 0,
    val academics_minutes: Int = 0,
    val personal_minutes: Int = 0,
    val automated_fitness_minutes: Int = 0, // NEW: Stores Google Fit data separately
    val sleep_minutes: Int = 0,
    val screen_time_minutes: Int = 0,
    val life_score: Int = 0,
    val productivity_score: Float = 0f,
    val health_score: Float = 0f,
    val consistency_score: Float = 0f,
    val balance_score: Float = 0f,
    val focus_score: Float = 0f,
    val category_breakdown: String? = null
)

@Serializable
data class ScreenTimeLog(
    val user_id: String,
    val date: String,
    val social_minutes: Int,
    val gaming_minutes: Int,
    val productive_minutes: Int,
    val total_minutes: Int
)

@Serializable
data class PlannerItem(
    val id: String = java.util.UUID.randomUUID().toString(),
    val user_id: String,
    val day_name: String,
    val category_name: String,
    val activity_name: String,
    val planned_minutes: Int,
    @kotlinx.serialization.Transient
    var is_completed: Boolean = false // Now handled dynamically by checking ActivityLogs
)

@Serializable
data class Goal(
    val id: String = java.util.UUID.randomUUID().toString(),
    val user_id: String,
    val name: String,
    val target_hours: Int,
    val current_hours: Double = 0.0,
    val deadline: String, // ISO Date
    val category_name: String,
    val created_at: String = java.time.Instant.now().toString()
)

data class PieChartData(
    val label: String,
    val value: Float,
    val color: Color,
    val durationText: String
)
