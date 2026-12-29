package com.zevra.planner.ui.screens.vendors

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zevra.planner.model.BookingStatus
import com.zevra.planner.model.Event
import com.zevra.planner.model.PlannerData
import com.zevra.planner.model.Vendor
import com.zevra.planner.ui.PlannerViewModel
import com.zevra.planner.ui.canEditEvent
import com.zevra.planner.ui.components.Avatar
import com.zevra.planner.ui.components.PageFrame
import com.zevra.planner.ui.components.Quiet
import com.zevra.planner.ui.components.Segments
import com.zevra.planner.ui.components.Stars
import com.zevra.planner.ui.components.StatusTag
import com.zevra.planner.ui.dialogs.ConfirmDialog
import com.zevra.planner.ui.dialogs.Label
import com.zevra.planner.ui.dialogs.VendorSheet
import com.zevra.planner.ui.dialogs.dial
import com.zevra.planner.ui.dialogs.email
import com.zevra.planner.ui.modifiers.group
import com.zevra.planner.ui.myRole
import com.zevra.planner.ui.navigation.VendorRoute
import com.zevra.planner.ui.screens.details.bookingColor
import com.zevra.planner.ui.theme.corners
import com.zevra.planner.ui.theme.scheme
import com.zevra.planner.ui.theme.status
import com.zevra.planner.ui.theme.type
import com.zevra.planner.utils.Money
import kotlin.math.roundToInt

@Composable
fun VendorScreen(vm: PlannerViewModel, data: PlannerData, vendor: Vendor, event: Event, back: () -> Unit) {
    val context = LocalContext.current
    val canEdit = event.myRole(data.me).canEditEvent
    var editing by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf(false) }
    PageFrame(vendor.name, back, {
        if (canEdit) { IconButton({ editing = true }) { Icon(Icons.Rounded.Edit, "Edit vendor") }; IconButton({ confirm = true }) { Icon(Icons.Rounded.Delete, "Remove vendor") } }
    }) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar(vendor.name, vendor.look, size = 84.dp)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { Text(vendor.service, style = type.titleMedium); Quiet("For ${event.name}"); StatusTag(vendor.status.label, bookingColor(vendor.status)) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton({ context.dial(vendor.phone, vm) }, Modifier.weight(1f).heightIn(min = 52.dp), vendor.phone.isNotBlank(), corners.medium) { Icon(Icons.Rounded.Call, null, Modifier.size(20.dp)); Text("Call", Modifier.padding(start = 8.dp)) }
            OutlinedButton({ context.email(vendor.email, vm) }, Modifier.weight(1f).heightIn(min = 52.dp), vendor.email.isNotBlank(), corners.medium) { Icon(Icons.Rounded.Mail, null, Modifier.size(20.dp)); Text("Email", Modifier.padding(start = 8.dp)) }
        }
        Column(Modifier.group().fillMaxWidth().padding(18.dp), Arrangement.spacedBy(6.dp)) {
            Quiet("Price")
            Text(if (vendor.priceMinor > 0) Money.format(vendor.priceMinor, event.currency) else "No price yet", style = type.headlineMedium)
            if (event.budgetMinor > 0 && vendor.priceMinor > 0) Quiet("${(vendor.priceMinor * 100.0 / event.budgetMinor).roundToInt()}% of the event budget")
        }
        if (canEdit) { Label("Booking"); Segments(BookingStatus.entries, vendor.status, { it.label }) { vm.saveVendor(vendor.copy(status = it)) } }
        Label("Your rating")
        if (canEdit) Stars(vendor.rating) { vm.saveVendor(vendor.copy(rating = if (vendor.rating == it) 0 else it)) } else Stars(vendor.rating)
        if (vendor.phone.isNotBlank() || vendor.email.isNotBlank()) { Label("Contact"); listOf(vendor.phone, vendor.email).filter { it.isNotBlank() }.forEach { Text(it, style = type.bodyLarge) } }
        Label("Notes")
        Text(vendor.notes.ifBlank { "Nothing noted yet." }, style = type.bodyLarge, color = if (vendor.notes.isBlank()) scheme.onSurfaceVariant else scheme.onSurface)
    }
    if (editing) VendorSheet(vm, event, vendor) { editing = false }
    if (confirm) ConfirmDialog("Remove ${vendor.name}?", "Their price, rating and notes go too.", "Remove", { confirm = false }) { back(); vm.deleteVendor(vendor) }
}

/** Vendors for one service, side by side. The best value in each row is marked in words as well as colour. */
@Composable
fun CompareScreen(event: Event, service: String, vendors: List<Vendor>, go: (Any) -> Unit, back: () -> Unit) {
    PageFrame("Compare $service", back) {
        val priced = vendors.filter { it.priceMinor > 0 }
        val low = priced.minOfOrNull { it.priceMinor }.takeIf { priced.size > 1 }
        val best = vendors.maxOfOrNull { it.rating }?.takeIf { top -> top > 0 && vendors.count { it.rating == top } < vendors.size }
        Row(Modifier.horizontalScroll(rememberScrollState()).height(IntrinsicSize.Max), Arrangement.spacedBy(12.dp)) {
            vendors.sortedBy { it.priceMinor }.forEach { v ->
                Column(Modifier.width(210.dp).fillMaxHeight().group().padding(18.dp), Arrangement.spacedBy(14.dp)) {
                    Avatar(v.name, v.look, size = 60.dp)
                    Text(v.name, style = type.titleLarge, minLines = 2, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Column { Quiet("Price"); Text(if (v.priceMinor > 0) Money.format(v.priceMinor, event.currency) else "No price yet", style = type.titleMedium); Mark("Lowest price", v.priceMinor == low) }
                    Column { Quiet("Rating"); Stars(v.rating); Mark("Highest rated", v.rating == best) }
                    Column { Quiet("Booking"); StatusTag(v.status.label, bookingColor(v.status)) }
                    Column(Modifier.weight(1f)) { Quiet("Notes"); Text(v.notes.ifBlank { "None" }, style = type.bodyMedium) }
                    OutlinedButton({ go(VendorRoute(v.id)) }, Modifier.fillMaxWidth(), shape = corners.medium) { Text("Open") }
                }
            }
        }
    }
}

/** Keeps its space when empty, so the rows line up across vendors. */
@Composable
private fun Mark(text: String, on: Boolean) = Box(Modifier.heightIn(min = 22.dp)) { if (on) StatusTag(text, status.success) }
