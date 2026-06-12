package com.ruthvik.friday.data.utils

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import java.time.Instant
import java.time.ZonedDateTime
import kotlin.math.roundToInt

object HealthConnectHelper {

    val permissions = setOf(
        HealthPermission.getReadPermission(ExerciseSessionRecord::class),
        HealthPermission.getReadPermission(StepsRecord::class),
        HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class)
    )

    fun isAvailable(context: Context): Boolean {
        return HealthConnectClient.getSdkStatus(context) == HealthConnectClient.SDK_AVAILABLE
    }

    suspend fun hasAllPermissions(context: Context): Boolean {
        if (!isAvailable(context)) return false
        val client = HealthConnectClient.getOrCreate(context)
        val granted = client.permissionController.getGrantedPermissions()
        return granted.containsAll(permissions)
    }

    suspend fun getTodayExerciseMinutes(context: Context): Int {
        if (!hasAllPermissions(context)) return 0
        
        try {
            val client = HealthConnectClient.getOrCreate(context)
            val now = Instant.now()
            val startOfDay = ZonedDateTime.now().toLocalDate().atStartOfDay(ZonedDateTime.now().zone).toInstant()
            
            val activeMinutesSet = mutableSetOf<Long>()

            // 1. Fetch and process explicit exercise sessions
            val sessionsRequest = ReadRecordsRequest(
                recordType = ExerciseSessionRecord::class,
                timeRangeFilter = TimeRangeFilter.between(startOfDay, now)
            )
            val sessionsResponse = client.readRecords(sessionsRequest)
            for (session in sessionsResponse.records) {
                val startMin = session.startTime.toEpochMilli() / 60000
                val endMin = session.endTime.toEpochMilli() / 60000
                for (m in startMin..endMin) {
                    activeMinutesSet.add(m)
                }
            }

            // 2. Fetch raw steps and distribute them across minutes
            val stepsRequest = ReadRecordsRequest(
                recordType = StepsRecord::class,
                timeRangeFilter = TimeRangeFilter.between(startOfDay, now)
            )
            val stepsResponse = client.readRecords(stepsRequest)
            
            val stepsMap = mutableMapOf<Long, Double>()
            for (record in stepsResponse.records) {
                val startMin = record.startTime.toEpochMilli() / 60000
                val endMin = record.endTime.toEpochMilli() / 60000
                val steps = record.count
                val durationMins = (endMin - startMin + 1).toInt()
                
                if (durationMins <= 1) {
                    stepsMap[startMin] = (stepsMap[startMin] ?: 0.0) + steps.toDouble()
                } else {
                    val stepsPerMin = steps.toDouble() / durationMins
                    for (m in startMin..endMin) {
                        stepsMap[m] = (stepsMap[m] ?: 0.0) + stepsPerMin
                    }
                }
            }

            // Count any minute with >= 10 steps as active/move minute
            val stepActiveMinutesCount = stepsMap.filter { it.value >= 10.0 }.keys
            activeMinutesSet.addAll(stepActiveMinutesCount)
            
            val total = activeMinutesSet.size
            android.util.Log.d("LifeOS", "HealthConnect: Exact Active Minutes computed: $total (Sessions: ${sessionsResponse.records.size}, Steps Records: ${stepsResponse.records.size})")
            
            return total
        } catch (e: Exception) {
            android.util.Log.e("LifeOS", "HealthConnect: Error: ${e.message}")
            return 0
        }
    }
}
