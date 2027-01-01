@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)

package com.l0gic0l.phonograph.ui.studio

import com.l0gic0l.phonograph.ui.expressive.PopIcon
import com.l0gic0l.phonograph.ui.motion.decorativeMotion
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.l0gic0l.phonograph.core.Machine
import com.l0gic0l.phonograph.core.Medium
import com.l0gic0l.phonograph.core.clock
import com.l0gic0l.phonograph.data.Idea
import com.l0gic0l.phonograph.data.Recording
import com.l0gic0l.phonograph.data.Tab
import com.l0gic0l.phonograph.ui.Doing
import com.l0gic0l.phonograph.ui.PhonographModel
import com.l0gic0l.phonograph.ui.adaptive.HingeSplit
import com.l0gic0l.phonograph.ui.adaptive.LocalRoom
import com.l0gic0l.phonograph.ui.adaptive.Room
import com.l0gic0l.phonograph.ui.adaptive.currentFold
import com.l0gic0l.phonograph.ui.components.MediumBadge
import com.l0gic0l.phonograph.ui.components.tintOf
import com.l0gic0l.phonograph.ui.effects.MovingBackdrop
import com.l0gic0l.phonograph.ui.expressive.Fitting
import com.l0gic0l.phonograph.ui.expressive.RollingText
import com.l0gic0l.phonograph.ui.expressive.blockShape
import com.l0gic0l.phonograph.ui.expressive.rememberMorphingShape
import com.l0gic0l.phonograph.ui.motion.pressScale
import com.l0gic0l.phonograph.ui.theme.Tint
import com.l0gic0l.phonograph.ui.theme.corner
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.roundToInt

