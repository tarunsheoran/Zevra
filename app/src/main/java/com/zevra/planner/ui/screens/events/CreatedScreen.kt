package com.zevra.planner.ui.screens.events

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.zevra.planner.R
import com.zevra.planner.model.Event
import com.zevra.planner.ui.components.MainButton
import com.zevra.planner.ui.theme.colors
import com.zevra.planner.ui.theme.scheme
import com.zevra.planner.ui.theme.type
import com.zevra.planner.utils.countdown
import java.time.Instant

@Composable
fun CreatedScreen(event: Event, tasks: Int, onOpen: () -> Unit) {
    val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(R.raw.success))
    val progress by animateLottieCompositionAsState(composition)
    BackHandler(onBack = onOpen)
    Column(
        Modifier.fillMaxSize().background(event.accent.colors().tint).statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(24.dp),
        Arrangement.spacedBy(12.dp, Alignment.CenterVertically), Alignment.CenterHorizontally,
    ) {
        LottieAnimation(composition, { progress }, Modifier.size(220.dp))
        Text("${event.name} is on the calendar", Modifier.semantics { heading() }, style = type.headlineMedium, textAlign = TextAlign.Center)
        Text(
            "${countdown(event.start, event.end, Instant.now(), event.zone)}. We've added $tasks tasks to get you started.",
            style = type.bodyLarge, color = scheme.onSurfaceVariant, textAlign = TextAlign.Center,
        )
        MainButton("Open event", onOpen, Modifier.padding(top = 12.dp).widthIn(max = 360.dp).fillMaxWidth())
    }
}
