package com.zevra.planner.ui.screens.profile

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zevra.planner.BuildConfig
import com.zevra.planner.data.Appearance
import com.zevra.planner.data.ThemeMode
import com.zevra.planner.model.Accent
import com.zevra.planner.model.Event
import com.zevra.planner.model.EventKind
import com.zevra.planner.model.Person
import com.zevra.planner.ui.PlannerViewModel
import com.zevra.planner.ui.animations.BloomProgress
import com.zevra.planner.ui.animations.Motion
import com.zevra.planner.ui.animations.rememberBloom
import com.zevra.planner.ui.components.AppField
import com.zevra.planner.ui.components.Avatar
import com.zevra.planner.ui.components.EventCover
import com.zevra.planner.ui.components.LinkRow
import com.zevra.planner.ui.components.MainButton
import com.zevra.planner.ui.components.PageFrame
import com.zevra.planner.ui.components.Quiet
import com.zevra.planner.ui.components.Segments
import com.zevra.planner.ui.components.SwitchRow
import com.zevra.planner.ui.dialogs.EMAIL
import com.zevra.planner.ui.dialogs.Label
import com.zevra.planner.ui.modifiers.group
import com.zevra.planner.ui.screens.events.AccentDot
import com.zevra.planner.ui.screens.intro.LogoFlower
import com.zevra.planner.ui.theme.colors
import com.zevra.planner.ui.theme.corners
import com.zevra.planner.ui.theme.scheme
import com.zevra.planner.ui.theme.type
import com.zevra.planner.ui.widgets.FillBar

@Composable
fun AccountScreen(vm: PlannerViewModel, me: Person, back: () -> Unit) {
    var name by rememberSaveable { mutableStateOf(me.name) }
    var email by rememberSaveable { mutableStateOf(me.email) }
    var phone by rememberSaveable { mutableStateOf(me.phone) }
    var look by rememberSaveable { mutableIntStateOf(me.look) }
    var checked by remember { mutableStateOf(false) }
    val emailError = if (email.trim().matches(EMAIL)) null else "Enter a full email address"
    val changed = me.copy(name = name.trim(), email = email.trim(), phone = phone.trim(), look = look)
    PageFrame("Edit profile", back) {
        AnimatedContent(look, Modifier.align(Alignment.CenterHorizontally), label = "look") { Avatar(name, it, size = 112.dp) }
        Label("Your picture")
        Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
            repeat(6) { i -> Box(Modifier.clip(CircleShape).selectable(i == look, role = Role.RadioButton) { look = i }.border(2.dp, if (i == look) scheme.onSurface else Color.Transparent, CircleShape).padding(4.dp)) { Avatar("Picture ${i + 1}", i, size = 48.dp) } }
        }
        AppField(name, { name = it.take(80) }, "Name", capital = KeyboardCapitalization.Words, error = if (checked && name.isBlank()) "Enter your name" else null)
        AppField(email, { email = it.take(120) }, "Email", keyboard = KeyboardType.Email, capital = KeyboardCapitalization.None, error = emailError.takeIf { checked })
        AppField(phone, { phone = it.take(20) }, "Phone", keyboard = KeyboardType.Phone)
        MainButton("Save profile", { checked = true; if (name.isNotBlank() && emailError == null) { vm.saveProfile(changed); back() } }, Modifier.fillMaxWidth(), enabled = changed != me)
    }
}

/** Every choice applies at once, and the small phone shows it working. */
@Composable
fun ThemeScreen(vm: PlannerViewModel, sample: Event?, back: () -> Unit) {
    val look by vm.settings.appearance.collectAsState()
    PageFrame("Look and colours", back) {
        Preview(look, sample)
        Label("Theme")
        Segments(ThemeMode.entries, look.mode, { it.label }) { vm.settings.setAppearance(look.copy(mode = it)) }
        Label("Accent")
        Row(Modifier.fillMaxWidth().selectableGroup(), Arrangement.SpaceBetween) {
            Accent.entries.forEach { a -> Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp), Alignment.CenterHorizontally) { AccentDot(a, a == look.accent) { vm.settings.setAppearance(look.copy(accent = a)) }; Text(a.label, Modifier.clearAndSetSemantics { }, style = type.labelSmall, maxLines = 1) } }
        }
        Quiet("Each event also keeps its own colour.", lines = 2)
    }
}