/** The phonograph itself. Where there is room, or a hinge, the machine stands on one side and its controls on the other. */
@Composable
fun StudioScreen(app: PhonographModel) {
    val room = LocalRoom.current
    val fold = currentFold()
    val scroll = rememberScrollState()
    // The words to say and the button to stop are further up than where an idea or the shaving was asked for.
    val upThere = app.idea != null || app.doing == Doing.RECORDING && app.shaved > 0
    LaunchedEffect(upThere) { if (upThere) scroll.animateScrollTo(0) }
    Box(Modifier.fillMaxSize()) {
        MovingBackdrop(app.prefs.backdrop, Modifier.fillMaxSize())
        val inside = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)
        when (room) {
            Room.PHONE -> Column(inside.verticalScroll(scroll).padding(bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Header(app)
                Media(app)
                Stand(app, Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(256.dp))
                Controls(app)
                About(app)
            }
            Room.TABLETOP -> HingeSplit(vertical = false, fold.hinge, inside, first = { m ->
                Row(m.padding(bottom = 8.dp)) {
                    Column(Modifier.weight(0.7f).fillMaxHeight(), verticalArrangement = Arrangement.Center) { Header(app) }
                    Stand(app, Modifier.weight(1f).fillMaxHeight().padding(end = 16.dp, top = 8.dp))
                }
            }, second = { m -> Column(m.verticalScroll(scroll).padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { Media(app); Controls(app); About(app) } })
            else -> HingeSplit(vertical = true, fold.hinge, inside, first = { m ->
                Column(m.padding(bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Header(app)
                    Stand(app, Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp))
                    // Held sideways a phone has no height for it here.
                    if (room != Room.RAIL) GrooveCard(app, Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp))
                }
            }, second = { m -> Column(m.verticalScroll(scroll).padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { Media(app); Controls(app, groove = room == Room.RAIL); About(app) } })
        }
    }
}

/** The year, rolling like a counter, and what stood on the table then. */
@Composable
private fun Header(app: PhonographModel) {
    val m = app.medium
    val c = tintOf(m)
    val strong by animateColorAsState(c.strong, MaterialTheme.motionScheme.slowEffectsSpec(), label = "year")
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        RollingText(m.year, style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.ExtraBold), color = strong)
        Column(Modifier.weight(1f).padding(start = 16.dp)) {
            Fitting(m.label, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), modifier = Modifier.semantics { heading() })
            Fitting(m.machineName, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Everything Edison recorded on. A tap moves the recording there, even while it plays. */
@Composable
private fun Media(app: PhonographModel) {
    val list = rememberLazyListState()
    LaunchedEffect(app.medium) { list.animateScrollToItem((Medium.shown.indexOf(app.medium) - 1).coerceAtLeast(0)) }
    LazyRow(state = list, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.selectableGroup()) {
        items(Medium.shown, key = { it.id }) { m ->
            val chosen = m == app.medium
            val c = tintOf(m)
            val press = remember { MutableInteractionSource() }
            val back by animateColorAsState(if (chosen) c.strong else c.container, MaterialTheme.motionScheme.defaultEffectsSpec(), label = "medium")
            Column(
                Modifier.width(100.dp).pressScale(press).clip(corner(24.dp)).background(back)
                    .selectable(chosen, press, androidx.compose.foundation.LocalIndication.current, enabled = app.doing != Doing.RECORDING, role = Role.RadioButton) { app.pick(m) }
                    .padding(vertical = 10.dp, horizontal = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                MediumBadge(m, if (chosen) c.container else MaterialTheme.colorScheme.surfaceContainerLowest, size = 42.dp, active = chosen)
                val ink = if (chosen) c.onStrong else c.onContainer
                Fitting(m.label, Modifier.padding(top = 6.dp), MaterialTheme.typography.labelLarge, ink)
                Fitting(m.year, style = MaterialTheme.typography.labelMedium, color = ink)
            }
        }
    }
}

/** The machine on its card. A finger that draws circles on it turns the drum, either way and at its own speed. */
@Composable
private fun Stand(app: PhonographModel, modifier: Modifier) {
    val m = app.medium
    val c = tintOf(m)
    var turns by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(app.doing) {
        if (app.doing == Doing.NOTHING) return@LaunchedEffect
        var last = 0L
        while (true) withFrameNanos { now ->
            if (last != 0L) turns += (app.speed * app.medium.shownTurns * (now - last) / 1e9).toFloat()
            last = now
        }
    }
    val state = when (app.doing) { Doing.NOTHING -> "Standing still"; Doing.RECORDING -> "Recording"; Doing.PLAYING -> "Playing" }
    // By hand the foil machine starts too; with the others a swipe over the page must not set them off.
    val turnable = app.doing == Doing.PLAYING || app.doing == Doing.NOTHING && m.machine == Machine.TINFOIL && app.current != null
    val hint = when {
        app.doing == Doing.RECORDING -> "Speak up, and close to the phone"
        turnable && m.machine == Machine.TINFOIL -> "Draw circles here to turn the crank"
        turnable -> "Draw circles here to turn it by hand"
        else -> null
    }
    val ground by animateColorAsState(c.container, MaterialTheme.motionScheme.defaultEffectsSpec(), label = "stand")
    val moving = decorativeMotion()
    val slide = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
    Surface(modifier, shape = corner(32.dp), color = ground.copy(alpha = 0.72f)) {
        Box {
            // The next machine comes in from the side on which its medium stands in the row above.
            AnimatedContent(
                m, Modifier.fillMaxSize().cranking(turnable, app).semantics {
                    contentDescription = "${m.machineName}, ${m.year}"
                    stateDescription = state
                },
                transitionSpec = {
                    val side = if (Medium.shown.indexOf(targetState) > Medium.shown.indexOf(initialState)) 1 else -1
                    if (moving) (slideInHorizontally(slide) { side * it } + fadeIn()) togetherWith (slideOutHorizontally(slide) { -side * it } + fadeOut()) else fadeIn() togetherWith fadeOut()
                },
                label = "machine",
            ) { shown -> MachineDrawing(
                shown, tintOf(shown), { turns }, { if (app.length > 0) (app.place / if (app.doing == Doing.RECORDING) m.seconds.toDouble() else app.length).toFloat() else 0f }, { app.level }, app.doing == Doing.RECORDING,
                Modifier.fillMaxSize().padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 30.dp),
                slip = { slipParts(app) }, shaved = { app.shaved },
            ) }
            if (hint != null) Text(hint, Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp, start = 12.dp, end = 12.dp), style = MaterialTheme.typography.labelMedium, color = c.onContainer, textAlign = TextAlign.Center)
        }
    }
}

/** The marks of the slip as parts of the length that is shown. */
private fun slipParts(app: PhonographModel): List<Pair<Float, Tab>> {
    val whole = if (app.doing == Doing.RECORDING) app.medium.seconds.toDouble() else app.length
    return if (whole > 0) app.slip.map { (it.at / whole).toFloat() to it.tab } else emptyList()
}

/** The Voicewriter's two tabs, and what they have marked for the typist. A tap on a mark goes there. */
@Composable
private fun IndexSlip(app: PhonographModel, c: Tint) {
    val scheme = MaterialTheme.colorScheme
    Surface(shape = corner(28.dp), color = scheme.surfaceContainer) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.heightIn(min = 40.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Index slip", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                AnimatedVisibility(app.slip.isNotEmpty()) { TextButton(app::clearSlip) { Text("New slip") } }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (tab in Tab.entries) FilledTonalButton(
                    { app.mark(tab) }, Modifier.weight(1f), enabled = app.current != null || app.doing == Doing.RECORDING,
                    colors = if (tab == Tab.LENGTH) ButtonDefaults.filledTonalButtonColors(c.strong, c.onStrong) else ButtonDefaults.filledTonalButtonColors(c.container, c.onContainer),
                ) { Text("${tab.letter}  ${tab.label}", maxLines = 1, overflow = TextOverflow.Ellipsis) }
            }
            if (app.slip.isEmpty()) Text("While you dictate or listen, press L where a letter ends and C where the typist has something to correct.", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
            else FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (m in app.slip) AssistChip({ app.seek((m.at / app.length).toFloat()) }, { Text("${m.tab.letter} ${clock(m.at)}") }, Modifier.semantics { contentDescription = "${m.tab.label} at ${clock(m.at)}" }, enabled = app.doing != Doing.RECORDING)
            }
        }
    }
}

