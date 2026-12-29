package com.zevra.planner.data

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class AuthRepository(
    private val client: SupabaseClient,
    private val cache: LocalCache,
    private val settings: SettingsStore,
) {
    val status: StateFlow<SessionStatus> get() = client.auth.sessionStatus

    /** The last known user keeps cached plans readable when a session can't refresh offline. */
    val userId: String? get() = client.auth.currentUserOrNull()?.id ?: settings.lastUserId
    val email: String get() = client.auth.currentUserOrNull()?.email.orEmpty()

    suspend fun signIn(address: String, secret: String) = attempt {
        client.auth.signInWith(Email) {
            email = address.trim()
            password = secret
        }
    }

    /** Returns true when the person still has to confirm their email before signing in. */
    suspend fun signUp(name: String, address: String, secret: String) = attempt {
        client.auth.signUpWith(Email) {
            email = address.trim()
            password = secret
            data = buildJsonObject { put("full_name", name.trim()) }
        }
        client.auth.currentSessionOrNull() == null
    }

    suspend fun signOut() {
        // Signing out must work offline too, so the local session always goes.
        attempt { client.auth.signOut() }
        attempt { client.auth.clearSession() }
        settings.lastUserId = null
        cache.clear()
    }

    suspend fun name(): Outcome<String> = attempt {
        val id = requireNotNull(userId)
        val name = client.from("profiles").select { filter { eq("id", id) } }.decodeSingle<ProfileDto>().fullName
        settings.name = name
        name
    }

    suspend fun rename(name: String) = attempt {
        val id = requireNotNull(userId)
        client.from("profiles").update({ set("full_name", name.trim()) }) { filter { eq("id", id) } }
        settings.name = name.trim()
    }
}
