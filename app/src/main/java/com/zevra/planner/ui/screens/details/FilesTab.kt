package com.zevra.planner.ui.screens.details

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import com.zevra.planner.model.EventFile
import com.zevra.planner.model.FileKind
import com.zevra.planner.ui.PlannerViewModel
import com.zevra.planner.ui.canEditTasks
import com.zevra.planner.ui.components.EmptyNote
import com.zevra.planner.ui.components.MainButton
import com.zevra.planner.ui.components.Quiet
import com.zevra.planner.ui.components.SectionTitle
import com.zevra.planner.ui.components.SwipeAction
import com.zevra.planner.ui.components.SwipeRow
import com.zevra.planner.ui.dialogs.AppSheet
import com.zevra.planner.ui.modifiers.page
import com.zevra.planner.ui.theme.colors
import com.zevra.planner.ui.theme.corners
import com.zevra.planner.ui.theme.scheme
import com.zevra.planner.ui.theme.status
import com.zevra.planner.ui.theme.type
import com.zevra.planner.utils.shortDate
import java.time.LocalDate
import kotlinx.coroutines.launch

private fun size(bytes: Long) = if (bytes >= 1_000_000) "%.1f MB".format(bytes / 1_000_000.0) else "${(bytes / 1000).coerceAtLeast(1)} KB"

private fun FileKind.icon() = when (this) {
    FileKind.PDF -> Icons.Rounded.PictureAsPdf
    FileKind.IMAGE -> Icons.Rounded.Image
    FileKind.SHEET -> Icons.Rounded.TableChart
    FileKind.DOC -> Icons.Rounded.Description
}

@Composable
fun FilesTab(here: EventScope) {
    val context = LocalContext.current
    var sample by remember { mutableStateOf<EventFile?>(null) }
    val canEdit = here.role.canEditTasks
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) readFile(context, uri, here.event.id)?.let(here.vm::saveFile) ?: here.vm.say("That file couldn't be opened") }
    val add = { pick.launch(arrayOf("*/*")) }
    Column(Modifier.page(), Arrangement.spacedBy(8.dp)) {
        SectionTitle("Files", action = if (canEdit && here.files.isNotEmpty()) "Add file" else null, onAction = add)
        if (here.files.isEmpty()) EmptyNote("No files yet", "Keep contracts, receipts and ideas in one place.", action = if (canEdit) "Add file" else null, onAction = add)
        here.files.forEach { f ->
            key(f.id) {
                SwipeRow(returns = true, left = if (canEdit) SwipeAction("Remove", Icons.Rounded.Delete, status.error) { here.vm.deleteFile(f) } else null) { actions ->
                    Row(actions.fillMaxWidth().clip(corners.medium).background(scheme.surfaceContainer).clickable(onClickLabel = "Open file") { if (f.uri == null) sample = f else if (!open(context, f.uri)) here.vm.say("No app on this phone can open that file") }.padding(14.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
                        Box(Modifier.size(44.dp).background(here.event.accent.colors().cover, corners.small), Alignment.Center) { Icon(f.kind.icon(), null, tint = here.event.accent.colors().onCover) }
                        Column(Modifier.weight(1f)) {
                            Text(f.name, style = type.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Quiet("${f.kind.label}, ${size(f.bytes)}, ${shortDate(f.addedOn, LocalDate.now())}")
                        }
                    }
                }
            }
        }
    }
    sample?.let { f ->
        AppSheet(f.name, { sample = null }) { close ->
            Text("This is a sample entry, so there's no file behind it. Files you add yourself open normally.", style = type.bodyLarge)
            MainButton("Close", { close {} }, Modifier.fillMaxWidth())
        }
    }
}

private fun readFile(context: Context, uri: Uri, eventId: String): EventFile? = runCatching {
    var name = "File"
    var bytes = 0L
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
        if (c.moveToFirst()) { name = c.getString(0) ?: name; bytes = c.getLong(1) }
    }
    val mime = context.contentResolver.getType(uri).orEmpty()
    val kind = when {
        mime.startsWith("image/") -> FileKind.IMAGE
        mime == "application/pdf" -> FileKind.PDF
        "sheet" in mime || "excel" in mime || "csv" in mime -> FileKind.SHEET
        else -> FileKind.DOC
    }
    EventFile(PlannerViewModel.newId(), eventId, name, kind, bytes, LocalDate.now(), uri.toString())
}.getOrNull()

private fun open(context: Context, uri: String): Boolean = runCatching {
    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(uri)).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
}.isSuccess
