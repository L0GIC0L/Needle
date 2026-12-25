package com.l0gic0l.phonograph.ui.shelf

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.l0gic0l.phonograph.core.Medium
import com.l0gic0l.phonograph.core.clock
import com.l0gic0l.phonograph.data.Recording
import com.l0gic0l.phonograph.ui.PhonographModel
import com.l0gic0l.phonograph.ui.components.MediumBadge
import com.l0gic0l.phonograph.ui.components.PageScaffold
import com.l0gic0l.phonograph.ui.components.barRoom
import com.l0gic0l.phonograph.ui.components.tintOf
import com.l0gic0l.phonograph.ui.expressive.arriving
import com.l0gic0l.phonograph.ui.expressive.pressedStackShape
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** Every recording. A tap puts it on the machine. */
@Composable
fun ShelfScreen(app: PhonographModel, onOpen: (Recording, Boolean) -> Unit) {
    val all = app.recordings
    val context = LocalContext.current
    var renaming by rememberSaveable { mutableStateOf<String?>(null) }
    val length = clock(all.sumOf { it.seconds })
    PageScaffold("Shelf", null, subtitle = if (all.isEmpty()) "Nothing here yet" else "${all.size} ${if (all.size == 1) "recording" else "recordings"}, $length in all") { page ->
        LazyColumn(
            page.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp + barRoom),
            verticalArrangement = Arrangement.spacedBy(2.dp), horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (all.isEmpty()) item {
                Text("Record something on the first page and it will stand here. Recordings never leave the phone unless you share them.", Modifier.padding(16.dp), style = MaterialTheme.typography.bodyLarge)
            }
            itemsIndexed(all, key = { _, r -> r.id }) { i, r ->
                Row(
                    r, i, all.size, Modifier.animateItem().widthIn(max = 720.dp),
                    onOpen = { onOpen(r, false) }, onPlay = { onOpen(r, true) }, onRename = { renaming = r.id },
                    onShare = { app.export(r) { share(context, it, app) } }, onDelete = { app.delete(r) },
                )
            }
        }
    }
    all.firstOrNull { it.id == renaming }?.let { r -> Rename(r, { renaming = null }) { app.rename(r, it); renaming = null } }
}

private fun share(context: Context, file: File, app: PhonographModel) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
    val send = Intent(Intent.ACTION_SEND).setType("audio/wav").putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    send.clipData = android.content.ClipData.newRawUri(null, uri)
    try {
        context.startActivity(Intent.createChooser(send, null))
    } catch (_: ActivityNotFoundException) {
        app.tell("There is no app to share it with")
    }
}

@Composable
private fun Row(r: Recording, index: Int, count: Int, modifier: Modifier, onOpen: () -> Unit, onPlay: () -> Unit, onRename: () -> Unit, onShare: () -> Unit, onDelete: () -> Unit) {
    val medium = Medium.of(r.medium)
    val c = tintOf(medium)
    val scheme = MaterialTheme.colorScheme
    val press = remember { MutableInteractionSource() }
    val pressed by press.collectIsPressedAsState()
    var menu by remember { mutableStateOf(false) }
    Surface(modifier.fillMaxWidth().arriving(index), shape = pressedStackShape(index, count, pressed), color = scheme.surfaceContainer) {
        Row(Modifier.clickable(press, LocalIndication.current, role = Role.Button, onClickLabel = "Put on the machine", onClick = onOpen).padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            MediumBadge(medium, c.container, active = pressed)
            Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                Text(r.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${medium.label} · ${clock(r.seconds)} · ${madeOn(r)}", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Outline(r.outline, c.strong, Modifier.fillMaxWidth().height(26.dp).padding(top = 6.dp))
            }
            FilledIconButton(onPlay, colors = IconButtonDefaults.filledIconButtonColors(c.strong, c.onStrong)) { Icon(Icons.Rounded.PlayArrow, "Play ${r.name}") }
            Box {
                IconButton({ menu = true }) { Icon(Icons.Rounded.MoreVert, "More for ${r.name}") }
                DropdownMenu(menu, { menu = false }) {
                    DropdownMenuItem({ Text("Rename") }, { menu = false; onRename() }, leadingIcon = { Icon(Icons.Rounded.Edit, null) })
                    DropdownMenuItem({ Text("Share as heard on ${medium.label}") }, { menu = false; onShare() }, leadingIcon = { Icon(Icons.Rounded.Share, null) })
                    DropdownMenuItem({ Text("Delete") }, { menu = false; onDelete() }, leadingIcon = { Icon(Icons.Rounded.Delete, null) })
                }
            }
        }
    }
}

private fun madeOn(r: Recording): String =
    if (r.madeAt == 0L) "Came with the app" else DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).format(Instant.ofEpochMilli(r.madeAt).atZone(ZoneId.systemDefault()))

@Composable
private fun Outline(bars: List<Int>, color: Color, modifier: Modifier) {
    Canvas(modifier) {
        val step = size.width / bars.size
        bars.forEachIndexed { i, b ->
            val h = (b / 100f * size.height).coerceAtLeast(step * 0.5f) - step * 0.5f
            val x = (i + 0.5f) * step
            drawLine(color, Offset(x, (size.height - h) / 2), Offset(x, (size.height + h) / 2), step * 0.5f, StrokeCap.Round)
        }
    }
}

@Composable
private fun Rename(r: Recording, onClose: () -> Unit, onName: (String) -> Unit) {
    var name by rememberSaveable(r.id) { mutableStateOf(r.name) }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Rename") },
        text = { OutlinedTextField(name, { name = it }, singleLine = true, label = { Text("Name") }) },
        confirmButton = { TextButton({ onName(name) }, enabled = name.isNotBlank()) { Text("Save") } },
        dismissButton = { TextButton(onClose) { Text("Cancel") } },
    )
}
