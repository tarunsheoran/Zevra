package com.zevra.planner.ui.screens.intro

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import com.zevra.planner.model.Accent
import com.zevra.planner.ui.theme.AccentColors
import com.zevra.planner.ui.theme.colors
import com.zevra.planner.ui.theme.scheme
import com.zevra.planner.ui.theme.type
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** The flower opens, the name rises in, then the app appears. About a second and a half. */
@Composable
fun SplashScreen(accent: Accent, onDone: () -> Unit) {
    val colors = accent.colors()
    val bloom = remember { Animatable(0f) }
    val name = remember { Animatable(0f) }
    val finish by rememberUpdatedState(onDone)
    LaunchedEffect(Unit) {
        launch { bloom.animateTo(1f, tween(1000, easing = FastOutSlowInEasing)) }
        delay(550)
        name.animateTo(1f, tween(450, easing = FastOutSlowInEasing))
        delay(500)
        finish()
    }
    Box(Modifier.fillMaxSize().background(scheme.background).semantics { contentDescription = "Zevra is opening" }, Alignment.Center) {
        // A soft tint spreads out from the flower.
        Canvas(Modifier.fillMaxSize()) { drawCircle(colors.tint, size.maxDimension * 0.75f * bloom.value) }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            LogoFlower(colors, Modifier.size(132.dp)) { bloom.value }
            Text("Zevra", Modifier.padding(top = 20.dp).graphicsLayer { alpha = name.value; translationY = (1f - name.value) * 40f }, style = type.displaySmall)
        }
    }
}

@Composable
fun LogoFlower(colors: AccentColors, modifier: Modifier = Modifier, open: () -> Float = { 1f }) {
    Canvas(modifier) {
        val c = center
        val r = size.minDimension / 2
        fun petal(l: Float, w: Float) = Path().apply {
            moveTo(c.x, c.y)
            cubicTo(c.x - w * 0.75f, c.y - l * 0.45f, c.x - w * 0.45f, c.y - l * 0.95f, c.x, c.y - l)
            cubicTo(c.x + w * 0.45f, c.y - l * 0.95f, c.x + w * 0.75f, c.y - l * 0.45f, c.x, c.y)
            close()
        }
        val outer = petal(r, r * 0.42f)
        val inner = petal(r * 0.66f, r * 0.3f)
        repeat(12) { i ->
            // Petals follow each other round, each starting a little after the last.
            val p = ((open() * 1.6f) - i * 0.05f).coerceIn(0f, 1f)
            rotate(i * 30f - (1f - p) * 60f, c) {
                scale(p, c) { drawPath(outer, colors.mark) }
                rotate(15f, c) { scale(p, c) { drawPath(inner, colors.petalDark) } }
            }
        }
        drawCircle(colors.petalLight, r * 0.16f * open(), c)
    }
}
