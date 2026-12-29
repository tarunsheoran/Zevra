package com.zevra.planner.ui.screens.events

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import com.zevra.planner.model.Accent
import com.zevra.planner.model.Event
import com.zevra.planner.model.EventDraft
import com.zevra.planner.model.EventKind
import com.zevra.planner.model.Field
import com.zevra.planner.model.Member
import com.zevra.planner.model.MemberRole
import com.zevra.planner.model.Person
import com.zevra.planner.model.toDraft
import com.zevra.planner.model.toEvent
import com.zevra.planner.ui.PlannerViewModel
import com.zevra.planner.ui.components.DateDialog
import com.zevra.planner.ui.components.EventCover
import com.zevra.planner.ui.components.MainButton
import com.zevra.planner.ui.components.RoundButton
import com.zevra.planner.ui.components.TimeDialog
import com.zevra.planner.ui.theme.colors
import com.zevra.planner.ui.theme.scheme
import com.zevra.planner.utils.Money
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.launch

/** Holds the form while it is being filled in. [original] is null for a new event. */
class EditorViewModel(private val original: Event?) : ViewModel() {
    val isEdit = original != null
    val id: String = original?.id ?: PlannerViewModel.newId()
    private val first = original?.toDraft() ?: EventDraft()

    var draft by mutableStateOf(first); private set
    var step by mutableIntStateOf(0); private set
    var checked by mutableStateOf(false); private set

    val hasChanges get() = draft != first
    val lastStep = EventDraft.steps.lastIndex
    val errors: Map<Field, String> get() = if (checked) draft.errors() else emptyMap()

    fun change(block: EventDraft.() -> EventDraft) { draft = draft.block() }
    fun pick(kind: EventKind) = change { copy(kind = kind, accent = if (isEdit) accent else kind.accent) }

    fun back(): Boolean {
        if (isEdit || step == 0) return false
        step--
        checked = false
        return true
    }

    /** Moves on, or returns the finished event on the last step. */
    fun next(me: Person): Event? {
        checked = true
        val fields = if (isEdit) Field.entries.toSet() else EventDraft.steps[step]
        if (draft.errors().keys.any { it in fields }) return null
        if (!isEdit && step < lastStep) {
            step++
            checked = false
            return null
        }
        return draft.toEvent(id, original?.members ?: listOf(Member(me.id, MemberRole.OWNER)))
    }
}

@Composable
fun EditorScreen(vm: EditorViewModel, me: Person, onClose: () -> Unit, onSave: (Event) -> Unit) {
    var confirmLeave by remember { mutableStateOf(false) }
    var saved by remember { mutableStateOf(false) }
    fun back() { if (!vm.back()) { if (vm.hasChanges) confirmLeave = true else onClose() } }
    BackHandler { back() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { Preview(vm, ::back) },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.background) {
                Column(
                    Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(horizontal = 20.dp, vertical = 12.dp),
                    Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally,
                ) {
                    MainButton(
                        if (vm.isEdit) "Save changes" else if (vm.step < vm.lastStep) "Continue" else "Create event",
                        { if (!saved) vm.next(me)?.let { saved = true; onSave(it) } }, Modifier.widthIn(max = 640.dp).fillMaxWidth(),
                    )
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), Alignment.TopCenter) {
            if (vm.isEdit) {
                StepPage { KindStep(vm); DetailsStep(vm); ExtrasStep(vm) }
            } else {
                AnimatedContent(
                    vm.step,
                    transitionSpec = {
                        val way = if (targetState > initialState) 1 else -1
                        (slideInHorizontally { it / 5 * way } + fadeIn()) togetherWith (slideOutHorizontally { -it / 5 * way } + fadeOut()) using SizeTransform(clip = false)
                    },
                    label = "step",
                ) { step ->
                    StepPage {
                        when (step) { 0 -> KindStep(vm); 1 -> DetailsStep(vm); else -> ExtrasStep(vm) }
                    }
                }
            }
        }
    }
    if (confirmLeave) {
        AlertDialog(
            onDismissRequest = { confirmLeave = false },
            title = { Text(if (vm.isEdit) "Discard your changes?" else "Discard this event?") },
            text = { Text("Nothing you typed here has been saved.") },
            confirmButton = { TextButton({ confirmLeave = false; onClose() }) { Text("Discard") } },
            dismissButton = { TextButton({ confirmLeave = false }) { Text("Keep editing") } },
        )
    }
}

