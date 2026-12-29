package com.zevra.planner.ui.dialogs

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.zevra.planner.model.Event
import com.zevra.planner.model.MemberRole
import com.zevra.planner.model.PlannerData
import com.zevra.planner.ui.PlannerViewModel
import com.zevra.planner.ui.canManagePeople
import com.zevra.planner.ui.components.AppField
import com.zevra.planner.ui.components.Avatar
import com.zevra.planner.ui.components.Choice
import com.zevra.planner.ui.components.MainButton
import com.zevra.planner.ui.components.Quiet
import com.zevra.planner.ui.modifiers.group
import com.zevra.planner.ui.myRole
import com.zevra.planner.ui.theme.corners
import com.zevra.planner.ui.theme.scheme
import com.zevra.planner.ui.theme.type

/** Everyone on an event, what they can do, and a way to bring in more people. */
@Composable
fun PeopleSheet(vm: PlannerViewModel, data: PlannerData, event: Event, onClosed: () -> Unit) {
    val canManage = event.myRole(data.me).canManagePeople
    var open by remember { mutableStateOf<String?>(null) }
    AppSheet(event.name, onClosed) {
        event.members.forEach { m ->
            val p = data.person(m.personId) ?: return@forEach
            val editable = canManage && m.role != MemberRole.OWNER && m.personId != data.me.id
            key(m.personId) {
                Column(Modifier.group().clickable(editable, onClickLabel = "Change access") { open = if (open == p.id) null else p.id }.animateContentSize().padding(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Avatar(p.name, p.look)
                        Column(Modifier.weight(1f)) { Text(if (p.id == data.me.id) "${p.name} (you)" else p.name, style = type.titleMedium); Quiet(if (m.pending) "Invited, hasn't joined yet" else p.email) }
                        Text(m.role.label, style = type.labelMedium)
                    }
                    if (open == p.id) RolePicker(m.role) { vm.setRole(event.id, p.id, it) }
                    if (open == p.id) TextButton({ open = null; vm.removeMember(event.id, p.id) }) { Text("Remove from event", color = scheme.error) }
                }
            }
        }
        if (canManage) InviteForm(vm, event)
    }
}

@Composable
fun RolePicker(role: MemberRole, onPick: (MemberRole) -> Unit) {
    Column(Modifier.padding(top = 8.dp).selectableGroup()) {
        MemberRole.entries.filter { it != MemberRole.OWNER }.forEach { r ->
            Row(Modifier.fillMaxWidth().clip(corners.small).selectable(r == role, role = Role.RadioButton) { onPick(r) }.padding(vertical = 8.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                RadioButton(r == role, null)
                Column { Text(r.label, style = type.titleSmall); Text(r.can, style = type.bodySmall, color = scheme.onSurfaceVariant) }
            }
        }
    }
}

@Composable
fun InviteForm(vm: PlannerViewModel, event: Event) {
    var email by remember { mutableStateOf("") }
    var role by remember { mutableStateOf(MemberRole.EDITOR) }
    var checked by remember { mutableStateOf(false) }
    val good = email.trim().matches(EMAIL)
    Label("Invite someone")
    AppField(email, { email = it; checked = false }, "Their email", keyboard = KeyboardType.Email, capital = KeyboardCapitalization.None, error = if (checked && !good) "Enter a full email address" else null)
    Choice(MemberRole.entries.filter { it != MemberRole.OWNER }, role, { it.label }) { role = it }
    Quiet(role.can, lines = 2)
    MainButton("Invite", { checked = true; if (good) { vm.invite(event.id, email, role); email = ""; checked = false } }, Modifier.fillMaxWidth())
}
