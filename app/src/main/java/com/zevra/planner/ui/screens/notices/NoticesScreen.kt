package com.zevra.planner.ui.screens.notices

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.HowToReg
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.zevra.planner.model.NoticeKind
import com.zevra.planner.model.PlannerData
import com.zevra.planner.ui.PlannerViewModel
import com.zevra.planner.ui.components.Choice
import com.zevra.planner.ui.components.EmptyNote
import com.zevra.planner.ui.components.Quiet
import com.zevra.planner.ui.components.SwipeAction
import com.zevra.planner.ui.components.SwipeRow
import com.zevra.planner.ui.modifiers.page
import com.zevra.planner.ui.navigation.EventRoute
import com.zevra.planner.ui.theme.corners
import com.zevra.planner.ui.theme.scheme
import com.zevra.planner.ui.theme.status
import com.zevra.planner.ui.theme.type
import com.zevra.planner.utils.ago
import java.time.LocalDateTime

private fun NoticeKind.icon() = when (this) {
    NoticeKind.TASK -> Icons.Rounded.TaskAlt
    NoticeKind.EVENT -> Icons.Rounded.Celebration
    NoticeKind.TEAM -> Icons.Rounded.Groups
    NoticeKind.BUDGET -> Icons.Rounded.AccountBalanceWallet
    NoticeKind.PAYMENT -> Icons.Rounded.Payments
    NoticeKind.RSVP -> Icons.Rounded.HowToReg
}

@Composable
fun NoticesScreen(vm: PlannerViewModel, data: PlannerData, go: (Any) -> Unit, back: () -> Unit) {
    var kind by rememberSaveable { mutableStateOf<NoticeKind?>(null) }
    val now = LocalDateTime.now()
    val list = data.notices.filter { kind == null || it.kind == kind }
    val unread = data.notices.filter { !it.read }.map { it.id }.toSet()
    LazyColumn(Modifier.fillMaxSize().background(scheme.background), contentPadding = PaddingValues(bottom = 48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        item(key = "top") {
            Column(Modifier.statusBarsPadding(), Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally) {
                Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 8.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    IconButton(back) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") }
                    AnimatedVisibility(unread.isNotEmpty(), enter = fadeIn(), exit = fadeOut()) { TextButton({ vm.markRead(unread) }) { Text("Mark all as read") } }
                }
                Text("Notifications", Modifier.page().semantics { heading() }, style = type.headlineLarge)
                Choice(listOf<NoticeKind?>(null) + NoticeKind.entries, kind, { it?.label ?: "All" }, inset = 20.dp) { kind = it }
            }
        }
        if (list.isEmpty()) item(key = "none") { EmptyNote("You're all caught up", "Reminders, replies and team news will show up here.") }
        listOf("New" to list.filter { !it.read }, "Earlier" to list.filter { it.read }).forEach { (title, part) ->
            if (part.isNotEmpty()) {
                item(key = title) { Text(title, Modifier.animateItem().page().padding(top = 20.dp, bottom = 6.dp).semantics { heading() }, style = type.titleSmall, color = scheme.onSurfaceVariant) }
                items(part, key = { it.id }) { n ->
                    SwipeRow(
                        Modifier.animateItem().page().padding(vertical = 4.dp),
                        right = SwipeAction("Clear", Icons.Rounded.Close, scheme.outline) { vm.deleteNotice(n) }, left = SwipeAction("Clear", Icons.Rounded.Close, scheme.outline) { vm.deleteNotice(n) },
                    ) { actions ->
                        Row(actions.fillMaxWidth().clip(corners.medium).background(if (n.read) scheme.surfaceContainer else scheme.primaryContainer).clickable { vm.markRead(setOf(n.id)); if (data.event(n.eventId) != null) go(EventRoute(n.eventId!!)) }.padding(14.dp), Arrangement.spacedBy(14.dp)) {
                            Icon(n.kind.icon(), n.kind.label, Modifier.padding(top = 2.dp).size(22.dp))
                            Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) { Text(n.title, style = type.titleMedium); Quiet(n.body, lines = 2); Text(ago(n.at, now), style = type.labelSmall, color = scheme.onSurfaceVariant) }
                            if (!n.read) Box(Modifier.padding(top = 6.dp).size(9.dp).background(status.info, CircleShape).semantics { contentDescription = "Unread" })
                        }
                    }
                }
            }
        }
    }
}
