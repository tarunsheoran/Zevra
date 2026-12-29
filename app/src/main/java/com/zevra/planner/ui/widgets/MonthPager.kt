package com.zevra.planner.ui.widgets

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.zevra.planner.ui.modifiers.swipeSideways
import com.zevra.planner.ui.theme.type
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

/** A month you can move through with the arrows or a swipe. */
@Composable
fun MonthPager(selected: LocalDate, dots: (LocalDate) -> List<Color>, modifier: Modifier = Modifier, onPick: (LocalDate) -> Unit) {
    var month by remember(YearMonth.from(selected)) { mutableStateOf(YearMonth.from(selected)) }
    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AnimatedContent(month, Modifier.weight(1f), label = "month name") { Text(it.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)), Modifier.semantics { heading() }, style = type.titleLarge) }
            IconButton({ month = month.minusMonths(1) }) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, "Previous month") }
            IconButton({ month = month.plusMonths(1) }) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, "Next month") }
        }
        AnimatedContent(
            month,
            Modifier.swipeSideways({ month = month.minusMonths(1) }, { month = month.plusMonths(1) }),
            transitionSpec = {
                val way = if (targetState > initialState) 1 else -1
                (slideInHorizontally(tween(280)) { it * way } + fadeIn()) togetherWith (slideOutHorizontally(tween(280)) { -it * way } + fadeOut())
            },
            label = "month",
        ) { MonthView(it, selected, dots, onPick = onPick) }
    }
}
