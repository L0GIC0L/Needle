package com.l0gic0l.phonograph.ui.ideas

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.l0gic0l.phonograph.data.Idea
import com.l0gic0l.phonograph.data.ideas
import com.l0gic0l.phonograph.ui.components.PageScaffold
import com.l0gic0l.phonograph.ui.components.barRoom
import com.l0gic0l.phonograph.ui.components.tintOf
import com.l0gic0l.phonograph.ui.expressive.Badge
import com.l0gic0l.phonograph.ui.expressive.arriving
import com.l0gic0l.phonograph.ui.expressive.preferred
import com.l0gic0l.phonograph.ui.expressive.rememberMorphingShape
import com.l0gic0l.phonograph.ui.theme.corner

private val badges = listOf(Badge.COOKIE, Badge.CLOVER, Badge.SUNNY, Badge.GEM, Badge.FLOWER, Badge.PUFFY)

/** What Edison thought it would be good for, a year after the first word. Each idea can be tried. */
@Composable
fun IdeasScreen(onTry: (Idea) -> Unit) {
    PageScaffold("Edison's ten ideas", null, subtitle = "What he said in 1878 a talking machine was for") { page ->
        LazyVerticalStaggeredGrid(
            StaggeredGridCells.Adaptive(320.dp), page.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp + barRoom),
            verticalItemSpacing = 10.dp, horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            itemsIndexed(ideas, key = { _, i -> i.number }) { n, idea -> Card(idea, n, onTry) }
            item(span = StaggeredGridItemSpan.FullLine) {
                Text(
                    "After “The Phonograph and its Future”, North American Review, 1878, in his order.",
                    Modifier.padding(8.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun Card(idea: Idea, index: Int, onTry: (Idea) -> Unit) {
    val c = tintOf(idea.medium)
    val scheme = MaterialTheme.colorScheme
    Surface(Modifier.fillMaxWidth().arriving(index), shape = corner(28.dp), color = scheme.surfaceContainer) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(52.dp).background(c.strong, rememberMorphingShape(badges[index % badges.size].preferred().rest)), contentAlignment = Alignment.Center) {
                    Text("${idea.number}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = c.onStrong)
                }
                Text(idea.title, Modifier.padding(start = 14.dp).semantics { heading() }, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            Part("1878", idea.then)
            Part("Since then", idea.now)
            Button({ onTry(idea) }, Modifier.padding(top = 12.dp), colors = ButtonDefaults.buttonColors(c.container, c.onContainer)) {
                Icon(Icons.Rounded.Mic, null, Modifier.size(18.dp))
                Text("Try it on ${idea.medium.label}", Modifier.padding(start = 8.dp))
            }
        }
    }
}

@Composable
private fun Part(name: String, text: String) {
    Text(name, Modifier.padding(top = 12.dp), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
    Text(text, style = MaterialTheme.typography.bodyLarge)
}
