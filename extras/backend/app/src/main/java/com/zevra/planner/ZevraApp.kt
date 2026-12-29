package com.zevra.planner

import android.app.Application
import android.content.Context
import com.zevra.planner.data.AuthRepository
import com.zevra.planner.data.EventRepository
import com.zevra.planner.data.LocalCache
import com.zevra.planner.data.SettingsStore
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.serializer.KotlinXSerializer
import kotlinx.serialization.json.Json

class ZevraApp : Application() {
    val settings by lazy { SettingsStore(this) }
    val isConfigured = BuildConfig.SUPABASE_URL.startsWith("https://") && BuildConfig.SUPABASE_KEY.isNotBlank()

    /** Only touch this when [isConfigured] is true. */
    val container by lazy { AppContainer(this, settings) }
}

/** Everything the screens share, created once. */
class AppContainer(context: Context, val settings: SettingsStore) {
    private val json = Json { ignoreUnknownKeys = true }
    private val client: SupabaseClient = createSupabaseClient(BuildConfig.SUPABASE_URL, BuildConfig.SUPABASE_KEY) {
        defaultSerializer = KotlinXSerializer(json)
        install(Auth)
        install(Postgrest)
    }
    private val cache = LocalCache(context, json)
    val auth = AuthRepository(client, cache, settings)
    val events = EventRepository(client, cache) { auth.userId }
}
