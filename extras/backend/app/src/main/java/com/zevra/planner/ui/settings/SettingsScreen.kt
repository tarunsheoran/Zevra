package com.zevra.planner.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.zevra.planner.AppContainer
import com.zevra.planner.data.Outcome
import com.zevra.planner.data.ThemeMode
import com.zevra.planner.domain.Accent
import com.zevra.planner.ui.components.MainButton
import com.zevra.planner.ui.editor.AccentDot
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(container: AppContainer, onBack: () -> Unit, onSignOut: () -> Unit) {
    val settings = container.settings
    val look by settings.appearance.collectAsState()
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var saved by rememberSaveable { mutableStateOf(settings.name) }
    var name by rememberSaveable { mutableStateOf(settings.name) }
    var saving by remember { mutableStateOf(false) }
    var leaving by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background, snackbarHost = { SnackbarHost(snackbar) },
        topBar = { TopAppBar({ Text("Settings") }, navigationIcon = { IconButton(onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") } }) },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), Alignment.TopCenter) {
            Column(Modifier.widthIn(max = 640.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp), Arrangement.spacedBy(14.dp)) {
                Title("Look")
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    ThemeMode.entries.forEachIndexed { i, mode ->
                        SegmentedButton(look.mode == mode, { settings.setAppearance(look.copy(mode = mode)) }, SegmentedButtonDefaults.itemShape(i, ThemeMode.entries.size)) { Text(mode.label) }
                    }
                }
                Text("Accent colour. Each event also keeps its own.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Accent.entries.forEach { AccentDot(it, it == look.accent) { settings.setAppearance(look.copy(accent = it)) } }
                }
                Title("Account")
                OutlinedTextField(
                    name, { name = it.take(80) }, Modifier.fillMaxWidth(), label = { Text("Your name") }, singleLine = true, shape = MaterialTheme.shapes.medium,
                    supportingText = { Text("People you plan with will see this") }, keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                )
                MainButton("Save name", {
                    saving = true
                    scope.launch {
                        val result = container.auth.rename(name)
                        saving = false
                        if (result is Outcome.Ok) saved = name
                        snackbar.showSnackbar((result as? Outcome.Failed)?.message ?: "Name saved")
                    }
                }, busy = saving, enabled = name.isNotBlank() && name.trim() != saved.trim())
                val email = container.auth.email
                if (email.isNotEmpty()) Text("Signed in as $email", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedButton({ leaving = true; onSignOut() }, Modifier.heightIn(min = 48.dp), enabled = !leaving, shape = MaterialTheme.shapes.medium) { Text("Sign out") }
            }
        }
    }
}

@Composable
private fun Title(text: String) = Text(text, Modifier.padding(top = 8.dp).semantics { heading() }, style = MaterialTheme.typography.titleLarge)
