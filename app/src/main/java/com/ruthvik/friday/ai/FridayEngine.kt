package com.ruthvik.friday.ai

import com.ruthvik.friday.data.local.ActiveSessionManager
import com.ruthvik.friday.data.model.ActivityLog
import com.ruthvik.friday.data.model.Goal
import com.ruthvik.friday.data.model.PlannerItem
import com.ruthvik.friday.data.remote.SupabaseRepository
import kotlinx.serialization.json.*
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.IsoFields

object FridayEngine {

    suspend fun executeTool(jsonCommand: String): String {
        return try {
            val json = Json.parseToJsonElement(jsonCommand).jsonObject
            val tool = json["tool"]?.jsonPrimitive?.content ?: return "Unknown tool"
            val userId = ActiveSessionManager.currentUserId

            when (tool) {
                "create_goal" -> {
                    val name = json["goal_name"]?.jsonPrimitive?.content ?: ""
                    val hours = json["target_hours"]?.jsonPrimitive?.intOrNull ?: 0
                    val category = inferCategory(name)
                    val goal = Goal(
                        user_id = userId,
                        name = name,
                        target_hours = hours,
                        deadline = LocalDate.now().plusMonths(3).toString(),
                        category_name = category
                    )
                    if (SupabaseRepository.createGoal(goal)) "Goal '$name' ($category) created successfully for $hours hours."
                    else "Failed to create goal."
                }

                "start_timer" -> {
                    val activity = json["activity"]?.jsonPrimitive?.content ?: ""
                    val category = inferCategory(activity)
                    ActiveSessionManager.startSession(activity, category)
                    "Session started: $activity ($category)."
                }

                "stop_timer" -> {
                    ActiveSessionManager.stopSession()
                    "Session ended and data synced to LifeOS."
                }

                "log_activity" -> {
                    val activity = json["activity"]?.jsonPrimitive?.content ?: ""
                    val mins = json["minutes"]?.jsonPrimitive?.intOrNull ?: 0
                    val category = inferCategory(activity)
                    val now = LocalDate.now()
                    val log = ActivityLog(
                        user_id = userId,
                        activity_name = activity,
                        category_name = category,
                        duration_minutes = mins,
                        start_time = LocalTime.now().toString(),
                        date = now.toString(),
                        week = now.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR),
                        month = now.monthValue,
                        year = now.year
                    )
                    if (SupabaseRepository.insertActivityLog(log)) "$mins mins of $activity ($category) logged."
                    else "Failed to log activity."
                }

                "create_planner_item" -> {
                    val activity = json["activity"]?.jsonPrimitive?.content ?: ""
                    val category = inferCategory(activity)
                    val item = PlannerItem(
                        user_id = userId,
                        day_name = LocalDate.now().dayOfWeek.name.lowercase().replaceFirstChar { it.uppercase() },
                        category_name = category,
                        activity_name = activity,
                        planned_minutes = 60
                    )
                    if (SupabaseRepository.addPlannerItem(item)) "Added '$activity' to today's schedule under $category."
                    else "Failed to add to planner."
                }

                else -> "Tool '$tool' is not yet supported by Friday AI OS."
            }
        } catch (e: Exception) {
            "Friday Error: ${e.message}"
        }
    }

    private fun inferCategory(activity: String): String {
        val name = activity.lowercase()
        return when {
            name.contains("gym") || name.contains("run") || name.contains("workout") || name.contains("walk") || name.contains("fitness") -> "Fitness"
            name.contains("coding") || name.contains("work") || name.contains("app") || name.contains("meeting") || name.contains("dev") -> "Work"
            name.contains("study") || name.contains("read") || name.contains("academics") || name.contains("exam") || name.contains("class") || name.contains("c++") || name.contains("java") || name.contains("dsa") -> "Academics"
            name.contains("game") || name.contains("play") || name.contains("gaming") || name.contains("ps5") || name.contains("xbox") -> "Gaming"
            else -> "Personal"
        }
    }
}