/** Turns circles drawn with a finger into the speed of the drum: one round a second is the right speed. */
@Composable
private fun Modifier.cranking(enabled: Boolean, app: PhonographModel): Modifier {
    var by by remember { mutableFloatStateOf(0f) }
    var lastMove by remember { mutableLongStateOf(0L) }
    var held by remember { mutableStateOf(false) }
    // A finger that rests on the drum holds it still, but sends no word of it.
    LaunchedEffect(held) {
        while (held) withFrameNanos {
            if (android.os.SystemClock.uptimeMillis() - lastMove > 90) by *= 0.8f
            app.crank(by)
        }
    }
    if (!enabled && !held) return this
    return pointerInput(app) {
        var last = 0L
        detectDragGestures(
            onDragStart = { held = true; by = 0f; last = 0L; lastMove = android.os.SystemClock.uptimeMillis() },
            onDragEnd = { held = false; app.crank(null) },
            onDragCancel = { held = false; app.crank(null) },
        ) { change, _ ->
            change.consume()
            val middle = Offset(size.width / 2f, size.height / 2f)
            val a = change.previousPosition - middle
            val b = change.position - middle
            // Close to the middle a tiny move is a large turn.
            if (last != 0L && a.getDistance() > size.height / 12f) {
                var angle = atan2(b.y, b.x) - atan2(a.y, a.x)
                if (angle > PI) angle -= 2 * PI.toFloat()
                if (angle < -PI) angle += 2 * PI.toFloat()
                val seconds = ((change.uptimeMillis - last) / 1000f).coerceAtLeast(0.004f)
                by += (angle / (2 * PI.toFloat()) / seconds - by) * 0.3f
            }
            last = change.uptimeMillis
            lastMove = last
        }
    }
}

