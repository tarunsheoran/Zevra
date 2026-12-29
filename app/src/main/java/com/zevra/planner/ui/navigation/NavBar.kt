package com.zevra.planner.ui.navigation

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Celebration
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.zevra.planner.ui.animations.Motion
import com.zevra.planner.ui.theme.corners
import com.zevra.planner.ui.theme.scheme
import com.zevra.planner.ui.theme.type

enum class Tab(val label: String, val route: Any, val icon: ImageVector, val iconOn: ImageVector) {
    HOME("Home", HomeRoute, Icons.Outlined.Home, Icons.Rounded.Home),
    EVENTS("Events", EventsRoute, Icons.Outlined.Celebration, Icons.Rounded.Celebration),
    CALENDAR("Calendar", CalendarRoute, Icons.Outlined.CalendarMonth, Icons.Rounded.CalendarMonth),
    TEAM("Team", TeamRoute, Icons.Outlined.Groups, Icons.Rounded.Groups),
    PROFILE("Profile", ProfileRoute, Icons.Outlined.Person, Icons.Rounded.Person),
}

/** Space the floating bar covers at the bottom of the five main pages. */
val BarSpace = 104.dp

/** A floating bar with a pill that slides to the chosen tab. */
@Composable
fun BottomBar(current: Tab, onPick: (Tab) -> Unit, modifier: Modifier = Modifier) {
    BoxWithConstraints(
        modifier.navigationBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp).widthIn(max = 480.dp).fillMaxWidth().height(68.dp)
            .shadow(14.dp, corners.extraLarge, ambientColor = Color.Black.copy(alpha = 0.25f), spotColor = Color.Black.copy(alpha = 0.25f))
            .background(scheme.surfaceContainerLowest, corners.extraLarge).border(1.dp, scheme.outlineVariant, corners.extraLarge),
    ) {
        val part = maxWidth / Tab.entries.size
        val x by animateDpAsState(part * current.ordinal, Motion.gentle(), label = "pill")
        Box(Modifier.offset { IntOffset(x.roundToPx(), 0) }.width(part).fillMaxHeight().padding(5.dp).background(scheme.primaryContainer, RoundedCornerShape(22.dp)))
        Row(Modifier.fillMaxSize().selectableGroup()) { Tab.entries.forEach { NavItem(it, it == current, Modifier.weight(1f).fillMaxHeight()) { onPick(it) } } }
    }
}

/** The same tabs down the side, for tablets and landscape. */
@Composable
fun SideBar(current: Tab, onPick: (Tab) -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxHeight().width(88.dp).background(scheme.surfaceContainerLowest).statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState()).selectableGroup(),
        Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
    ) {
        Tab.entries.forEach { tab ->
            val fill by animateColorAsState(if (tab == current) scheme.primaryContainer else Color.Transparent, label = "fill")
            NavItem(tab, tab == current, Modifier.fillMaxWidth().padding(horizontal = 8.dp).height(64.dp).clip(corners.large).background(fill)) { onPick(tab) }
        }
    }
}

@Composable
private fun NavItem(tab: Tab, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val lift by animateFloatAsState(if (on) 1.12f else 1f, Motion.lively(), label = "lift")
    val ink by animateColorAsState(if (on) scheme.onSurface else scheme.onSurfaceVariant, label = "ink")
    Column(modifier.clip(corners.large).selectable(on, role = Role.Tab, onClick = onClick), Arrangement.Center, Alignment.CenterHorizontally) {
        Crossfade(on, label = "icon") { Icon(if (it) tab.iconOn else tab.icon, null, Modifier.size(24.dp).graphicsLayer { scaleX = lift; scaleY = lift }, tint = ink) }
        Text(tab.label, Modifier.padding(top = 3.dp), style = type.labelSmall, color = ink, maxLines = 1, softWrap = false)
    }
}
