package com.zevra.planner

import android.graphics.Color as SystemColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.zevra.planner.domain.Accent
import com.zevra.planner.ui.auth.AuthScreen
import com.zevra.planner.ui.components.BloomProgress
import com.zevra.planner.ui.components.LocalPageScope
import com.zevra.planner.ui.components.LocalSharedScope
import com.zevra.planner.ui.components.MessagePage
import com.zevra.planner.ui.editor.EditorScreen
import com.zevra.planner.ui.editor.EditorViewModel
import com.zevra.planner.ui.event.EventScreen
import com.zevra.planner.ui.event.EventViewModel
import com.zevra.planner.ui.home.HomeScreen
import com.zevra.planner.ui.home.HomeViewModel
import com.zevra.planner.ui.settings.SettingsScreen
import com.zevra.planner.ui.theme.LocalDark
import com.zevra.planner.ui.theme.ZevraTheme
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@Serializable data object HomeRoute
@Serializable data class EventRoute(val id: String)
@Serializable data class EditorRoute(val id: String? = null)
@Serializable data object SettingsRoute

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as ZevraApp
        setContent {
            val appearance by app.settings.appearance.collectAsState()
            ZevraTheme(appearance) {
                val dark = LocalDark.current
                DisposableEffect(dark) {
                    val style = if (dark) SystemBarStyle.dark(SystemColor.TRANSPARENT) else SystemBarStyle.light(SystemColor.TRANSPARENT, SystemColor.TRANSPARENT)
                    enableEdgeToEdge(style, style)
                    onDispose { }
                }
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    if (app.isConfigured) Gate(app.container) else NotConfigured()
                }
            }
        }
    }
}

@Composable
private fun NotConfigured() = Box(Modifier.fillMaxSize(), Alignment.Center) {
    MessagePage(
        "Connect your Supabase project",
        "Add SUPABASE_URL and SUPABASE_KEY to local.properties, then build the app again. The README has the steps.",
        null, { },
    )
}

@Composable
private fun Gate(container: AppContainer) {
    val status by container.auth.status.collectAsState()
    val scope = rememberCoroutineScope()
    val user = (status as? SessionStatus.Authenticated)?.session?.user?.id
    LaunchedEffect(user) { if (user != null) container.settings.lastUserId = user }
    when (status) {
        is SessionStatus.Initializing -> Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), Alignment.Center) {
            BloomProgress(1f, Accent.MARIGOLD, size = 96.dp, showText = false)
        }
        is SessionStatus.NotAuthenticated -> AuthScreen(container.auth)
        // A refresh that failed because the phone is offline still shows saved plans.
        is SessionStatus.RefreshFailure, is SessionStatus.Authenticated -> key(user ?: container.auth.userId) {
            Pages(container) { scope.launch { container.auth.signOut(); container.events.forgetAll() } }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun Pages(container: AppContainer, onSignOut: () -> Unit) {
    val nav = rememberNavController()
    // Ignores a second tap while a page is already changing.
    fun NavBackStackEntry.ready() = lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)
    SharedTransitionLayout {
        CompositionLocalProvider(LocalSharedScope provides this) {
            NavHost(nav, HomeRoute, enterTransition = { fadeIn(tween(260)) }, exitTransition = { fadeOut(tween(200)) }) {
                composable<HomeRoute> { entry ->
                    CompositionLocalProvider(LocalPageScope provides this) {
                        HomeScreen(
                            viewModel { HomeViewModel(container.events, container.auth, container.settings.name) },
                            onOpen = { if (entry.ready()) nav.navigate(EventRoute(it)) },
                            onCreate = { if (entry.ready()) nav.navigate(EditorRoute()) },
                            onSettings = { if (entry.ready()) nav.navigate(SettingsRoute) },
                        )
                    }
                }
                composable<EventRoute> { entry ->
                    val id = entry.toRoute<EventRoute>().id
                    CompositionLocalProvider(LocalPageScope provides this) {
                        EventScreen(
                            viewModel { EventViewModel(container.events, id) },
                            onBack = { if (entry.ready()) nav.popBackStack() },
                            onEdit = { if (entry.ready()) nav.navigate(EditorRoute(id)) },
                        )
                    }
                }
                composable<EditorRoute> { entry ->
                    val id = entry.toRoute<EditorRoute>().id
                    CompositionLocalProvider(LocalPageScope provides this) {
                        EditorScreen(
                            viewModel { EditorViewModel(container.events, id) },
                            onClose = { nav.popBackStack() },
                            onSaved = { saved ->
                                if (id != null) nav.popBackStack()
                                else nav.navigate(EventRoute(saved)) { popUpTo<HomeRoute>() }
                            },
                        )
                    }
                }
                composable<SettingsRoute> { entry ->
                    SettingsScreen(container, { if (entry.ready()) nav.popBackStack() }, onSignOut)
                }
            }
        }
    }
}
