package com.zevra.planner.ui.dialogs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.zevra.planner.ui.components.DateDialog
import com.zevra.planner.ui.components.TimeDialog
import com.zevra.planner.ui.theme.corners
import com.zevra.planner.ui.theme.scheme
import com.zevra.planner.ui.theme.type
import com.zevra.planner.utils.clock
import com.zevra.planner.utils.shortDate
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.launch

/** The bottom sheet every form uses. Call the given `close` to slide it away before doing something. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppSheet(title: String, onClosed: () -> Unit, content: @Composable ColumnScope.(close: (then: () -> Unit) -> Unit) -> Unit) {
    val state = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded))
    val scope = rememberCoroutineScope()
    var closing by remember { mutableStateOf(false) }
    val close: (() -> Unit) -> Unit = { then ->
        // Ignores a second tap while the sheet is already leaving, so nothing saves twice.
        if (!closing) {
            closing = true
            then()
            scope.launch { state.hide() }.invokeOnCompletion { onClosed() }
        }
    }
    ModalBottomSheet(onClosed, sheetState = state, containerColor = scheme.surfaceContainerLow) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 20.dp).navigationBarsPadding().imePadding(),
            Arrangement.spacedBy(14.dp),
        ) {
            Text(title, Modifier.semantics { heading() }, style = type.headlineSmall)
            content(close)
        }
    }
}

@Composable
fun ConfirmDialog(title: String, body: String, action: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss, title = { Text(title) }, text = { Text(body) },
        confirmButton = { TextButton({ onDismiss(); onConfirm() }) { Text(action, color = scheme.error) } },
        dismissButton = { TextButton(onDismiss) { Text("Keep it") } },
    )
}

/** Date button that opens the calendar. Pass [onClear] when having no date is fine. */
@Composable
fun DateButton(label: String, date: LocalDate?, modifier: Modifier = Modifier, onClear: (() -> Unit)? = null, onPick: (LocalDate) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        OutlinedButton({ open = true }, Modifier.weight(1f).heightIn(min = 52.dp), shape = corners.medium) {
            Icon(Icons.Rounded.CalendarMonth, null, Modifier.size(20.dp))
            Text(date?.let { shortDate(it, LocalDate.now()) } ?: label, Modifier.padding(start = 8.dp), maxLines = 1)
        }
        if (date != null && onClear != null) IconButton(onClear) { Icon(Icons.Rounded.Close, "Remove date") }
    }
    if (open) DateDialog(date ?: LocalDate.now(), { open = false }, onPick)
}

@Composable
fun TimeButton(label: String, time: LocalTime, modifier: Modifier = Modifier, onPick: (LocalTime) -> Unit) {
    var open by remember { mutableStateOf(false) }
    OutlinedButton({ open = true }, modifier.heightIn(min = 52.dp).semantics { contentDescription = "$label: ${clock(time)}" }, shape = corners.medium) { Text(clock(time), maxLines = 1) }
    if (open) TimeDialog(time, { open = false }, onPick)
}
