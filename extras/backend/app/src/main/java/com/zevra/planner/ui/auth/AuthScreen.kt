package com.zevra.planner.ui.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.autofill.contentType
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.zevra.planner.data.AuthRepository
import com.zevra.planner.data.Outcome
import com.zevra.planner.domain.Accent
import com.zevra.planner.ui.components.MainButton
import com.zevra.planner.ui.components.petalCover
import com.zevra.planner.ui.components.rememberBloom
import com.zevra.planner.ui.theme.colors
import kotlinx.coroutines.launch

@Composable
fun AuthScreen(auth: AuthRepository) {
    var creating by rememberSaveable { mutableStateOf(false) }
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    // Not saveable on purpose: passwords should not be written to saved state.
    var password by remember { mutableStateOf("") }
    var show by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var notice by rememberSaveable { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val colors = Accent.MARIGOLD.colors()

    fun submit() {
        if (busy) return
        notice = null
        error = when {
            creating && name.isBlank() -> "Enter your name"
            !email.trim().matches(Regex("""[^\s@]+@[^\s@]+\.[^\s@]+""")) -> "Enter a full email address, like asha@example.com"
            password.isEmpty() -> "Enter your password"
            creating && password.length < 8 -> "Use at least 8 characters for your password"
            else -> null
        }
        if (error != null) return
        busy = true
        scope.launch {
            if (creating) {
                when (val result = auth.signUp(name, email, password)) {
                    is Outcome.Failed -> error = result.message
                    is Outcome.Ok -> if (result.value) {
                        creating = false
                        password = ""
                        notice = "Check ${email.trim()} for a confirmation link, then sign in."
                    }
                }
            } else {
                (auth.signIn(email, password) as? Outcome.Failed)?.let { error = it.message }
            }
            busy = false
        }
    }

    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).verticalScroll(rememberScrollState())
            .imePadding().navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.fillMaxWidth().height(280.dp).petalCover(colors, "zevra", 0.88f, rememberBloom()), Alignment.BottomStart) {
            Column(Modifier.padding(24.dp).widthIn(max = 260.dp)) {
                Text("Zevra", style = MaterialTheme.typography.titleLarge, color = colors.onCover)
                Text("Plan it together", style = MaterialTheme.typography.displaySmall, color = colors.onCover)
            }
        }
        Column(Modifier.widthIn(max = 480.dp).fillMaxWidth().padding(24.dp), Arrangement.spacedBy(12.dp)) {
            Text(if (creating) "Create your account" else "Sign in", style = MaterialTheme.typography.headlineSmall)
            AnimatedVisibility(creating) {
                OutlinedTextField(
                    name, { name = it.take(80) }, Modifier.fillMaxWidth().contentType(ContentType.PersonFullName),
                    label = { Text("Your name") }, singleLine = true, shape = MaterialTheme.shapes.medium,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                )
            }
            OutlinedTextField(
                email, { email = it }, Modifier.fillMaxWidth().contentType(ContentType.EmailAddress),
                label = { Text("Email") }, singleLine = true, shape = MaterialTheme.shapes.medium,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
            )
            OutlinedTextField(
                password, { password = it },
                Modifier.fillMaxWidth().contentType(if (creating) ContentType.NewPassword else ContentType.Password),
                label = { Text("Password") }, singleLine = true, shape = MaterialTheme.shapes.medium,
                supportingText = if (creating) { { Text("At least 8 characters") } } else null,
                visualTransformation = if (show) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton({ show = !show }) {
                        Icon(if (show) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, if (show) "Hide password" else "Show password")
                    }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() }),
            )
            (error ?: notice)?.let {
                Text(
                    it, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.bodyMedium,
                    color = if (error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                )
            }
            MainButton(if (creating) "Create account" else "Sign in", ::submit, Modifier.fillMaxWidth(), busy)
            Row(Modifier.fillMaxWidth(), Arrangement.Center, Alignment.CenterVertically) {
                Text(if (creating) "Already have an account?" else "New here?", style = MaterialTheme.typography.bodyMedium)
                TextButton({ creating = !creating; error = null; notice = null }) { Text(if (creating) "Sign in" else "Create account") }
            }
        }
    }
}
