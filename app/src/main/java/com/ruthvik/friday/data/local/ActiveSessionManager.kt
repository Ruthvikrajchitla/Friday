package com.ruthvik.friday.data.local

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.ruthvik.friday.data.model.DailyAnalytics
import com.ruthvik.friday.data.model.UserProfile
import com.ruthvik.friday.data.model.ActivityLog
import com.ruthvik.friday.data.remote.SupabaseRepository
import kotlinx.coroutines.*
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.IsoFields
import java.util.*

object ActiveSessionManager {
    var currentUserId: String = ""
    var cachedProfile by mutableStateOf<UserProfile?>(null)
    var cachedAnalytics by mutableStateOf<DailyAnalytics?>(null)

    var isRunning by mutableStateOf(false)
    var activeActivityName by mutableStateOf("")
    var activeCategoryName by mutableStateOf("")
    var startTimeIso by mutableStateOf("")
    var elapsedTimeSeconds by mutableStateOf(0L)
    
    var onSessionEnded: (() -> Unit)? = null

    private var timerJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.Main + Job())

    fun startSession(activityName: String, categoryName: String) {
        if (isRunning) return
        activeActivityName = activityName
        activeCategoryName = categoryName
        startTimeIso = ZonedDateTime.now().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)
        
        isRunning = true
        elapsedTimeSeconds = 0
        
        timerJob = scope.launch {
            while (isActive) {
                delay(1000)
                elapsedTimeSeconds++
            }
        }
    }

    fun stopSession() {
        val duration = (elapsedTimeSeconds / 60).toInt()
        val endTimeIso = ZonedDateTime.now().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)
        val now = LocalDate.now()
        
        if (currentUserId.isEmpty()) {
            isRunning = false
            timerJob?.cancel()
            return
        }

        val log = ActivityLog(
            user_id = currentUserId,
            activity_id = null,
            activity_name = activeActivityName,
            category_id = null,
            category_name = activeCategoryName,
            start_time = startTimeIso,
            end_time = endTimeIso,
            duration_minutes = duration,
            date = now.toString(),
            week = now.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR),
            month = now.monthValue,
            year = now.year
        )

        scope.launch {
            val wasSaved = SupabaseRepository.insertActivityLog(log)
            if (wasSaved) {
                // Trigger instant global refresh for all active ViewModels
                SupabaseRepository.triggerLocalRefresh()
            }
        }

        isRunning = false
        timerJob?.cancel()
        timerJob = null
    }

    fun formatTime(): String {
        val hours = elapsedTimeSeconds / 3600
        val minutes = (elapsedTimeSeconds % 3600) / 60
        val seconds = elapsedTimeSeconds % 60
        return if (hours > 0) {
            String.format(Locale.getDefault(), "%02d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
        }
    }
}
