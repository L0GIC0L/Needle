package com.l0gic0l.phonograph.ui.history

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.BusinessCenter
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.l0gic0l.phonograph.core.Medium
import com.l0gic0l.phonograph.data.Chapter
import com.l0gic0l.phonograph.data.Moment
import com.l0gic0l.phonograph.data.history
import com.l0gic0l.phonograph.ui.components.PageScaffold
import com.l0gic0l.phonograph.ui.components.barRoom
import com.l0gic0l.phonograph.ui.expressive.Badge
import com.l0gic0l.phonograph.ui.expressive.ShapeBadge
import com.l0gic0l.phonograph.ui.expressive.arriving
import com.l0gic0l.phonograph.ui.motion.pressScale
import com.l0gic0l.phonograph.ui.theme.corner
import com.l0gic0l.phonograph.ui.theme.tint
import kotlin.math.PI
import kotlin.math.sin

private val Chapter.icon: ImageVector
    get() = when (this) {
        Chapter.INVENTION -> Icons.Rounded.Lightbulb
        Chapter.WAX -> Icons.Rounded.Science
        Chapter.MUSIC -> Icons.Rounded.MusicNote
        Chapter.DISCS -> Icons.Rounded.Album
        Chapter.OFFICE -> Icons.Rounded.BusinessCenter
        Chapter.AFTER -> Icons.Rounded.ViewInAr
    }

private val Chapter.badge: Badge
    get() = when (this) {
        Chapter.INVENTION -> Badge.SUNNY
        Chapter.WAX -> Badge.PUFFY
        Chapter.MUSIC -> Badge.FLOWER
        Chapter.DISCS -> Badge.COOKIE
        Chapter.OFFICE -> Badge.GEM
        Chapter.AFTER -> Badge.CLOVER
    }

/** The whole story along a groove, from the summer of 1877 on. */
@Composable
fun HistoryScreen(onHear: (Medium) -> Unit) {
    var chapter by rememberSaveable { mutableStateOf<Chapter?>(null) }
    val open = rememberSaveable(saver = listSaver({ it.toList() }, { it.toMutableStateList() })) { mutableListOf<String>().toMutableStateList() }
    val shown = history.filter { chapter == null || it.chapter == chapter }
    PageScaffold("History", null, subtitle = "From tinfoil to reading by light, 1877 to 2015") { page ->
        LazyColumn(page.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp + barRoom), horizontalAlignment = Alignment.CenterHorizontally) {
            item("chapters") { Chapters(chapter) { chapter = it } }
            itemsIndexed(shown, key = { _, m -> m.title }) { i, m ->
                Entry(m, i, i == shown.lastIndex, m.title in open, Modifier.animateItem(), onToggle = { if (!open.remove(m.title)) open += m.title }, onHear = onHear)
            }
        }
    }
}

@Composable
private fun Chapters(chosen: Chapter?, onChoose: (Chapter?) -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (c in listOf(null) + Chapter.entries) {
            val on = c == chosen
            val t = tint(c?.turn ?: 0f)
            FilterChip(
                on, { onChoose(if (on) null else c) }, { Text(c?.label ?: "All") },
                leadingIcon = if (on || c != null) ({ Icon(if (on || c == null) Icons.Rounded.Check else c.icon, null, Modifier.size(18.dp)) }) else null,
                shape = corner(16.dp), border = null,
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = t.container, labelColor = t.onContainer, iconColor = t.onContainer,
                    selectedContainerColor = t.strong, selectedLabelColor = t.onStrong, selectedLeadingIconColor = t.onStrong,
                ),
            )
        }
    }
}

/** One moment on the line. The line is a groove: it trembles where something was going on. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Entry(m: Moment, index: Int, last: Boolean, open: Boolean, modifier: Modifier, onToggle: () -> Unit, onHear: (Medium) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val c = tint(m.chapter.turn)
    val links = LocalUriHandler.current
    val press = remember { MutableInteractionSource() }
    val line = scheme.outlineVariant
    val card by animateColorAsState(if (open) c.container else scheme.surfaceContainer, MaterialTheme.motionScheme.defaultEffectsSpec(), label = "card")
    val ink = if (open) c.onContainer else scheme.onSurface
    Row(
        modifier.widthIn(max = 720.dp).fillMaxWidth().padding(horizontal = 16.dp).arriving(index).drawBehind {
            val x = 24.dp.toPx()
            val end = if (last) 44.dp.toPx() else size.height
            val path = Path().apply {
                moveTo(x, if (index == 0) 20.dp.toPx() else 0f)
                var y = if (index == 0) 20.dp.toPx() else 0f
                while (y < end) {
                    y = (y + 3f).coerceAtMost(end)
                    // Still at both ends of each entry, so that the pieces join.
                    lineTo(x + 5.dp.toPx() * sin(y / 9.dp.toPx() * 2) * sin(PI.toFloat() * y / size.height), y)
                }
            }
            drawPath(path, line, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round))
        },
    ) {
        ShapeBadge(m.chapter.icon, m.chapter.badge, c.strong, c.onStrong, Modifier.padding(top = 20.dp), active = open)
        Box(Modifier.weight(1f).padding(start = 12.dp, top = 6.dp, bottom = 6.dp)) {
            Surface(
                Modifier.fillMaxWidth().pressScale(press, 0.98f), shape = corner(24.dp), color = card, contentColor = ink,
            ) {
                Column(Modifier.clickable(press, androidx.compose.foundation.LocalIndication.current, role = Role.Button, onClick = onToggle).semantics { stateDescription = if (open) "Open" else "Closed" }.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(m.date, Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = if (open) c.onContainer else c.strong)
                        val turn by animateFloatAsState(if (open) 180f else 0f, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "arrow")
                        Icon(Icons.Rounded.ExpandMore, null, Modifier.size(20.dp).rotate(turn))
                    }
                    Text(m.title, Modifier.padding(top = 2.dp), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(m.line, Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodyMedium, color = if (open) c.onContainer else scheme.onSurfaceVariant)
                    AnimatedVisibility(open) {
                        Column {
                            Text(m.story, Modifier.padding(top = 12.dp), style = MaterialTheme.typography.bodyLarge)
                            FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (m.medium != null) FilledTonalButton({ onHear(m.medium) }, colors = ButtonDefaults.filledTonalButtonColors(c.strong, c.onStrong)) {
                                    Icon(Icons.Rounded.PlayArrow, null, Modifier.size(18.dp))
                                    Text("Go to ${m.medium.label}", Modifier.padding(start = 6.dp))
                                }
                                TextButton({ runCatching { links.openUri(m.source.url) } }, colors = ButtonDefaults.textButtonColors(contentColor = c.onContainer)) {
                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, Modifier.size(16.dp))
                                    Text(m.source.label, Modifier.padding(start = 6.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