/** The groove and how far it has run. The hills of another recording rise out of a flat groove. */
@Composable
private fun GrooveCard(app: PhonographModel, modifier: Modifier = Modifier) {
    val c = tintOf(app.medium)
    val scheme = MaterialTheme.colorScheme
    val recording = app.doing == Doing.RECORDING
    val moving = decorativeMotion()
    val rise = remember(app.current?.id) { Animatable(if (moving) 0f else 1f) }
    val spring = MaterialTheme.motionScheme.slowSpatialSpec<Float>()
    LaunchedEffect(rise) { rise.animateTo(1f, spring) }
    Surface(modifier, shape = corner(28.dp), color = scheme.surfaceContainer) {
        Column {
            GrooveDrawing(app.medium, c.strong, { app.groove }, { app.place }, Modifier.fillMaxWidth().height(76.dp).clipToBounds(), rise = { if (recording) 1f else rise.value })
            Row(Modifier.padding(start = 18.dp, end = 18.dp, top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (recording) "Recording…" else app.current?.name ?: "Nothing on the machine",
                    Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "${clock(app.place)} / ${clock(if (recording) app.medium.seconds.toDouble() else app.length)}",
                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"), color = scheme.onSurfaceVariant,
                )
            }
            val whole = if (recording) app.medium.seconds.toDouble() else app.length
            Slider(
                if (whole > 0) (app.place / whole).toFloat().coerceIn(0f, 1f) else 0f, app::seek, enabled = !recording && app.current != null,
                colors = SliderDefaults.colors(thumbColor = c.strong, activeTrackColor = c.strong, inactiveTrackColor = c.container, disabledActiveTrackColor = scheme.error, disabledThumbColor = scheme.error),
                modifier = Modifier.padding(horizontal = 18.dp).semantics { contentDescription = "Place in the groove" },
            )
        }
    }
}

/** The buttons and what they are set to, with the [groove] above them where it has no place of its own. */
@Composable
private fun Controls(app: PhonographModel, groove: Boolean = true) {
    val c = tintOf(app.medium)
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        AnimatedVisibility(app.idea != null) { app.idea?.let { Prompt(it, app::forgetIdea) } }
        if (groove) GrooveCard(app)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.Bottom) {
            Backwards(app, c)
            RecordButton(app)
            PlayButton(app, c)
        }
        AnimatedVisibility(app.doing == Doing.PLAYING) { ThenAndNow(app, c) }
        AnimatedVisibility(app.medium.machine == Machine.VOICEWRITER) { IndexSlip(app, c) }
        Governor(app, c)
    }
}

/** Takes the medium away as long as a finger rests on it. TalkBack turns it on and off instead. */
@Composable
private fun ThenAndNow(app: PhonographModel, c: Tint) {
    val on = app.clean
    val back by animateColorAsState(if (on) c.strong else c.container, MaterialTheme.motionScheme.fastEffectsSpec(), label = "clean")
    val ink = if (on) c.onStrong else c.onContainer
    Row(
        Modifier.fillMaxWidth().clip(corner(28.dp)).background(back).heightIn(min = 56.dp)
            .pointerInput(app) { detectTapGestures(onPress = { app.compare(true); try { tryAwaitRelease() } finally { app.compare(false) } }) }
            .semantics(mergeDescendants = true) { role = Role.Switch; stateDescription = if (on) "On" else "Off"; onClick("Switch") { app.compare(!app.clean); true } }
            .padding(horizontal = 18.dp),
        Arrangement.Center, Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Hearing, null, Modifier.size(20.dp), tint = ink)
        Text(if (on) "This is the clean recording" else "Hold to hear it without the ${app.medium.label}", Modifier.padding(start = 10.dp), style = MaterialTheme.typography.titleSmall, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** What to say, while one of Edison's ideas is tried. */
@Composable
private fun Prompt(idea: Idea, onClose: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(shape = corner(24.dp), color = scheme.tertiaryContainer) {
        Row(Modifier.padding(start = 16.dp, top = 6.dp, bottom = 12.dp), verticalAlignment = Alignment.Top) {
            Icon(Icons.Rounded.Lightbulb, null, Modifier.padding(top = 10.dp).size(20.dp), tint = scheme.onTertiaryContainer)
            Column(Modifier.weight(1f).padding(start = 12.dp, top = 8.dp)) {
                Text("Idea ${idea.number}: ${idea.title}", style = MaterialTheme.typography.labelLarge, color = scheme.onTertiaryContainer)
                Text("Say: “${idea.prompt}”", style = MaterialTheme.typography.bodyLarge, color = scheme.onTertiaryContainer)
            }
            IconButton(onClose) { Icon(Icons.Rounded.Close, "Close", tint = scheme.onTertiaryContainer) }
        }
    }
}

@Composable
private fun RoundButton(label: String, caption: String, icon: ImageVector, size: Dp, container: Color, content: Color, shape: androidx.compose.ui.graphics.Shape, enabled: Boolean = true, state: String? = null, loud: () -> Float = { 0f }, onClick: () -> Unit) {
    val press = remember { MutableInteractionSource() }
    val scheme = MaterialTheme.colorScheme
    val back by animateColorAsState(if (enabled) container else scheme.surfaceContainerHigh, MaterialTheme.motionScheme.defaultEffectsSpec(), label = "button")
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(contentAlignment = Alignment.Center) {
            // It swells with the voice, behind the button.
            Box(Modifier.size(size).graphicsLayer { scaleX = 1 + 0.4f * loud(); scaleY = scaleX; alpha = if (loud() > 0f) 0.3f else 0f }.background(back, shape))
            Box(
                Modifier.size(size).pressScale(press, 0.9f).background(back, shape).clip(shape)
                    .clickable(press, androidx.compose.foundation.LocalIndication.current, enabled = enabled, role = Role.Button, onClick = onClick)
                    .semantics { contentDescription = label; if (state != null) stateDescription = state },
                contentAlignment = Alignment.Center,
            ) { PopIcon(icon, null, Modifier.size(size * 0.44f), tint = if (enabled) content else scheme.onSurfaceVariant.copy(alpha = 0.5f)) }
        }
        // The button itself says its name to TalkBack.
        Text(caption, Modifier.clearAndSetSemantics {}, style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant, maxLines = 1)
    }
}

/** Begins a recording, or what else needs the microphone to [go], after asking for it if need be. */
@Composable
internal fun rememberRecord(app: PhonographModel, go: () -> Unit = app::record): () -> Unit {
    val context = LocalContext.current
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { given ->
        if (given) go() else app.tell("Recording needs the microphone. You can allow it in Android's settings for this app.")
    }
    return {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) go()
        else ask.launch(Manifest.permission.RECORD_AUDIO)
    }
}

