package com.ruthvik.friday.data.remote

import com.ruthvik.friday.data.model.Activity
import com.ruthvik.friday.data.model.ActivityLog
import com.ruthvik.friday.data.model.DailyAnalytics
import com.ruthvik.friday.data.model.Goal
import com.ruthvik.friday.data.model.PlannerItem
import com.ruthvik.friday.data.model.UserProfile
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import java.time.LocalDate

object SupabaseRepository {
    
    private val _refreshTrigger = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val refreshTrigger: SharedFlow<Unit> = _refreshTrigger.asSharedFlow()

    fun triggerLocalRefresh() {
        _refreshTrigger.tryEmit(Unit)
    }

    suspend fun saveProfile(profile: UserProfile): Pair<UserProfile?, String?> {
        return withContext(Dispatchers.IO) {
            try {
                val existing = supabaseClient.postgrest["profiles"]
                    .select { filter { eq("email", profile.email) } }
                    .decodeSingleOrNull<UserProfile>()

                if (existing != null) return@withContext existing to null

                supabaseClient.postgrest["profiles"].insert(profile)
                profile to null
            } catch (e: Exception) {
                null to (e.message ?: e.toString())
            }
        }
    }

    suspend fun getProfileById(userId: String): UserProfile? {
        return withContext(Dispatchers.IO) {
            try {
                supabaseClient.postgrest["profiles"]
                    .select { filter { eq("id", userId) } }
                    .decodeSingleOrNull<UserProfile>()
            } catch (e: Exception) {
                null
            }
        }
    }