/** The event's cover, updating live as details are filled in. */
@Composable
private fun Preview(vm: EditorViewModel, onBack: () -> Unit) {
    val draft = vm.draft
    val target = draft.accent.colors()
    Box(Modifier.fillMaxWidth().background(target.cover).animateContentSize()) {
        Crossfade(Triple(draft.kind, draft.accent, draft.photo), Modifier.matchParentSize(), tween(400), label = "cover") { (kind, accent, photo) ->
            EventCover(kind ?: EventKind.OTHER, accent, photo, Modifier.fillMaxSize())
        }
        // A light veil on the left keeps the title readable over any picture.
        Box(Modifier.matchParentSize().background(Brush.horizontalGradient(listOf(scheme.background.copy(alpha = 0.88f), scheme.background.copy(alpha = 0f)))))
        Column(Modifier.statusBarsPadding().padding(horizontal = 8.dp, vertical = 8.dp)) {
            RoundButton(Icons.AutoMirrored.Rounded.ArrowBack, "Back", onBack)
            Column(Modifier.height(72.dp).widthIn(max = 270.dp).padding(horizontal = 12.dp), Arrangement.Bottom) {
                Text(
                    draft.name.ifBlank { draft.category.ifBlank { "New event" } }, Modifier.semantics { heading() },
                    style = MaterialTheme.typography.headlineSmall, color = scheme.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (!vm.isEdit) {
            val done by animateFloatAsState((vm.step + 1f) / (vm.lastStep + 1), label = "steps")
            LinearProgressIndicator(
                { done }, Modifier.align(Alignment.BottomCenter).fillMaxWidth().semantics { contentDescription = "Step ${vm.step + 1} of ${vm.lastStep + 1}" },
                color = scheme.primary, trackColor = target.petalDark,
            )
        }
    }
}

@Composable
private fun StepPage(content: @Composable () -> Unit) {
    Column(
        Modifier.widthIn(max = 640.dp).fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        Arrangement.spacedBy(16.dp),
    ) { content() }
}

@Composable
private fun Title(text: String) = Text(text, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)

@Composable
private fun ErrorText(text: String?) {
    if (text != null) Text(text, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
}

private fun EventKind.icon(): ImageVector = when (this) {
    EventKind.WEDDING -> Icons.Rounded.Favorite
    EventKind.BIRTHDAY -> Icons.Rounded.Cake
    EventKind.CONFERENCE -> Icons.Rounded.Groups
    EventKind.CORPORATE -> Icons.Rounded.Business
    EventKind.CONCERT -> Icons.Rounded.MusicNote
    EventKind.TRIP -> Icons.Rounded.Flight
    EventKind.OTHER -> Icons.Rounded.Celebration
}

@Composable
private fun KindStep(vm: EditorViewModel) {
    Title("What are you planning?")
    EventKind.entries.chunked(2).forEach { pair ->
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
            pair.forEach { kind -> KindTile(kind, vm.draft.kind == kind, Modifier.weight(1f)) { vm.pick(kind) } }
            if (pair.size == 1) Spacer(Modifier.weight(1f))
        }
    }
    if (vm.draft.kind == EventKind.OTHER) {
        OutlinedTextField(
            vm.draft.customKind, { vm.change { copy(customKind = it) } }, Modifier.fillMaxWidth(),
            label = { Text("What kind of event is it?") }, singleLine = true, shape = MaterialTheme.shapes.medium,
            isError = Field.KIND in vm.errors, keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        )
    }
    ErrorText(vm.errors[Field.KIND])
}

@Composable
private fun KindTile(kind: EventKind, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = kind.accent.colors()
    val fill by animateColorAsState(if (selected) colors.tint else MaterialTheme.colorScheme.surfaceContainerLow, label = "fill")
    val line by animateColorAsState(if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outlineVariant, label = "line")
    Column(
        modifier.heightIn(min = 104.dp).clip(MaterialTheme.shapes.medium).background(fill)
            .border(if (selected) 2.dp else 1.dp, line, MaterialTheme.shapes.medium)
            .selectable(selected, role = Role.RadioButton, onClick = onClick).padding(16.dp),
        Arrangement.SpaceBetween,
    ) {
        Icon(kind.icon(), null, Modifier.size(28.dp), tint = colors.mark)
        Text(kind.label, Modifier.padding(top = 14.dp), style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun DetailsStep(vm: EditorViewModel) {
    val d = vm.draft
    Title("The basics")
    OutlinedTextField(
        d.name, { vm.change { copy(name = it) } }, Modifier.fillMaxWidth(), label = { Text("Event name") }, singleLine = true,
        placeholder = { Text("Meera and Arjun's wedding") }, isError = Field.NAME in vm.errors,
        supportingText = vm.errors[Field.NAME]?.let { { Text(it) } }, shape = MaterialTheme.shapes.medium,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
    )
    DateTimeRow("Starts", d.startDate, d.startTime, { vm.change { withStartDate(it) } }, { vm.change { copy(startTime = it) } })
    ErrorText(vm.errors[Field.START])
    DateTimeRow("Ends", d.endDate, d.endTime, { vm.change { copy(endDate = it) } }, { vm.change { copy(endTime = it) } }, d.startDate)
    ErrorText(vm.errors[Field.END])
    OutlinedTextField(
        d.venue, { vm.change { copy(venue = it) } }, Modifier.fillMaxWidth(), label = { Text("Place (optional)") },
        isError = Field.VENUE in vm.errors, supportingText = vm.errors[Field.VENUE]?.let { { Text(it) } }, shape = MaterialTheme.shapes.medium,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
    )
}

@Composable
private fun DateTimeRow(
    label: String, date: LocalDate?, time: LocalTime, onDate: (LocalDate) -> Unit, onTime: (LocalTime) -> Unit, fallback: LocalDate? = null,
) {
    var pickDate by remember { mutableStateOf(false) }
    var pickTime by remember { mutableStateOf(false) }
    val dateText = date?.format(DateTimeFormatter.ofPattern("EEE d MMM yyyy", Locale.ENGLISH)) ?: "Choose date"
    val timeText = time.format(DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)).lowercase(Locale.ENGLISH)
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        Text(label, Modifier.widthIn(min = 52.dp), style = MaterialTheme.typography.titleSmall)
        OutlinedButton({ pickDate = true }, Modifier.weight(1.5f).heightIn(min = 52.dp).semantics { contentDescription = "$label, date: $dateText" }, shape = MaterialTheme.shapes.medium) { Text(dateText, maxLines = 1) }
        OutlinedButton({ pickTime = true }, Modifier.weight(1f).heightIn(min = 52.dp).semantics { contentDescription = "$label, time: $timeText" }, shape = MaterialTheme.shapes.medium) { Text(timeText, maxLines = 1) }
    }
    if (pickDate) DateDialog(date ?: fallback ?: LocalDate.now(), { pickDate = false }, onDate)
    if (pickTime) TimeDialog(time, { pickTime = false }, onTime)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExtrasStep(vm: EditorViewModel) {
    val d = vm.draft
    Title("Size and style")
    Text("Leave anything blank if you don't know yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    OutlinedTextField(
        d.guests, { vm.change { copy(guests = it) } }, Modifier.fillMaxWidth(), label = { Text("Expected guests") }, singleLine = true,
        isError = Field.GUESTS in vm.errors, supportingText = vm.errors[Field.GUESTS]?.let { { Text(it) } }, shape = MaterialTheme.shapes.medium,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
    )
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
        CurrencyPicker(d.currency) { vm.change { copy(currency = it) } }
        val amount = d.budgetMinor
        OutlinedTextField(
            d.budget, { vm.change { copy(budget = it) } }, Modifier.weight(1f), label = { Text("Total budget") }, singleLine = true,
            isError = Field.BUDGET in vm.errors, shape = MaterialTheme.shapes.medium,
            supportingText = vm.errors[Field.BUDGET]?.let { { Text(it) } } ?: amount?.takeIf { it > 0 }?.let { { Text(Money.format(it, d.currency)) } },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        )
    }
    PhotoRow(d.photo) { vm.change { copy(photo = it) } }
    Text("Colour", style = MaterialTheme.typography.titleSmall)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Accent.entries.forEach { AccentDot(it, it == d.accent) { vm.change { copy(accent = it) } } }
    }
    OutlinedTextField(
        d.description, { vm.change { copy(description = it) } }, Modifier.fillMaxWidth(), label = { Text("Notes") }, minLines = 3,
        isError = Field.DESCRIPTION in vm.errors, supportingText = vm.errors[Field.DESCRIPTION]?.let { { Text(it) } }, shape = MaterialTheme.shapes.medium,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
    )
    if (!vm.isEdit) {
        Text(
            "You'll start with ${(d.kind ?: EventKind.OTHER).tasks.size} suggested tasks, dated to fit your event.",
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Uses Android's own photo picker, so the app never asks for access to the gallery. */
@Composable
private fun PhotoRow(photo: String?, onChange: (String?) -> Unit) {
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> if (uri != null) onChange(uri.toString()) }
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        OutlinedButton({ pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, Modifier.heightIn(min = 52.dp), shape = MaterialTheme.shapes.medium) {
            Icon(Icons.Rounded.AddPhotoAlternate, null, Modifier.size(20.dp))
            Text(if (photo == null) "Use my own cover photo" else "Change photo", Modifier.padding(start = 8.dp))
        }
        if (photo != null) TextButton({ onChange(null) }) { Text("Remove") }
    }
}

@Composable
private fun CurrencyPicker(value: String, onPick: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box(Modifier.padding(top = 8.dp)) {
        OutlinedButton({ open = true }, Modifier.heightIn(min = 56.dp).semantics { contentDescription = "Currency: $value" }, shape = MaterialTheme.shapes.medium) {
            Text(value)
            Icon(Icons.Rounded.ArrowDropDown, null)
        }
        DropdownMenu(open, { open = false }) {
            Money.currencies.forEach { DropdownMenuItem({ Text(it) }, { onPick(it); open = false }) }
        }
    }
}

@Composable
fun AccentDot(accent: Accent, selected: Boolean, onClick: () -> Unit) {
    val colors = accent.colors()
    val ring = if (selected) MaterialTheme.colorScheme.onSurface else androidx.compose.ui.graphics.Color.Transparent
    Box(
        Modifier.size(48.dp).border(2.dp, ring, CircleShape).padding(5.dp).clip(CircleShape).background(colors.cover)
            .selectable(selected, role = Role.RadioButton, onClick = onClick).semantics { contentDescription = accent.label },
        Alignment.Center,
    ) { if (selected) Icon(Icons.Rounded.Check, null, tint = colors.onCover) }
}