@Composable
private fun RecordButton(app: PhonographModel) {
    val scheme = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current
    val record = rememberRecord(app)
    val on = app.doing == Doing.RECORDING
    val loud = animateFloatAsState(if (on && decorativeMotion()) app.level.coerceIn(0f, 1f) else 0f, MaterialTheme.motionScheme.fastEffectsSpec(), label = "loud")
    RoundButton(
        if (on) "Stop recording" else "Record", if (on) "Stop" else "Record", if (on) Icons.Rounded.Stop else Icons.Rounded.Mic, 92.dp,
        if (on) scheme.error else scheme.errorContainer, if (on) scheme.onError else scheme.onErrorContainer,
        rememberMorphingShape(if (on) MaterialShapes.Cookie4Sided else MaterialShapes.Cookie9Sided, turn = if (on) 90f else 40f), loud = { loud.value },
    ) {
        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
        if (on) app.stop() else record()
    }
}

@Composable
private fun PlayButton(app: PhonographModel, c: Tint) {
    val on = app.doing == Doing.PLAYING
    RoundButton(
        if (on) "Pause" else "Play", if (on) "Pause" else "Play", if (on) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, 72.dp, c.strong, c.onStrong,
        rememberMorphingShape(if (on) MaterialShapes.Cookie12Sided else MaterialShapes.Circle), enabled = app.current != null && app.doing != Doing.RECORDING, onClick = app::togglePlay,
    )
}

@Composable
private fun Backwards(app: PhonographModel, c: Tint) {
    val on = app.backwards
    RoundButton(
        "Backwards", "Backwards", Icons.Rounded.FastRewind, 72.dp, if (on) c.strong else c.container, if (on) c.onStrong else c.onContainer,
        rememberMorphingShape(if (on) MaterialShapes.Clover4Leaf else MaterialShapes.Circle), enabled = app.doing != Doing.RECORDING, state = if (on) "On" else "Off", onClick = app::turnRound,
    )
}

/** The speed the motor keeps, or the steady hand at the crank. */
@Composable
private fun Governor(app: PhonographModel, c: Tint) {
    val scheme = MaterialTheme.colorScheme
    Surface(shape = corner(28.dp), color = scheme.surfaceContainer) {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 10.dp)) {
            Row(Modifier.heightIn(min = 40.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Speed, null, Modifier.size(20.dp), tint = c.strong)
                Text("Speed", Modifier.padding(start = 10.dp).weight(1f), style = MaterialTheme.typography.titleSmall)
                AnimatedVisibility(app.governor != 1f) { TextButton({ app.govern(1f) }) { Text("Reset") } }
                RollingText("${(app.governor * 100).roundToInt()}%", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = c.strong)
            }
            Slider(
                app.governor, { v -> app.govern(if (abs(v - 1) < 0.04f) 1f else (v * 20).roundToInt() / 20f) }, valueRange = 0.4f..2f,
                colors = SliderDefaults.colors(thumbColor = c.strong, activeTrackColor = c.strong, inactiveTrackColor = c.container),
                modifier = Modifier.semantics { contentDescription = "Speed" },
            )
        }
    }
}

