package com.zevra.planner.ui.screens.details

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zevra.planner.model.BookingStatus
import com.zevra.planner.ui.canEditEvent
import com.zevra.planner.ui.components.Avatar
import com.zevra.planner.ui.components.EmptyNote
import com.zevra.planner.ui.components.SectionTitle
import com.zevra.planner.ui.components.Stars
import com.zevra.planner.ui.components.StatusTag
import com.zevra.planner.ui.dialogs.VendorSheet
import com.zevra.planner.ui.modifiers.group
import com.zevra.planner.ui.modifiers.page
import com.zevra.planner.ui.modifiers.tap
import com.zevra.planner.ui.navigation.CompareRoute
import com.zevra.planner.ui.navigation.VendorRoute
import com.zevra.planner.ui.theme.scheme
import com.zevra.planner.ui.theme.status
import com.zevra.planner.ui.theme.type
import com.zevra.planner.utils.Money

@Composable
fun bookingColor(s: BookingStatus) = when (s) { BookingStatus.BOOKED -> status.success; BookingStatus.QUOTED -> status.info; BookingStatus.SHORTLISTED -> status.warning }

@Composable
fun VendorsTab(here: EventScope) {
    var adding by remember { mutableStateOf(false) }
    val canEdit = here.role.canEditEvent
    Column(Modifier.page(), Arrangement.spacedBy(10.dp)) {
        SectionTitle("Vendors", action = if (canEdit && here.vendors.isNotEmpty()) "Add" else null, onAction = { adding = true })
        if (here.vendors.isEmpty()) EmptyNote("No vendors yet", "Add the people you might hire, then compare them side by side.", action = if (canEdit) "Add vendor" else null, onAction = { adding = true })
        here.vendors.groupBy { v -> v.service }.toSortedMap().forEach { (service, list) ->
            Row(Modifier.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(service, Modifier.weight(1f).semantics { heading() }, style = type.titleSmall, color = scheme.onSurfaceVariant)
                if (list.size > 1) TextButton({ here.go(CompareRoute(here.event.id, service)) }) { Text("Compare ${list.size}") }
            }
            list.sortedBy { v -> v.priceMinor }.forEach { v ->
                Row(Modifier.fillMaxWidth().tap("Open ${v.name}") { here.go(VendorRoute(v.id)) }.group().padding(14.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
                    Avatar(v.name, v.look, size = 52.dp)
                    Column(Modifier.weight(1f), Arrangement.spacedBy(3.dp)) {
                        Text(v.name, style = type.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (v.rating > 0) Stars(v.rating)
                        StatusTag(v.status.label, bookingColor(v.status))
                    }
                    Text(if (v.priceMinor > 0) Money.format(v.priceMinor, here.event.currency) else "No price yet", style = type.titleSmall)
                }
            }
        }
    }
    if (adding) VendorSheet(here.vm, here.event, null) { adding = false }
}
