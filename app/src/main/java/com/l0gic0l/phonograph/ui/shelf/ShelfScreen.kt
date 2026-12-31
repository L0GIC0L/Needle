package com.l0gic0l.phonograph.ui.shelf

import com.l0gic0l.phonograph.ui.expressive.PopIcon
import com.l0gic0l.phonograph.ui.expressive.ShapeBadge
import com.l0gic0l.phonograph.ui.expressive.Badge
import androidx.compose.animation.animateColorAsState
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.ui.text.style.TextAlign
import com.l0gic0l.phonograph.ui.Doing
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Share
import com.l0gic0l.phonograph.ui.studio.FilmPainter
import com.l0gic0l.phonograph.ui.studio.Ink
import com.l0gic0l.phonograph.ui.studio.rememberInk
import com.l0gic0l.phonograph.ui.theme.Tint
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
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
    var trimming by rememberSaveable { mutableStateOf<String?>(null) }
    val length = clock(all.sumOf { it.seconds })
    // Videos too, as their sound can be played like any other.
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let(app::bring) }
    fun add() = try { pick.launch(arrayOf("audio/*", "application/ogg", "video/*")) } catch (_: ActivityNotFoundException) { app.tell("There is no app to choose a file with") }
    PageScaffold("Shelf", null, actions = { IconButton(::add, enabled = app.bringing == null) { Icon(Icons.Rounded.LibraryMusic, "Add a sound from the phone") } }, subtitle = if (all.isEmpty()) "Nothing here yet" else "${all.size} ${if (all.size == 1) "recording" else "recordings"}, $length in all") { page ->
        LazyColumn(
            page.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp + barRoom),
            verticalArrangement = Arrangement.spacedBy(2.dp), horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (all.isEmpty()) item {
                Column(Modifier.widthIn(max = 420.dp).padding(horizontal = 16.dp, vertical = 72.dp), Arrangement.spacedBy(20.dp), Alignment.CenterHorizontally) {
                    ShapeBadge(Icons.Rounded.Album, Badge.COOKIE, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer, size = 112.dp)
                    Text("Record something on the first page and it will stand here. Recordings never leave the phone unless you share them.", style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
                    FilledTonalButton(::add, enabled = app.bringing == null) { Text("Add a sound from the phone") }
                }
            }
            itemsIndexed(all, key = { _, r -> r.id }) { i, r ->
                val here = app.current?.id == r.id
                Row(
                    r, i, all.size, here, here && app.doing == Doing.PLAYING, { if (app.length > 0) (app.place / app.length).toFloat() else 0f }, Modifier.animateItem().widthIn(max = 720.dp),
                    onOpen = { onOpen(r, false) }, onPlay = { if (here && app.doing == Doing.PLAYING) app.togglePlay() else onOpen(r, true) }, onRename = { renaming = r.id }, onTrim = { trimming = r.id },
                    onShare = { app.export(r) { share(context, it, app) } }, onJourney = { app.exportJourney(r) { share(context, it, app) } }, onFilm = { tint, ink -> FilmPainter(context.applicationContext, r.name, Medium.of(r.medium), tint, ink).let { p -> app.exportFilm(r, p::paint) { share(context, it, app) } } }, onDelete = { app.delete(r) },
                )
            }
        }
    }
    all.firstOrNull { it.id == trimming }?.let { r -> Trim(app, r) { trimming = null } }
    all.firstOrNull { it.id == renaming }?.let { r -> Rename(r, { renaming = null }) { app.rename(r, it); renaming = null } }
}

private fun share(context: Context, file: File, app: PhonographModel) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
    val send = Intent(Intent.ACTION_SEND).setType(if (file.extension == "mp4") "video/mp4" else "audio/wav").putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    send.clipData = android.content.ClipData.newRawUri(null, uri)
    try {
        context.startActivity(Intent.createChooser(send, null))
    } catch (_: ActivityNotFoundException) {
        app.tell("There is no app to share it with")
    }
}

