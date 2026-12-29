package com.zevra.planner.ui.dialogs

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.zevra.planner.model.BookingStatus
import com.zevra.planner.model.Event
import com.zevra.planner.model.Expense
import com.zevra.planner.model.ExpenseCategory
import com.zevra.planner.model.Guest
import com.zevra.planner.model.Rsvp
import com.zevra.planner.model.ScheduleItem
import com.zevra.planner.model.Vendor
import com.zevra.planner.ui.PlannerViewModel
import com.zevra.planner.ui.components.AppField
import com.zevra.planner.ui.components.Avatar
import com.zevra.planner.ui.components.Choice
import com.zevra.planner.ui.components.MainButton
import com.zevra.planner.ui.components.Quiet
import com.zevra.planner.ui.components.Segments
import com.zevra.planner.ui.components.StatusTag
import com.zevra.planner.ui.components.SwitchRow
import com.zevra.planner.ui.modifiers.group
import com.zevra.planner.ui.screens.details.rsvpColor
import com.zevra.planner.ui.theme.scheme
import com.zevra.planner.ui.theme.type
import com.zevra.planner.utils.Money
import java.time.LocalDate

@Composable
fun ExpenseSheet(vm: PlannerViewModel, events: List<Event>, expense: Expense?, onClosed: () -> Unit) {
    var event by remember { mutableStateOf(events.first()) }
    var title by remember { mutableStateOf(expense?.title.orEmpty()) }
    var amount by remember { mutableStateOf(expense?.let { Money.toInput(it.amountMinor, event.currency) }.orEmpty()) }
    var category by remember { mutableStateOf(expense?.category ?: ExpenseCategory.VENUE) }
    var paid by remember { mutableStateOf(expense?.paid ?: true) }
    var date by remember { mutableStateOf(expense?.date ?: LocalDate.now()) }
    var checked by remember { mutableStateOf(false) }
    val minor = Money.parse(amount, event.currency)
    val amountError = if (minor == null) "Enter an amount, like 5000" else if (minor == 0L) "Enter how much it costs" else null
    val titleError = if (title.isBlank()) "Say what it's for" else null
    AppSheet(if (expense == null) "Add an expense" else "Edit expense", onClosed) { close ->
        if (expense == null && events.size > 1) Choice(events, event, { it.name }) { event = it }
        AppField(title, { title = it.take(80) }, "What is it for?", error = titleError.takeIf { checked })
        AppField(amount, { amount = it }, "Amount in ${event.currency}", error = amountError.takeIf { checked }, hint = minor?.takeIf { it > 0 }?.let { Money.format(it, event.currency) }, keyboard = KeyboardType.Decimal)
        Label("Category")
        Choice(ExpenseCategory.entries, category, { it.label }) { category = it }
        Segments(listOf(true, false), paid, { if (it) "Already paid" else "Still to pay" }) { paid = it }
        Label(if (paid) "Paid on" else "Due by")
        DateButton("Choose date", date) { date = it }
        MainButton(if (expense == null) "Add expense" else "Save expense", {
            checked = true
            if (titleError == null && amountError == null && minor != null) close { vm.saveExpense(Expense(expense?.id ?: PlannerViewModel.newId(), event.id, title.trim(), category, minor, paid, date)) }
        }, Modifier.fillMaxWidth())
        if (expense != null) TextButton({ close { vm.deleteExpense(expense) } }, Modifier.fillMaxWidth()) { Text("Delete expense", color = scheme.error) }
    }
}

