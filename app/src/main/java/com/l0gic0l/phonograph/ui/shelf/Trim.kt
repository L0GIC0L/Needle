package com.l0gic0l.phonograph.ui.shelf

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.l0gic0l.phonograph.core.Medium
import com.l0gic0l.phonograph.core.outline
import com.l0gic0l.phonograph.core.soundIn
import com.l0gic0l.phonograph.data.Recording
import com.l0gic0l.phonograph.ui.Doing
import com.l0gic0l.phonograph.ui.PhonographModel
import com.l0gic0l.phonograph.ui.components.tintOf
import java.util.Locale
import kotlin.math.roundToInt

/** Cuts something off either end of [r]. The silence is marked already, as that is what most people want gone. */
@Composable
internal fun Trim(app: PhonographModel, r: Recording, onClose: () -> Unit) {
    val hills by produceState<FloatArray?>(null, r.id) { value = app.hillsOf(r) ?: return@produceState onClose() }
    val all = hills ?: return
    val whole = r.seconds.toFloat()
    val found = remember(all) { soundIn(all).let { (a, b) -> a.toFloat().coerceAtMost(whole)..b.toFloat().coerceAtMost(whole) } }
    var kept by remember(all) { mutableStateOf(found) }
    val bars = remember(all) { outline(all, 64) }
    val playing = app.doing == Doing.PLAYING
    fun close() { if (playing) app.stop(); onClose() }
    AlertDialog(
        onDismissRequest = ::close,
        title = { Text("Trim") },
        text = { Handles(app, r, bars, found, kept) { kept = it } },
        confirmButton = { TextButton({ app.trim(r, kept.start.toDouble(), kept.endInclusive.toDouble()); onClose() }, enabled = kept != 0f..whole) { Text("Trim") } },
        dismissButton = { TextButton(::close) { Text("Cancel") } },
    )
}

/** The whole recording, what of it is [kept], and a way to hear that. Apart from its dialog, which never comes to rest in the screen tests. */
@Composable
internal fun Handles(app: PhonographModel, r: Recording, bars: List<Int>, found: ClosedFloatingPointRange<Float>, kept: ClosedFloatingPointRange<Float>, onKeep: (ClosedFloatingPointRange<Float>) -> Unit) {
    val c = tintOf(Medium.of(r.medium))
    val whole = r.seconds.toFloat()
    val playing = app.doing == Doing.PLAYING
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(Modifier.fillMaxWidth().height(72.dp).padding(horizontal = 8.dp)) {
            val step = size.width / bars.size
            bars.forEachIndexed { i, b ->
                val h = (b / 100f * size.height).coerceAtLeast(step * 0.5f) - step * 0.5f
                val x = (i + 0.5f) * step
                val inside = (i + 0.5f) / bars.size * whole in kept
                drawLine(if (inside) c.strong else c.strong.copy(alpha = 0.25f), Offset(x, (size.height - h) / 2), Offset(x, (size.height + h) / 2), step * 0.5f, StrokeCap.Round)
            }
        }
        RangeSlider(
            kept, { if (it.endInclusive - it.start >= SHORTEST) onKeep(it) }, valueRange = 0f..whole,
            colors = SliderDefaults.colors(thumbColor = c.strong, activeTrackColor = c.strong, inactiveTrackColor = c.container),
            modifier = Modifier.semantics { contentDescription = "What to keep" },
        )
        Text("From ${exact(kept.start)} to ${exact(kept.endInclusive)}, ${exact(kept.endInclusive - kept.start)} in all", style = MaterialTheme.typography.bodyMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton({ if (playing) app.stop() else app.listen(r, kept.start.toDouble(), kept.endInclusive.toDouble()) }) { Text(if (playing) "Stop" else "Listen") }
            if (kept != 0f..whole) TextButton({ onKeep(0f..whole) }) { Text("Keep all") } else if (found != 0f..whole) TextButton({ onKeep(found) }) { Text("Cut the silence") }
        }
    }
}

private const val SHORTEST = 0.5f

/** "1:05.3" */
private fun exact(seconds: Float) = (seconds * 10).roundToInt().let { String.format(Locale.ROOT, "%d:%02d.%d", it / 600, it / 10 % 60, it % 10) }
