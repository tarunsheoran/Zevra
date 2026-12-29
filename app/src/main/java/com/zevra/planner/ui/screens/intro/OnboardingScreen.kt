package com.zevra.planner.ui.screens.intro

import androidx.activity.compose.BackHandler
import androidx.annotation.RawRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.zevra.planner.R
import com.zevra.planner.model.Accent
import com.zevra.planner.ui.components.art
import com.zevra.planner.ui.theme.colors
import com.zevra.planner.ui.theme.corners
import com.zevra.planner.ui.theme.scheme
import com.zevra.planner.ui.theme.type
import kotlin.math.abs
import kotlinx.coroutines.launch

private data class Intro(val title: String, val body: String, @param:RawRes val art: Int, val accent: Accent)

private val pages = listOf(
    Intro("Plan any event", "Weddings, birthdays, trips or work. Start with a checklist that already has dates.", R.raw.onboarding_plan, Accent.MARIGOLD),
    Intro("Bring people in", "Share tasks, guests and costs with the people helping you.", R.raw.onboarding_together, Accent.PEACOCK),
    Intro("See where you stand", "What's done, what's next and what's been spent, all on one page.", R.raw.onboarding_track, Accent.LEAF),
)

@Composable
fun OnboardingScreen(onDone: () -> Unit) {
    val pager = rememberPagerState { pages.size }
    val scope = rememberCoroutineScope()
    val last = pager.currentPage == pages.lastIndex
    val back by animateColorAsState(pages[pager.currentPage].accent.colors().tint, tween(500), label = "page colour")
    BackHandler(pager.currentPage > 0) { scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } }
    Column(Modifier.fillMaxSize().background(back).statusBarsPadding().navigationBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 12.dp), Arrangement.End, Alignment.CenterVertically) {
            AnimatedVisibility(!last, enter = fadeIn(), exit = fadeOut()) { TextButton(onDone) { Text("Skip") } }
        }
        HorizontalPager(pager, Modifier.weight(1f)) { i ->
            val away = { ((pager.currentPage - i) + pager.currentPageOffsetFraction) }
            IntroPage(pages[i], pager.settledPage == i, away)
        }
        Dots(pager, pages.size)
        Button(
            { if (last) onDone() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
            Modifier.padding(20.dp).widthIn(max = 480.dp).fillMaxWidth().height(56.dp), shape = corners.medium,
        ) { AnimatedContent(if (last) "Start planning" else "Next", label = "button") { Text(it) } }
    }
}

@Composable
private fun IntroPage(intro: Intro, playing: Boolean, away: () -> Float) {
    val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(intro.art))
    val progress by animateLottieCompositionAsState(composition, isPlaying = playing)
    // Wide screens put the picture beside the words, so nothing is cut off in landscape.
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth > maxHeight
        val art = @Composable { modifier: Modifier ->
            LottieAnimation(composition, { progress }, modifier.graphicsLayer { translationX = away() * size.width * 0.25f })
        }
        val words = @Composable { modifier: Modifier ->
            Column(modifier.padding(horizontal = 28.dp).graphicsLayer { alpha = 1f - abs(away()).coerceIn(0f, 1f) }, Arrangement.spacedBy(10.dp)) {
                Text(intro.title, Modifier.semantics { heading() }, style = type.displaySmall)
                Text(intro.body, style = type.bodyLarge, color = scheme.onSurfaceVariant)
            }
        }
        if (wide) Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) { art(Modifier.weight(1f).fillMaxHeight()); words(Modifier.weight(1f)) }
        else Column(Modifier.fillMaxSize()) { art(Modifier.weight(1f).fillMaxWidth()); words(Modifier.fillMaxWidth().padding(bottom = 28.dp)) }
    }
}

@Composable
private fun Dots(pager: PagerState, count: Int) {
    Row(Modifier.clearAndSetSemantics { contentDescription = "Page ${pager.currentPage + 1} of $count" }, Arrangement.spacedBy(6.dp)) {
        repeat(count) { i ->
            val near = (1f - abs(pager.currentPage + pager.currentPageOffsetFraction - i)).coerceIn(0f, 1f)
            Box(Modifier.width(8.dp + 18.dp * near).height(8.dp).background(lerp(scheme.outline.copy(alpha = 0.35f), scheme.primary, near), CircleShape))
        }
    }
}