@Composable
fun GuestSheet(vm: PlannerViewModel, events: List<Event>, guest: Guest?, canEdit: Boolean = true, onClosed: () -> Unit) {
    val context = LocalContext.current
    var event by remember { mutableStateOf(events.first()) }
    var g by remember { mutableStateOf(guest ?: Guest(PlannerViewModel.newId(), events.first().id, "", "", look = (0..5).random())) }
    var checked by remember { mutableStateOf(false) }
    val emailError = if (g.email.isNotBlank() && !g.email.trim().matches(EMAIL)) "Check this email address" else null
    AppSheet(if (guest == null) "Add a guest" else if (canEdit) "Edit guest" else "Guest", onClosed) { close ->
        if (guest != null) Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar(g.name, g.look, size = 64.dp)
            Column(Modifier.weight(1f)) { Text(g.name, style = type.titleLarge); StatusTag(g.rsvp.label, rsvpColor(g.rsvp)) }
            if (g.phone.isNotBlank()) IconButton({ context.dial(g.phone, vm) }) { Icon(Icons.Rounded.Call, "Call ${g.name}") }
            if (g.email.isNotBlank()) IconButton({ context.email(g.email, vm) }) { Icon(Icons.Rounded.Mail, "Email ${g.name}") }
        }
        if (!canEdit) return@AppSheet
        if (guest == null && events.size > 1) Choice(events, event, { it.name }) { event = it; g = g.copy(eventId = it.id) }
        AppField(g.name, { g = g.copy(name = it.take(80)) }, "Name", capital = KeyboardCapitalization.Words, error = if (checked && g.name.isBlank()) "Enter a name" else null)
        AppField(g.group, { g = g.copy(group = it.take(40)) }, "Group", hint = "Family, friends, work")
        Label("Reply")
        Segments(Rsvp.entries, g.rsvp, { it.label }) { g = g.copy(rsvp = it) }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Bringing with them", Modifier.weight(1f), style = type.bodyLarge)
            FilledTonalIconButton({ g = g.copy(plusOnes = g.plusOnes - 1) }, enabled = g.plusOnes > 0) { Icon(Icons.Rounded.Remove, "One fewer") }
            AnimatedContent(g.plusOnes, label = "count") { Text("$it", Modifier.width(36.dp), style = type.titleMedium, textAlign = TextAlign.Center) }
            FilledTonalIconButton({ g = g.copy(plusOnes = g.plusOnes + 1) }, enabled = g.plusOnes < 20) { Icon(Icons.Rounded.Add, "One more") }
        }
        Column(Modifier.group()) {
            SwitchRow("Invitation sent", g.invited) { g = g.copy(invited = it) }
            SwitchRow("Arrived", g.arrived) { g = g.copy(arrived = it) }
        }
        AppField(g.diet, { g = g.copy(diet = it.take(80)) }, "Food or access needs")
        AppField(g.phone, { g = g.copy(phone = it.take(20)) }, "Phone", keyboard = KeyboardType.Phone)
        AppField(g.email, { g = g.copy(email = it.take(120)) }, "Email", keyboard = KeyboardType.Email, capital = KeyboardCapitalization.None, error = emailError.takeIf { checked })
        MainButton(if (guest == null) "Add guest" else "Save guest", { checked = true; if (g.name.isNotBlank() && emailError == null) close { vm.saveGuest(g.copy(name = g.name.trim(), email = g.email.trim(), group = g.group.trim())) } }, Modifier.fillMaxWidth())
        if (guest != null) TextButton({ close { vm.deleteGuest(guest) } }, Modifier.fillMaxWidth()) { Text("Remove guest", color = scheme.error) }
    }
}