/** One recording. The one on the machine is [here]: it has the color of its medium, and its outline is filled as [far] as it has run. */
@Composable
private fun Row(r: Recording, index: Int, count: Int, here: Boolean, playing: Boolean, far: () -> Float, modifier: Modifier, onOpen: () -> Unit, onPlay: () -> Unit, onRename: () -> Unit, onTrim: () -> Unit, onShare: () -> Unit, onJourney: () -> Unit, onFilm: (Tint, Ink) -> Unit, onDelete: () -> Unit) {
    val medium = Medium.of(r.medium)
    val c = tintOf(medium)
    val metal = rememberInk(c)
    val scheme = MaterialTheme.colorScheme
    val press = remember { MutableInteractionSource() }
    val pressed by press.collectIsPressedAsState()
    var menu by remember { mutableStateOf(false) }
    val ground by animateColorAsState(if (here) c.container else scheme.surfaceContainer, MaterialTheme.motionScheme.defaultEffectsSpec(), label = "row")
    val ink = if (here) c.onContainer else scheme.onSurface
    Surface(modifier.fillMaxWidth().arriving(index), shape = pressedStackShape(index, count, pressed), color = ground, contentColor = ink) {
        Row(Modifier.clickable(press, LocalIndication.current, role = Role.Button, onClickLabel = "Put on the machine", onClick = onOpen).padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            MediumBadge(medium, if (here) scheme.surfaceContainerLowest else c.container, active = pressed || here)
            Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                Text(r.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${medium.label} · ${clock(r.seconds)} · ${madeOn(r)}", style = MaterialTheme.typography.bodySmall, color = if (here) ink else scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Outline(r.outline, c.strong, { if (here && far() > 0f) far() else 1f }, Modifier.fillMaxWidth().height(26.dp).padding(top = 6.dp))
            }
            FilledIconButton(onPlay, colors = IconButtonDefaults.filledIconButtonColors(c.strong, c.onStrong)) { PopIcon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "${if (playing) "Pause" else "Play"} ${r.name}") }
            Box {
                IconButton({ menu = true }) { Icon(Icons.Rounded.MoreVert, "More for ${r.name}") }
                DropdownMenu(menu, { menu = false }) {
                    DropdownMenuItem({ Text("Rename") }, { menu = false; onRename() }, leadingIcon = { Icon(Icons.Rounded.Edit, null) })
                    DropdownMenuItem({ Text("Trim") }, { menu = false; onTrim() }, leadingIcon = { Icon(Icons.Rounded.ContentCut, null) })
                    DropdownMenuItem({ Text("Share as heard on ${medium.label}") }, { menu = false; onShare() }, leadingIcon = { Icon(Icons.Rounded.Share, null) })
                    DropdownMenuItem({ Text("Share as a video") }, { menu = false; onFilm(c, metal) }, leadingIcon = { Icon(Icons.Rounded.Movie, null) })
                    DropdownMenuItem({ Text("Share from tinfoil to Voicewriter") }, { menu = false; onJourney() }, leadingIcon = { Icon(Icons.Rounded.Timeline, null) })
                    DropdownMenuItem({ Text("Delete") }, { menu = false; onDelete() }, leadingIcon = { Icon(Icons.Rounded.Delete, null) })
                }
            }
        }
    }
}

private fun madeOn(r: Recording): String =
    if (r.madeAt == 0L) "Included" else DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).format(Instant.ofEpochMilli(r.madeAt).atZone(ZoneId.systemDefault()))

@Composable
private fun Outline(bars: List<Int>, color: Color, far: () -> Float, modifier: Modifier) {
    Canvas(modifier) {
        val step = size.width / bars.size
        val upTo = far()
        bars.forEachIndexed { i, b ->
            val h = (b / 100f * size.height).coerceAtLeast(step * 0.5f) - step * 0.5f
            val x = (i + 0.5f) * step
            drawLine(if ((i + 0.5f) / bars.size <= upTo) color else color.copy(alpha = 0.35f), Offset(x, (size.height - h) / 2), Offset(x, (size.height + h) / 2), step * 0.5f, StrokeCap.Round)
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