/** What the medium was, in numbers and in words, and how worn this copy is. */
@Composable
private fun About(app: PhonographModel) {
    val m = app.medium
    val c = tintOf(m)
    val scheme = MaterialTheme.colorScheme
    val facts = listOfNotNull(
        Fact(Icons.Rounded.Speed, "Speed", m.rpm?.let { "$it turns a minute" } ?: if (m.machine == Machine.TINFOIL) "As fast as you crank" else null),
        Fact(Icons.Rounded.FormatListNumbered, "Grooves", m.groovesPerInch?.let { "$it to the inch" }),
        Fact(Icons.Rounded.Timer, "Playing time", m.playing),
        Fact(Icons.Rounded.Repeat, "Lasted", m.lifeText),
    ).filter { it.text != null }
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        val plays = app.current?.playsOn(m) ?: 0
        if (app.prefs.wear && app.current != null) Surface(shape = corner(28.dp), color = scheme.surfaceContainer) {
            Row(Modifier.padding(start = 18.dp, end = 8.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(if (plays == 0) "Freshly cut" else if (plays >= m.life) "Worn out after $plays ${if (plays == 1) "play" else "plays"}" else "Worn by $plays ${if (plays == 1) "play" else "plays"}", style = MaterialTheme.typography.titleSmall)
                    LinearWavyProgressIndicator({ (plays.toFloat() / m.life).coerceIn(0f, 1f) }, Modifier.fillMaxWidth().padding(top = 10.dp, end = 10.dp), color = c.strong, trackColor = c.container)
                }
                TextButton(app::cutAfresh, enabled = plays > 0) { Icon(Icons.Rounded.AutoFixHigh, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Cut afresh") }
            }
        }
        if (m.soft && app.current != null) Surface(shape = corner(28.dp), color = scheme.surfaceContainer) {
            val shave = rememberRecord(app, app::shave)
            val left = Recording.MOST_SHAVES - app.shaved
            Row(Modifier.padding(start = 18.dp, end = 8.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(if (app.shaved == 0) "Never shaved" else if (app.shaved == 1) "Shaved once" else "Shaved ${app.shaved} times", style = MaterialTheme.typography.titleSmall)
                    Text(if (left <= 0) "The wax is too thin for another time" else "Smooth the wax and record on it again", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                }
                TextButton(shave, enabled = left > 0 && app.doing != Doing.RECORDING) { Icon(Icons.Rounded.Mic, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Shave") }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            val rows = facts.chunked(2)
            rows.forEachIndexed { r, row ->
                Row(Modifier.fillMaxWidth().height(androidx.compose.foundation.layout.IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    row.forEachIndexed { i, f ->
                        Surface(Modifier.weight(1f).fillMaxHeight(), shape = blockShape(r, rows.size + 1, i, row.size), color = c.container) {
                            Column(Modifier.padding(14.dp)) {
                                Icon(f.icon, null, Modifier.size(20.dp), tint = c.strong)
                                Text(f.name, Modifier.padding(top = 6.dp), style = MaterialTheme.typography.labelMedium, color = c.onContainer)
                                Text(f.text!!, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = c.onContainer)
                            }
                        }
                    }
                }
            }
            Surface(Modifier.fillMaxWidth(), shape = blockShape(rows.size, rows.size + 1, 0, 1), color = c.container) {
                Text(m.about, Modifier.padding(16.dp), style = MaterialTheme.typography.bodyLarge, color = c.onContainer)
            }
        }
        Text("Here it records for up to ${PhonographModel.lengthOf(m.seconds)}. The sound is a model made by ear.", Modifier.padding(horizontal = 8.dp), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
    }
}

private class Fact(val icon: ImageVector, val name: String, val text: String?)