@Composable
private fun Preview(look: Appearance, sample: Event?) {
    val tint by animateColorAsState(scheme.primaryContainer, tween(400), label = "tint")
    Column(Modifier.fillMaxWidth().clip(corners.extraLarge).background(tint).padding(24.dp).clearAndSetSemantics { contentDescription = "Preview of the ${look.accent.label} accent" }, horizontalAlignment = Alignment.CenterHorizontally) {
        Column(Modifier.widthIn(max = 260.dp).fillMaxWidth().shadow(10.dp, corners.extraLarge).background(scheme.background, corners.extraLarge).padding(14.dp), Arrangement.spacedBy(12.dp)) {
            EventCover(sample?.kind ?: EventKind.OTHER, look.accent, null, Modifier.fillMaxWidth().height(110.dp).clip(corners.large))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f)) { Text(sample?.name ?: "Your event", style = type.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis); Quiet("In 12 days") }
                BloomProgress(0.6f, look.accent, size = 40.dp, showText = false)
            }
            FillBar(0.6f, scheme.tertiary)
            Box(Modifier.fillMaxWidth().height(36.dp).background(scheme.primary, corners.small), Alignment.Center) { Text("Open", style = type.labelMedium, color = scheme.onPrimary) }
        }
    }
}

@Composable
private fun Switches(vm: PlannerViewModel, group: String, rows: List<Pair<String, String>>) {
    val off by vm.settings.switchedOff.collectAsState()
    Column(Modifier.group()) { rows.forEach { (title, detail) -> val key = "$group/$title"; SwitchRow(title, key !in off, detail = detail) { vm.settings.setSwitch(key, it) } } }
}

@Composable
fun NoticeSettingsScreen(vm: PlannerViewModel, back: () -> Unit) = PageFrame("Notifications", back) {
    Label("Tell me about")
    Switches(vm, "about", listOf("Tasks" to "New tasks for you and due dates", "Payments" to "Upcoming and late payments", "Budget" to "When an event is close to its limit", "Guest replies" to "Who's coming and who isn't", "Team" to "Invitations, comments and mentions", "Event changes" to "New times, places or details"))
    Label("Send them by")
    Switches(vm, "by", listOf("Push" to "On this phone", "Email" to "A copy to your inbox"))
}

@Composable
fun PrivacyScreen(vm: PlannerViewModel, back: () -> Unit) = PageFrame("Privacy", back) {
    Label("Teammates can see")
    Switches(vm, "privacy", listOf("My phone number" to "Only people on the same event", "When I was last active" to "Shown beside your picture", "My activity" to "Changes you make on shared events"))
    Label("Finding you")
    Switches(vm, "find", listOf("People can invite me by email" to "Turn off to stop new invitations"))
}

private val questions = listOf(
    "How do I invite someone?" to "Open an event, find Team on the Overview tab and tap Manage. Type their email and choose what they can do.",
    "How do I move a task?" to "On the Tasks tab, choose Board. Hold a card, then drag it to another column. You can also open a task and change its status.",
    "What do the swipes do?" to "Swipe a task or payment right to mark it, or left to delete it. You can undo a delete from the message at the bottom.",
    "Why can't I edit an event?" to "The owner decides what each person can do. Viewers can read and comment. Ask the owner for more access.",
    "Can I use my own cover photo?" to "Yes. When you create or edit an event, tap Use my own cover photo.",
)

@Composable
fun HelpScreen(back: () -> Unit) = PageFrame("Help", back) {
    var open by rememberSaveable { mutableStateOf<Int?>(null) }
    questions.forEachIndexed { i, (q, a) ->
        val turn by animateFloatAsState(if (open == i) 180f else 0f, Motion.gentle(), label = "arrow")
        Column(Modifier.group().clickable(onClickLabel = if (open == i) "Hide answer" else "Show answer") { open = if (open == i) null else i }.animateContentSize(Motion.gentle()).padding(18.dp), Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) { Text(q, Modifier.weight(1f), style = type.titleMedium); Icon(Icons.Rounded.KeyboardArrowDown, null, Modifier.graphicsLayer { rotationZ = turn }) }
            if (open == i) Text(a, style = type.bodyLarge, color = scheme.onSurfaceVariant)
        }
    }
}

@Composable
fun AboutScreen(accent: Accent, onReplay: () -> Unit, back: () -> Unit) = PageFrame("About", back) {
    val bloom = rememberBloom()
    Column(Modifier.fillMaxWidth().padding(vertical = 20.dp), Arrangement.spacedBy(10.dp), Alignment.CenterHorizontally) {
        LogoFlower(accent.colors(), Modifier.size(112.dp), bloom)
        Text("Zevra", style = type.headlineMedium)
        Quiet("Version ${BuildConfig.VERSION_NAME}")
    }
    Text("One place to plan the events that matter to you. This version uses sample data, which resets when the app closes.", style = type.bodyLarge)
    Text("Set in Figtree, under the SIL Open Font License.", style = type.bodyMedium, color = scheme.onSurfaceVariant)
    Column(Modifier.group()) { LinkRow(Icons.Rounded.Replay, "See the introduction again", onClick = onReplay) }
}
