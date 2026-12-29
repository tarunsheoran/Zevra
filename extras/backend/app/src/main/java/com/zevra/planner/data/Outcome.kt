package com.zevra.planner.data

import io.github.jan.supabase.auth.exception.AuthErrorCode
import io.github.jan.supabase.auth.exception.AuthRestException
import io.github.jan.supabase.exceptions.RestException
import io.github.jan.supabase.postgrest.exception.PostgrestRestException
import java.io.IOException
import kotlinx.coroutines.CancellationException

sealed interface Outcome<out T> {
    data class Ok<T>(val value: T) : Outcome<T>
    data class Failed(val message: String, val offline: Boolean = false) : Outcome<Nothing>
}

/** Thrown when someone else saved the event first. */
class EditConflict : Exception()

/** Thrown when the database accepted the request but there was nothing this person may change. */
class NothingChanged : Exception()

suspend fun <T> attempt(block: suspend () -> T): Outcome<T> = try {
    Outcome.Ok(block())
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    Outcome.Failed(messageFor(e), offline = e is IOException)
}

private fun messageFor(e: Exception): String = when (e) {
    is EditConflict -> "Someone else changed this event while you were editing. Go back to see the latest version, then edit again."
    is NothingChanged -> "That item was removed, or your access changed. Pull down to refresh."
    is AuthRestException -> when (e.errorCode) {
        AuthErrorCode.InvalidCredentials -> "That email and password don't match. Check them and try again."
        AuthErrorCode.EmailNotConfirmed -> "Confirm your email first. The link is in your inbox."
        AuthErrorCode.UserAlreadyExists, AuthErrorCode.EmailExists -> "An account with this email already exists. Sign in instead."
        AuthErrorCode.WeakPassword -> "Choose a stronger password."
        AuthErrorCode.OverRequestRateLimit, AuthErrorCode.OverEmailSendRateLimit -> "Too many attempts. Wait a few minutes, then try again."
        else -> "Sign-in didn't work. Try again."
    }
    is PostgrestRestException -> when (e.code) {
        "42501" -> "You don't have permission to do that on this event."
        "PGRST301", "PGRST303" -> "Your session expired. Sign in again."
        "42P01", "PGRST202", "PGRST205" -> "The database isn't set up yet. Run the migration in the setup guide."
        else -> "That couldn't be saved. Check the details and try again."
    }
    is RestException -> "The server couldn't handle that. Try again in a moment."
    is IOException -> "You're offline. Check your connection and try again."
    else -> "Something unexpected happened. Try again."
}