@Composable
fun ScheduleSheet(vm: PlannerViewModel, event: Event, item: ScheduleItem?, onClosed: () -> Unit) {
    var title by remember { mutableStateOf(item?.title.orEmpty()) }
    var place by remember { mutableStateOf(item?.place.orEmpty()) }
    var day by remember { mutableStateOf((item?.start ?: event.startsAt).toLocalDate()) }
    var from by remember { mutableStateOf((item?.start ?: event.startsAt).toLocalTime()) }
    var to by remember { mutableStateOf(item?.end?.toLocalTime() ?: event.startsAt.toLocalTime().plusHours(1)) }
    var big by remember { mutableStateOf(item?.milestone ?: false) }
    var checked by remember { mutableStateOf(false) }
    // An end that is earlier than the start means it runs past midnight.
    val end = if (to > from) day.atTime(to) else day.plusDays(1).atTime(to)
    AppSheet(if (item == null) "Add to the schedule" else "Edit schedule", onClosed) { close ->
        AppField(title, { title = it.take(80) }, "What happens?", error = if (checked && title.isBlank()) "Give it a name" else null)
        DateButton("Choose date", day) { day = it }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            TimeButton("Starts", from, Modifier.weight(1f)) { from = it }
            Quiet("to")
            TimeButton("Ends", to, Modifier.weight(1f)) { to = it }
        }
        if (to <= from) Quiet("Ends the next day")
        AppField(place, { place = it.take(80) }, "Where?")
        Column(Modifier.group()) { SwitchRow("Big moment", big, detail = "Stands out on the timeline and calendar") { big = it } }
        MainButton(if (item == null) "Add to schedule" else "Save", { checked = true; if (title.isNotBlank()) close { vm.saveScheduleItem(ScheduleItem(item?.id ?: PlannerViewModel.newId(), event.id, title.trim(), day.atTime(from), end, place.trim(), big)) } }, Modifier.fillMaxWidth())
        if (item != null) TextButton({ close { vm.deleteScheduleItem(item) } }, Modifier.fillMaxWidth()) { Text("Remove", color = scheme.error) }
    }
}

@Composable
fun VendorSheet(vm: PlannerViewModel, event: Event, vendor: Vendor?, onClosed: () -> Unit) {
    var v by remember { mutableStateOf(vendor ?: Vendor(PlannerViewModel.newId(), event.id, "", "", 0, BookingStatus.SHORTLISTED, 0, look = (0..5).random())) }
    var price by remember { mutableStateOf(vendor?.let { Money.toInput(it.priceMinor, event.currency) }.orEmpty()) }
    var checked by remember { mutableStateOf(false) }
    val minor = Money.parse(price, event.currency)
    AppSheet(if (vendor == null) "Add a vendor" else "Edit vendor", onClosed) { close ->
        AppField(v.name, { v = v.copy(name = it.take(80)) }, "Name", capital = KeyboardCapitalization.Words, error = if (checked && v.name.isBlank()) "Enter a name" else null)
        AppField(v.service, { v = v.copy(service = it.take(40)) }, "Service", hint = "Catering, music, photography", error = if (checked && v.service.isBlank()) "Say what they do" else null)
        AppField(price, { price = it }, "Price in ${event.currency}", keyboard = KeyboardType.Decimal, error = if (checked && minor == null) "Enter an amount, like 50000" else null)
        AppField(v.phone, { v = v.copy(phone = it.take(20)) }, "Phone", keyboard = KeyboardType.Phone)
        AppField(v.email, { v = v.copy(email = it.take(120)) }, "Email", keyboard = KeyboardType.Email, capital = KeyboardCapitalization.None)
        AppField(v.notes, { v = v.copy(notes = it) }, "Notes", lines = 2)
        MainButton(if (vendor == null) "Add vendor" else "Save vendor", { checked = true; if (v.name.isNotBlank() && v.service.isNotBlank() && minor != null) close { vm.saveVendor(v.copy(name = v.name.trim(), service = v.service.trim(), priceMinor = minor, email = v.email.trim())) } }, Modifier.fillMaxWidth())
    }
}

val EMAIL = Regex("""[^\s@]+@[^\s@]+\.[^\s@]+""")

fun Context.dial(phone: String, vm: PlannerViewModel) = launchOr(Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", phone, null)), vm, "No phone app on this device")
fun Context.email(address: String, vm: PlannerViewModel) = launchOr(Intent(Intent.ACTION_SENDTO, Uri.fromParts("mailto", address, null)), vm, "No email app on this device")
private fun Context.launchOr(intent: Intent, vm: PlannerViewModel, problem: String) { if (runCatching { startActivity(intent) }.isFailure) vm.say(problem) }