    suspend fun updateProfile(profile: UserProfile): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                supabaseClient.postgrest["profiles"].update(profile) {
                    filter { eq("id", profile.id) }
                }
                triggerLocalRefresh()
                true
            } catch (e: Exception) {
                false
            }
        }
    }

    suspend fun insertActivityLog(log: ActivityLog): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                supabaseClient.postgrest["activity_logs"].insert(log)
                recalculateDailyAnalytics(log.user_id, log.date, notifyRefresh = false)
                true
            } catch (e: Exception) {
                android.util.Log.e("LifeOS", "Error inserting activity log: ${e.message}", e)
                false
            }
        }
    }

    suspend fun getActivitiesByCategory(categoryName: String, userId: String): List<Activity> {
        return withContext(Dispatchers.IO) {
            try {
                val result = supabaseClient.postgrest["activities"]
                    .select { filter { eq("category_name", categoryName) } }
                    .decodeList<Activity>()
                result.filter { it.user_id == userId || !it.is_custom }
            } catch (e: Exception) {
                emptyList()
            }
        }
    }

    suspend fun addCustomActivity(activity: Activity): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                supabaseClient.postgrest["activities"].insert(activity)
                true
            } catch (e: Exception) {
                false
            }
        }
    }

    suspend fun getPlannerItemsForDay(userId: String, dayName: String): List<PlannerItem> {
        return withContext(Dispatchers.IO) {
            try {
                // 1. Fetch static planner items (schedule)
                val items = supabaseClient.postgrest["planner_items"]
                    .select {
                        filter {
                            eq("user_id", userId)
                            eq("day_name", dayName)
                        }
                    }.decodeList<PlannerItem>()
                    .sortedBy { it.activity_name.lowercase() }

                // 2. Fetch logs for the current week's occurrence of this day to determine completion
                val today = LocalDate.now()
                val targetDayOfWeek = try {
                    java.time.DayOfWeek.valueOf(dayName.uppercase())
                } catch (e: Exception) {
                    today.dayOfWeek
                }
                
                // Calculate the date for the selected dayName in the current week
                val targetDate = today.with(java.time.temporal.TemporalAdjusters.nextOrSame(targetDayOfWeek))
                    .minusWeeks(if (today.dayOfWeek.value < targetDayOfWeek.value) 1 else 0)
                    // Simplified: just use the occurrence in the current 7-day window
                    // Let's just use the current date if we are looking at "Today"
                
                val displayDate = if (dayName.equals(today.dayOfWeek.name, true)) today else {
                    // For other days, we just check if they were completed in the last 7 days
                    // But for simplicity in a "Weekly Routine", let's check logs for TODAY if dayName matches today.
                    // If viewing another day, completion status isn't as critical as the routine itself.
                    null
                }

                if (displayDate != null) {
                    val logsForDay = getActivityLogsForRange(userId, displayDate.toString(), displayDate.toString())
                    items.forEach { item ->
                        item.is_completed = logsForDay.any { 
                            it.activity_name.equals(item.activity_name, ignoreCase = true) && 
                            it.category_name.equals(item.category_name, ignoreCase = true) 
                        }
                    }
                }
                
                items
            } catch (e: Exception) {
                emptyList()
            }
        }
    }

    suspend fun markPlannerItemCompleted(itemId: String, isCompleted: Boolean): Boolean {
        // This is now a no-op because completion is derived from ActivityLogs
        // We return true to avoid breaking existing UI code until it's fully cleaned up
        triggerLocalRefresh()
        return true
    }

    suspend fun addPlannerItem(item: PlannerItem): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                supabaseClient.postgrest["planner_items"].insert(item)
                triggerLocalRefresh()
                true
            } catch (e: Exception) {
                false
            }
        }
    }

    suspend fun deletePlannerItem(itemId: String): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                supabaseClient.postgrest["planner_items"].delete { filter { eq("id", itemId) } }
                triggerLocalRefresh()
                true
            } catch (e: Exception) {
                false
            }
        }
    }

    suspend fun updatePlannerItemMinutes(itemId: String, plannedMinutes: Int): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                supabaseClient.postgrest["planner_items"].update(
                    mapOf("planned_minutes" to plannedMinutes)
                ) { filter { eq("id", itemId) } }
                true
            } catch (e: Exception) {
                false
            }
        }
    }

    // --- GOALS ---
    suspend fun createGoal(goal: Goal): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                supabaseClient.postgrest["goals"].insert(goal)
                triggerLocalRefresh()
                true
            } catch (e: Exception) {
                false
            }
        }
    }

    suspend fun getGoals(userId: String): List<Goal> {
        return withContext(Dispatchers.IO) {
            try {
                supabaseClient.postgrest["goals"]
                    .select { filter { eq("user_id", userId) } }
                    .decodeList<Goal>()
            } catch (e: Exception) {
                emptyList()
            }
        }
    }

    suspend fun deleteGoal(goalId: String): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                supabaseClient.postgrest["goals"].delete { filter { eq("id", goalId) } }
                triggerLocalRefresh()
                true
            } catch (e: Exception) {
                false
            }
        }
    }

    fun streamDailyAnalytics(userId: String, date: String): Flow<DailyAnalytics?> = flow {
        emit(getDailyAnalytics(userId, date))
        val channel = supabaseClient.realtime.channel("daily_updates_$userId")
        val changeFlow = channel.postgresChangeFlow<PostgresAction>(schema = "public") {
            table = "daily_analytics"
        }
        channel.subscribe()
        emitAll(changeFlow.onEach { 
            android.util.Log.d("LifeOS", "Supabase: Realtime Event Triggered!") 
        }.map { 
            getDailyAnalytics(userId, date) 
        })
    }

    suspend fun getDailyAnalytics(userId: String, date: String): DailyAnalytics? {
        return withContext(Dispatchers.IO) {
            try {
                supabaseClient.postgrest["daily_analytics"]
                    .select {
                        filter {
                            eq("user_id", userId)
                            eq("date", date)
                        }
                    }.decodeList<DailyAnalytics>()
                    .firstOrNull()
            } catch (e: Exception) {
                null
            }
        }
    }

    suspend fun getActivityLogsForRange(userId: String, startDate: String, endDate: String): List<ActivityLog> {
        return withContext(Dispatchers.IO) {
            try {
                supabaseClient.postgrest["activity_logs"]
                    .select {
                        filter {
                            eq("user_id", userId)
                            gte("date", startDate)
                            lte("date", endDate)
                        }
                    }.decodeList<ActivityLog>()
            } catch (e: Exception) {
                emptyList()
            }
        }
    }

    suspend fun getAllActivityLogs(userId: String): List<ActivityLog> {
        return withContext(Dispatchers.IO) {
            try {
                supabaseClient.postgrest["activity_logs"]
                    .select { filter { eq("user_id", userId) } }
                    .decodeList<ActivityLog>()
            } catch (e: Exception) {
                emptyList()
            }
        }
    }

    suspend fun getAnalyticsForRange(userId: String, startDate: String, endDate: String): List<DailyAnalytics> {
        return withContext(Dispatchers.IO) {
            try {
                supabaseClient.postgrest["daily_analytics"]
                    .select {
                        filter {
                            eq("user_id", userId)
                            gte("date", startDate)
                            lte("date", endDate)
                        }
                    }.decodeList<DailyAnalytics>()
            } catch (e: Exception) {
                emptyList()
            }
        }
    }

    suspend fun getAllAnalytics(userId: String): List<DailyAnalytics> {
        return withContext(Dispatchers.IO) {
            try {
                supabaseClient.postgrest["daily_analytics"]
                    .select { filter { eq("user_id", userId) } }
                    .decodeList<DailyAnalytics>()
            } catch (e: Exception) {
                emptyList()
            }
        }
    }

    suspend fun updateSocialMinutes(userId: String, date: String, minutes: Int, notifyRefresh: Boolean = true): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                recalculateDailyAnalytics(userId = userId, date = date, screenTimeOverride = minutes, notifyRefresh = false)
                if (notifyRefresh) triggerLocalRefresh()
                true
            } catch (e: Exception) {
                false
            }
        }
    }

    suspend fun updateFitnessMinutes(userId: String, date: String, minutes: Int, notifyRefresh: Boolean = true): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                val existing = getDailyAnalytics(userId, date)
                if (existing?.automated_fitness_minutes == minutes) return@withContext true

                recalculateDailyAnalytics(userId = userId, date = date, fitnessTimeOverride = minutes, notifyRefresh = false)
                if (notifyRefresh) triggerLocalRefresh()
                true
            } catch (e: Exception) {
                false
            }
        }
    }

    suspend fun recalculateDailyAnalytics(
        userId: String,
        date: String,
        screenTimeOverride: Int? = null,
        fitnessTimeOverride: Int? = null,
        notifyRefresh: Boolean = true
    ): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                val logs = getActivityLogsForRange(userId, date, date)
                val dayName = LocalDate.parse(date).dayOfWeek.name.lowercase().replaceFirstChar { it.uppercase() }
                val plannerItems = getPlannerItemsForDay(userId, dayName)
                
                val existingData = try {
                    supabaseClient.postgrest["daily_analytics"]
                        .select {
                            filter {
                                eq("user_id", userId)
                                eq("date", date)
                            }
                        }.decodeSingleOrNull<JsonObject>()
                } catch (e: Exception) { null }

                val currentScreenTime = screenTimeOverride ?: existingData?.get("screen_time_minutes")?.jsonPrimitive?.intOrNull ?: 0
                val automatedFitnessTime = fitnessTimeOverride ?: existingData?.get("automated_fitness_minutes")?.jsonPrimitive?.intOrNull ?: 0

                val fitnessManual = logs.categoryMinutes("Fitness")
                val workMins = logs.categoryMinutes("Work")
                val academicsMins = logs.categoryMinutes("Academics")
                val gamingMins = logs.categoryMinutes("Gaming")
                
                val fitnessTotal = fitnessManual + automatedFitnessTime
                val trackedTotal = logs.sumOf { it.duration_minutes } + automatedFitnessTime
                val personalMins = (trackedTotal - (fitnessTotal + workMins + academicsMins + gamingMins)).coerceAtLeast(0)

                // 1) PRODUCTIVITY (30 pts)
                val prodRaw = (workMins * 0.4f) + (academicsMins * 0.4f) + (fitnessTotal * 0.15f) + (personalMins * 0.05f)
                val productivityScore = ((prodRaw / 180f) * 30f).coerceIn(0f, 30f)

                // 2) HEALTH (25 pts)
                val healthRaw = (fitnessTotal * 0.7f) + (personalMins * 0.2f) + (gamingMins * 0.1f)
                val healthScore = ((healthRaw / 60f) * 25f).coerceIn(0f, 25f)

                // 3) CONSISTENCY (20 pts)
                // Logic: Does the user have logs that match the names of items in today's planner?
                val plannerItemNames = plannerItems.map { it.activity_name.lowercase().trim() }
                val loggedActivityNames = logs.map { it.activity_name.lowercase().trim() }
                val matchedTasks = plannerItemNames.count { it in loggedActivityNames }
                
                val plannerRatio = if (plannerItemNames.isNotEmpty()) matchedTasks.toFloat() / plannerItemNames.size else 0.5f
                val activityRatio = if (trackedTotal > 0) 1f else 0f
                val consistencyScore = (plannerRatio * 16f) + (activityRatio * 4f)

                // 4) BALANCE (15 pts)
                val activeAreas = listOf(workMins, academicsMins, fitnessTotal, personalMins, gamingMins).count { it > 0 }
                val balanceScore = (activeAreas / 5f) * 15f

                // 5) FOCUS (10 pts)
                val focusRaw = (workMins * 0.4f) + (fitnessTotal * 0.4f) + (academicsMins * 0.2f)
                val focusScore = ((focusRaw / 120f) * 10f).coerceIn(0f, 10f)

                // PENALTIES
                var penalty = 0f
                if (gamingMins > 60) penalty += ((gamingMins - 60) / 15f) * 2f
                if (currentScreenTime > 120) penalty += ((currentScreenTime - 120) / 30f) * 3f

                val calculatedTodayPerformance = (productivityScore + healthScore + consistencyScore + balanceScore + focusScore - penalty).coerceIn(0f, 100f)

                // 7-DAY INERTIA LOGIC (Smoothing for ALL pillars and total score)
                val previousDays = getAnalyticsForRange(userId, LocalDate.parse(date).minusDays(7).toString(), LocalDate.parse(date).minusDays(1).toString())
                
                var finalProd = productivityScore
                var finalHealth = healthScore
                var finalCons = consistencyScore
                var finalBal = balanceScore
                var finalFocus = focusScore
                var finalLifeScore = calculatedTodayPerformance.roundToInt()

                if (previousDays.isNotEmpty()) {
                    val prodAvg = previousDays.map { it.productivity_score }.average().toFloat()
                    val healthAvg = previousDays.map { it.health_score }.average().toFloat()
                    val consAvg = previousDays.map { it.consistency_score }.average().toFloat()
                    val balAvg = previousDays.map { it.balance_score }.average().toFloat()
                    val focusAvg = previousDays.map { it.focus_score }.average().toFloat()
                    val scoreAvg = previousDays.map { it.life_score.toFloat() }.average().toFloat()

                    finalProd = (productivityScore * 0.3f + prodAvg * 0.7f)
                    finalHealth = (healthScore * 0.3f + healthAvg * 0.7f)
                    finalCons = (consistencyScore * 0.3f + consAvg * 0.7f)
                    finalBal = (balanceScore * 0.3f + balAvg * 0.7f)
                    finalFocus = (focusScore * 0.3f + focusAvg * 0.7f)
                    finalLifeScore = (calculatedTodayPerformance * 0.3f + scoreAvg * 0.7f).roundToInt()
                }

                val analytics = DailyAnalytics(
                    user_id = userId, date = date,
                    total_tracked_minutes = trackedTotal,
                    productive_minutes = workMins + academicsMins,
                    gaming_minutes = gamingMins,
                    fitness_minutes = fitnessTotal,
                    automated_fitness_minutes = automatedFitnessTime,
                    work_minutes = workMins, academics_minutes = academicsMins,
                    personal_minutes = personalMins, screen_time_minutes = currentScreenTime,
                    life_score = finalLifeScore,
                    productivity_score = finalProd,
                    health_score = finalHealth,
                    consistency_score = finalCons,
                    balance_score = finalBal,
                    focus_score = finalFocus
                )

                supabaseClient.postgrest["daily_analytics"].upsert(analytics) { onConflict = "user_id,date" }
                if (notifyRefresh) triggerLocalRefresh()
                true
            } catch (e: Exception) {
                android.util.Log.e("LifeOS", "Error recalculating: ${e.message}")
                false
            }
        }
    }

    private fun List<ActivityLog>.categoryMinutes(categoryName: String): Int {
        return filter { it.category_name.equals(categoryName, ignoreCase = true) }.sumOf { it.duration_minutes }
    }
}
