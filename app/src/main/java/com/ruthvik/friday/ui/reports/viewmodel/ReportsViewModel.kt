package com.ruthvik.friday.ui.reports.viewmodel

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ruthvik.friday.data.local.ActiveSessionManager
import com.ruthvik.friday.data.model.ActivityLog
import com.ruthvik.friday.data.model.DailyAnalytics
import com.ruthvik.friday.data.model.PieChartData
import com.ruthvik.friday.data.remote.SupabaseRepository
import com.ruthvik.friday.data.utils.UsageStatsHelper
import com.ruthvik.friday.ui.theme.*
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

class ReportsViewModel(application: Application) : AndroidViewModel(application) {
    var selectedRange by mutableStateOf(0)
    var mainDistributionData by mutableStateOf<List<PieChartData>>(emptyList())
    var categoryInsights by mutableStateOf<List<CategoryReport>>(emptyList())
    var totalTimeStr by mutableStateOf("0h")
    var productivityScore by mutableStateOf(0f)
    var consistencyScore by mutableStateOf(0f)

    init {
        loadData()
        viewModelScope.launch {
            SupabaseRepository.refreshTrigger.collectLatest {
                loadData()
            }
        }
    }

    fun setRange(range: Int) {
        selectedRange = range
        loadData()
    }

    private fun loadData() {
        viewModelScope.launch {
            val userId = ActiveSessionManager.currentUserId
            if (userId.isEmpty()) return@launch

            val today = LocalDate.now()
            val (start, end) = when (selectedRange) {
                0 -> today to today
                1 -> today.with(java.time.DayOfWeek.MONDAY) to today
                2 -> today.with(TemporalAdjusters.firstDayOfMonth()) to today
                else -> today to today
            }

            var liveTodayScreenTime: Int? = null

            // Sync Screen Time immediately before building reports. Reports use this
            // live value directly so the UI does not wait for Supabase to round-trip.
            if (UsageStatsHelper.hasPermission(getApplication())) {
                liveTodayScreenTime = UsageStatsHelper.getTodaySocialMinutes(getApplication())
                SupabaseRepository.updateSocialMinutes(
                    userId = userId,
                    date = today.toString(),
                    minutes = liveTodayScreenTime,
                    notifyRefresh = false
                )
            }

            val logs = SupabaseRepository.getActivityLogsForRange(userId, start.toString(), end.toString())
            val analyticsList = SupabaseRepository.getAnalyticsForRange(userId, start.toString(), end.toString())

            processReports(logs, analyticsList, today, liveTodayScreenTime)
        }
    }

    private fun processReports(
        logs: List<ActivityLog>,
        analytics: List<DailyAnalytics>,
        today: LocalDate,
        liveTodayScreenTime: Int?
    ) {
        if (analytics.isNotEmpty()) {
            productivityScore = analytics.map { it.productivity_score }.average().toFloat()
            consistencyScore = 84f
        }

        val totalScreenTime = calculateScreenTimeTotal(analytics, today, liveTodayScreenTime)
        val categoryGroups = logs.groupBy { it.category_name }
        
        val categoryColors = mapOf(
            "Fitness" to CategoryFitness,
            "Work" to CategoryWork,
            "Academics" to CategoryAcademics,
            "Gaming" to CategoryGaming,
            "Personal" to CategoryPersonal,
            "Screen Time" to Color(0xFF607D8B)
        )

        val distribution = mutableListOf<PieChartData>()
        
        // Ensure manual categories are listed
        categoryGroups.forEach { (name, group) ->
            val mins = group.sumOf { it.duration_minutes }
            distribution.add(PieChartData(name, mins.toFloat(), categoryColors[name] ?: SurfaceGray, formatMinutes(mins)))
        }

        // PERMANENT: Force add Screen Time to Pie Chart if any exists
        if (totalScreenTime > 0) {
            distribution.add(PieChartData("Screen Time", totalScreenTime.toFloat(), categoryColors["Screen Time"]!!, formatMinutes(totalScreenTime)))
        }

        mainDistributionData = distribution.sortedByDescending { it.value }
        totalTimeStr = formatMinutes(mainDistributionData.sumOf { it.value.toDouble() }.toInt())

        // CATEGORY INSIGHTS: Create cards for every tracked area
        val insights = categoryGroups.map { (catName, catLogs) ->
            val catColor = categoryColors[catName] ?: SurfaceGray
            val activities = catLogs.groupBy { it.activity_name }.map { (actName, actLogs) ->
                val mins = actLogs.sumOf { it.duration_minutes }
                PieChartData(actName, mins.toFloat(), catColor.copy(alpha = 0.8f), formatMinutes(mins))
            }
            val totalMinutes = activities.sumOf { it.value.toInt() }
            CategoryReport(
                catName,
                formatMinutes(totalMinutes),
                "+0%",
                catColor,
                totalMinutes,
                activities.sortedByDescending { it.value }
            )
        }.toMutableList()

        // PERMANENT: Add dedicated Screen Time insight card
        if (totalScreenTime > 0) {
            insights.add(CategoryReport(
                "Screen Time", 
                formatMinutes(totalScreenTime), 
                "Auto-sync", 
                categoryColors["Screen Time"]!!, 
                totalScreenTime,
                listOf(PieChartData("Foreground Usage", totalScreenTime.toFloat(), categoryColors["Screen Time"]!!, formatMinutes(totalScreenTime)))
            ))
        }

        categoryInsights = insights.sortedByDescending { it.totalMinutes }
    }

    private fun calculateScreenTimeTotal(
        analytics: List<DailyAnalytics>,
        today: LocalDate,
        liveTodayScreenTime: Int?
    ): Int {
        val todayString = today.toString()
        val storedMinutes = analytics.sumOf { item ->
            if (item.date == todayString && liveTodayScreenTime != null) 0 else item.screen_time_minutes
        }

        return storedMinutes + (liveTodayScreenTime ?: 0)
    }

    private fun formatMinutes(minutes: Int): String {
        val hours = minutes / 60
        val remaining = minutes % 60
        return if (hours > 0) "${hours}h ${remaining}m" else "${remaining}m"
    }
}

data class CategoryReport(
    val name: String,
    val totalTime: String,
    val growth: String,
    val color: Color,
    val totalMinutes: Int,
    val activities: List<PieChartData>
)
