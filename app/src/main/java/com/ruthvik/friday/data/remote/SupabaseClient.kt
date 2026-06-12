package com.ruthvik.friday.data.remote

import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.realtime.Realtime
import io.ktor.client.engine.android.Android

object SupabaseConfig {
    // This is correct from your logs
    const val SUPABASE_URL = "https://wvuficefqvesnpjlhqok.supabase.co"
    
    // ACTION REQUIRED: Paste your FULL copied 'anon' key here
    const val SUPABASE_KEY = "sb_publishable_caopr7UzZizSAwOPzBGvkg_XxFWVAEo"
}

val supabaseClient = createSupabaseClient(
    supabaseUrl = SupabaseConfig.SUPABASE_URL,
    supabaseKey = SupabaseConfig.SUPABASE_KEY
) {
    // Optimized for Android
    httpEngine = Android.create()

    install(Auth)
    install(Postgrest)
    install(Realtime)
}
