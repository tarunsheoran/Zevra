package com.zevra.planner.ui.screens.details

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zevra.planner.model.Expense
import com.zevra.planner.ui.animations.Motion
import com.zevra.planner.ui.canEditEvent
import com.zevra.planner.ui.components.EmptyNote
import com.zevra.planner.ui.components.Quiet
import com.zevra.planner.ui.components.SectionTitle
import com.zevra.planner.ui.components.Segments
import com.zevra.planner.ui.components.StatusTag
import com.zevra.planner.ui.components.SwipeAction
import com.zevra.planner.ui.components.SwipeRow
import com.zevra.planner.ui.dialogs.ExpenseSheet
import com.zevra.planner.ui.modifiers.group
import com.zevra.planner.ui.modifiers.page
import com.zevra.planner.ui.theme.chartColors
import com.zevra.planner.ui.theme.corners
import com.zevra.planner.ui.theme.scheme
import com.zevra.planner.ui.theme.status
import com.zevra.planner.ui.theme.type
import com.zevra.planner.ui.widgets.CountMoney
import com.zevra.planner.ui.widgets.Donut
import com.zevra.planner.ui.widgets.FillBar
import com.zevra.planner.ui.widgets.Slice
import com.zevra.planner.ui.widgets.SpendLine
import com.zevra.planner.utils.Money
import com.zevra.planner.utils.budgetOf
import com.zevra.planner.utils.shortDate
import com.zevra.planner.utils.spendingLine
import java.time.LocalDate
import kotlin.math.roundToInt

private enum class PaidFilter(val label: String) { ALL("All"), PAID("Paid"), PENDING("To pay") }

@Composable
fun BudgetTab(here: EventScope) {
    val event = here.event
    val sum = budgetOf(event.budgetMinor, here.expenses)
    val canEdit = here.role.canEditEvent
    val money: (Long) -> String = { m -> Money.format(m, event.currency) }
    var filter by rememberSaveable { mutableStateOf(PaidFilter.ALL) }
    var slice by remember { mutableStateOf<Int?>(null) }
    var editing by remember { mutableStateOf<Expense?>(null) }
    var adding by remember { mutableStateOf(false) }
    Column(Modifier.page(), Arrangement.spacedBy(24.dp)) {
        Column(Modifier.group().padding(20.dp), Arrangement.spacedBy(12.dp)) {
            Quiet(if (sum.remaining < 0) "Over budget by" else "Left to spend")
            CountMoney(kotlin.math.abs(sum.remaining), event.currency, type.displaySmall)
            FillBar(sum.used, if (sum.used > 1f) status.error else scheme.tertiary, label = "${(sum.used * 100).roundToInt()} percent of the budget paid")
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
                listOf("Budget" to sum.total, "Paid" to sum.spent, "To pay" to sum.pending).forEach { (label, value) -> Column(Modifier.weight(1f)) { Quiet(label); Text(money(value), style = type.titleSmall) } }
            }
            if (sum.total > 0 && sum.afterPending < 0) StatusTag("Pending payments take you ${money(-sum.afterPending)} over", status.error)
        }
        if (here.expenses.isEmpty()) EmptyNote("No spending yet", "Add what you've paid and what you still owe.", action = if (canEdit) "Add expense" else null, onAction = { adding = true })
        else {
            Column {
                SectionTitle("Where it goes")
                val slices = sum.byCategory.map { (c, v) -> Slice(c.label, v, chartColors[c.ordinal]) }
                BoxWithConstraints {
                    val wide = maxWidth > 520.dp
                    val rows = @Composable { Column(Modifier.group()) { slices.forEachIndexed { i, s -> SliceRow(s, slices.sumOf { x -> x.value }, slice == i, money) { slice = if (slice == i) null else i } } } }
                    if (wide) Row(horizontalArrangement = Arrangement.spacedBy(28.dp), verticalAlignment = Alignment.CenterVertically) { Donut(slices, slice, { i -> slice = i }, money, Modifier.width(240.dp)); Box(Modifier.weight(1f)) { rows() } }
                    else Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(18.dp), Alignment.CenterHorizontally) { Donut(slices, slice, { i -> slice = i }, money, Modifier.fillMaxWidth(0.72f)); rows() }
                }
            }
            val line = spendingLine(here.expenses)
            if (line.size > 1) Column { SectionTitle("Paid over time"); SpendLine(line, scheme.tertiary, money, Modifier.group().padding(18.dp)) }
            Column {
                SectionTitle("Payments", action = if (canEdit) "Add" else null, onAction = { adding = true })
                Segments(PaidFilter.entries, filter, { f -> f.label }) { f -> filter = f }
                val list = here.expenses.filter { x -> filter == PaidFilter.ALL || x.paid == (filter == PaidFilter.PAID) }.sortedByDescending { x -> x.date }
                Column(Modifier.padding(top = 8.dp).animateContentSize(Motion.gentle())) {
                    if (list.isEmpty()) Quiet("Nothing here", Modifier.padding(12.dp))
                    list.forEach { x ->
                        key(x.id) {
                            SwipeRow(
                                Modifier.padding(vertical = 4.dp), returns = true,
                                right = if (canEdit) SwipeAction(if (x.paid) "Mark as to pay" else "Mark as paid", Icons.Rounded.Payments, status.success) { here.vm.saveExpense(x.copy(paid = !x.paid)) } else null,
                                left = if (canEdit) SwipeAction("Delete", Icons.Rounded.Delete, status.error) { here.vm.deleteExpense(x) } else null,
                            ) { actions -> ExpenseRow(x, money, canEdit, actions) { editing = x } }
                        }
                    }
                }
            }
        }
    }
    if (adding) ExpenseSheet(here.vm, listOf(event), null) { adding = false }
    editing?.let { x -> ExpenseSheet(here.vm, listOf(event), x) { editing = null } }
}

@Composable
private fun SliceRow(s: Slice, total: Long, on: Boolean, money: (Long) -> String, onClick: () -> Unit) {
    val fill by animateColorAsState(if (on) scheme.surfaceContainerHigh else Color.Transparent, label = "row")
    Row(Modifier.fillMaxWidth().background(fill).selectable(on, onClick = onClick).padding(horizontal = 16.dp, vertical = 13.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        Box(Modifier.size(12.dp).background(s.color, CircleShape))
        Text(s.label, Modifier.weight(1f), style = type.bodyLarge)
        Quiet("${(s.value * 100.0 / total).roundToInt()}%")
        Text(money(s.value), style = type.titleSmall)
    }
}

@Composable
private fun ExpenseRow(x: Expense, money: (Long) -> String, canEdit: Boolean, modifier: Modifier, onOpen: () -> Unit) {
    val late = !x.paid && x.date < LocalDate.now()
    Row(modifier.fillMaxWidth().clip(corners.medium).background(scheme.surfaceContainer).clickable(canEdit, onClick = onOpen).padding(16.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
            Text(x.title, style = type.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Quiet("${x.category.label}, ${if (x.paid) "paid" else "due"} ${shortDate(x.date, LocalDate.now())}")
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(money(x.amountMinor), style = type.titleMedium)
            StatusTag(if (x.paid) "Paid" else if (late) "Late" else "To pay", if (x.paid) status.success else if (late) status.error else status.warning)
        }
    }
}
