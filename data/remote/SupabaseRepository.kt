package com.ruthvik.friday.data.remote

import com.ruthvik.friday.data.model.ActivityLog
import com.ruthvik.friday.data.model.DailyAnalytics
import com.ruthvik.friday.data.model.UserProfile
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.withContext

object SupabaseRepository {
    
    suspend fun saveProfile(profile: UserProfile): Pair<UserProfile?, String?> {
        return withContext(Dispatchers.IO) {
            try {
                val existing = supabaseClient.postgrest["profiles"]
                    .select {
                        filter {
                            eq("email", profile.email)
                        }
                    }.decodeSingleOrNull<UserProfile>()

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
                    .select {
                        filter {
                            eq("id", userId)
                        }
                    }.decodeSingleOrNull<UserProfile>()
            } catch (e: Exception) {
                null
            }
        }
    }

    suspend fun insertActivityLog(log: ActivityLog): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                supabaseClient.postgrest["activity_logs"].insert(log)
                true
            } catch (e: Exception) {
                false
            }
        }
    }

    fun streamDailyAnalytics(userId: String, date: String): Flow<DailyAnalytics?> = flow {
        // Initial fetch
        emit(getDailyAnalytics(userId, date))

        // Subscription for instant push
        val channel = supabaseClient.realtime.channel("daily_updates_$userId")
        val changeFlow = channel.postgresChangeFlow<PostgresAction>(schema = "public") {
            table = "daily_analytics"
            // Note: filter might need proper RLS or broad listening + client-side filtering
        }
        
        channel.subscribe()
        
        // Listen and trigger immediate re-fetch on ANY change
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
                    }.decodeSingleOrNull<DailyAnalytics>()
            } catch (e: Exception) {
                null
            }
        }
    }
}
