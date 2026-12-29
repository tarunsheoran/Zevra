package com.zevra.planner.ui.screens.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.zevra.planner.model.PlannerData
import com.zevra.planner.ui.animations.countTo
import com.zevra.planner.ui.components.Avatar
import com.zevra.planner.ui.components.LinkRow
import com.zevra.planner.ui.components.Quiet
import com.zevra.planner.ui.modifiers.group
import com.zevra.planner.ui.modifiers.page
import com.zevra.planner.ui.modifiers.tap
import com.zevra.planner.ui.navigation.AboutRoute
import com.zevra.planner.ui.navigation.AccountRoute
import com.zevra.planner.ui.navigation.BarSpace
import com.zevra.planner.ui.navigation.HelpRoute
import com.zevra.planner.ui.navigation.NoticeSettingsRoute
import com.zevra.planner.ui.navigation.PrivacyRoute
import com.zevra.planner.ui.navigation.ThemeRoute
import com.zevra.planner.ui.theme.type

@Composable
fun ProfileScreen(data: PlannerData, go: (Any) -> Unit) {
    val me = data.me
    val done = data.tasks.count { it.isDone && it.assigneeId == me.id }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().padding(bottom = BarSpace + 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(Modifier.page().padding(top = 16.dp), Arrangement.spacedBy(20.dp)) {
            Text("Profile", Modifier.semantics { heading() }, style = type.headlineLarge)
            Row(Modifier.fillMaxWidth().tap("Edit profile") { go(AccountRoute) }.group().padding(18.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
                Avatar(me.name, me.look, size = 72.dp)
                Column(Modifier.weight(1f)) { Text(me.name, style = type.titleLarge); Quiet(me.email); Text("Edit profile", Modifier.padding(top = 6.dp), style = type.labelLarge) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(data.events.size to "events", done to "tasks done", data.people.size to "people").forEach { (n, label) -> Column(Modifier.weight(1f).group().padding(16.dp)) { Text("${countTo(n.toLong())}", style = type.headlineSmall); Quiet(label) } }
            }
            Column(Modifier.group()) {
                LinkRow(Icons.Rounded.Palette, "Look and colours", "Light, dark and accent") { go(ThemeRoute) }
                LinkRow(Icons.Rounded.Notifications, "Notifications", "Choose what reaches you") { go(NoticeSettingsRoute) }
                LinkRow(Icons.Rounded.Lock, "Privacy", "What teammates can see") { go(PrivacyRoute) }
            }
            Column(Modifier.group()) {
                LinkRow(Icons.AutoMirrored.Rounded.HelpOutline, "Help") { go(HelpRoute) }
                LinkRow(Icons.Rounded.Info, "About Zevra") { go(AboutRoute) }
            }
        }
    }
}
