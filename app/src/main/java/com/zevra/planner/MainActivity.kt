package com.zevra.planner

import android.graphics.Color as SystemColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zevra.planner.model.Accent
import com.zevra.planner.ui.PlannerViewModel
import com.zevra.planner.ui.navigation.AppNav
import com.zevra.planner.ui.screens.intro.OnboardingScreen
import com.zevra.planner.ui.screens.intro.SplashScreen
import com.zevra.planner.ui.theme.LocalDark
import com.zevra.planner.ui.theme.ZevraTheme
import com.zevra.planner.ui.theme.scheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as ZevraApp
        setContent {
            val look by app.settings.appearance.collectAsState()
            ZevraTheme(look) {
                val dark = LocalDark.current
                DisposableEffect(dark) {
                    val style = if (dark) SystemBarStyle.dark(SystemColor.TRANSPARENT) else SystemBarStyle.light(SystemColor.TRANSPARENT, SystemColor.TRANSPARENT)
                    enableEdgeToEdge(style, style)
                    onDispose { }
                }
                Surface(Modifier.fillMaxSize(), color = scheme.background) { Root(app, look.accent) }
            }
        }
    }
}

private enum class Stage { SPLASH, INTRO, APP }

@Composable
private fun Root(app: ZevraApp, accent: Accent) {
    val vm = viewModel { PlannerViewModel(app.repository, app.settings) }
    var stage by rememberSaveable { mutableStateOf(Stage.SPLASH) }
    Crossfade(stage, animationSpec = tween(450), label = "stage") {
        when (it) {
            Stage.SPLASH -> SplashScreen(accent) { stage = if (app.settings.onboarded) Stage.APP else Stage.INTRO }
            Stage.INTRO -> OnboardingScreen { app.settings.onboarded = true; stage = Stage.APP }
            Stage.APP -> AppNav(vm) { stage = Stage.INTRO }
        }
    }
}
