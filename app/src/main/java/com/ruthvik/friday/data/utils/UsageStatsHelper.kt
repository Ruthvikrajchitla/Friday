package com.ruthvik.friday.data.utils

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.provider.Settings
import java.util.*

object UsageStatsHelper {
    
    fun hasPermission(context: Context): Boolean {
        val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val time = System.currentTimeMillis()
        val stats = usageStatsManager.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, time - 1000 * 10, time)
        return stats != null && stats.isNotEmpty()
    }

    fun openPermissionSettings(context: Context) {
        context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
    }

    /**
     * Uses the UsageEvents API (the same one used by Digital Wellbeing)
     * to calculate precise device-wide screen-on time between midnight and now.
     */
    fun getTodaySocialMinutes(context: Context): Int {
        val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        val startTime = calendar.timeInMillis
        val endTime = System.currentTimeMillis()

        val events = usageStatsManager.queryEvents(startTime, endTime)
        
        var totalScreenTimeMs = 0L
        var screenOnStartTime = 0L
        
        val activePackages = mutableSetOf<String>()
        var activityOnStartTime = 0L
        var totalActivityTimeMs = 0L

        val event = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            
            // 1. SCREEN_INTERACTIVE (15) / SCREEN_NON_INTERACTIVE (16) events
            if (event.eventType == 15) {
                screenOnStartTime = event.timeStamp
            } else if (event.eventType == 16) {
                if (screenOnStartTime != 0L) {
                    totalScreenTimeMs += (event.timeStamp - screenOnStartTime)
                    screenOnStartTime = 0L
                }
            }

            // 2. Activity foreground union (calculating time when any app/launcher is resumed)
            val pkg = event.packageName
            if (event.eventType == UsageEvents.Event.ACTIVITY_RESUMED) {
                if (activePackages.isEmpty()) {
                    activityOnStartTime = event.timeStamp
                }
                activePackages.add(pkg)
            } else if (event.eventType == UsageEvents.Event.ACTIVITY_PAUSED || event.eventType == UsageEvents.Event.ACTIVITY_STOPPED) {
                activePackages.remove(pkg)
                if (activePackages.isEmpty() && activityOnStartTime != 0L) {
                    totalActivityTimeMs += (event.timeStamp - activityOnStartTime)
                    activityOnStartTime = 0L
                }
            }
        }

        // Handle open states at the end of the query window (now)
        if (screenOnStartTime != 0L) {
            totalScreenTimeMs += (endTime - screenOnStartTime)
        }
        if (activePackages.isNotEmpty() && activityOnStartTime != 0L) {
            totalActivityTimeMs += (endTime - activityOnStartTime)
        }

        // Take the maximum of screen-on events and activity-union events to avoid underreporting
        val finalScreenTimeMs = maxOf(totalScreenTimeMs, totalActivityTimeMs)
        val totalMinutes = (finalScreenTimeMs / (1000 * 60)).toInt()
        
        android.util.Log.d("LifeOS", "UsageStats: Total Interactive Screen Time = ${totalScreenTimeMs / 60000} min, Activity Union Time = ${totalActivityTimeMs / 60000} min. Output = $totalMinutes min.")
        return totalMinutes
    }

    private fun isSystemPackage(packageName: String): Boolean {
        // Broad filters for system/launcher/background processes
        val ignoredPrefixes = listOf(
            "com.android.launcher",
            "com.google.android.apps.nexuslauncher",
            "com.android.systemui",
            "com.miui.", // Xiaomi
            "com.xiaomi.",
            "com.sec.android.", // Samsung
            "com.samsung.",
            "com.google.android.inputmethod",
            "com.google.android.gms",
            "com.android.settings"
        )
        
        // Whitelist user-facing apps that shouldn't be blocked even if they match prefixes
        val whitelist = setOf(
            "com.google.android.youtube",
            "com.google.android.apps.youtube.music",
            "com.google.android.gm",
            "com.google.android.calendar",
            "com.google.android.apps.maps",
            "com.google.android.apps.photos"
        )

        if (whitelist.contains(packageName)) return false
        return ignoredPrefixes.any { packageName.startsWith(it) }
    }
}
