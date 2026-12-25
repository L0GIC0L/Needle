package com.l0gic0l.phonograph.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.l0gic0l.phonograph.core.Machine
import com.l0gic0l.phonograph.core.Medium
import com.l0gic0l.phonograph.ui.expressive.Badge
import com.l0gic0l.phonograph.ui.expressive.rememberMorphingShape
import com.l0gic0l.phonograph.ui.expressive.preferred
import com.l0gic0l.phonograph.ui.studio.surface
import com.l0gic0l.phonograph.ui.theme.Tint
import com.l0gic0l.phonograph.ui.theme.tint

/** The turn round the color wheel that gives each medium a color of its own. */
val Medium.turn: Float
    get() = when (this) {
        Medium.TINFOIL -> 0f
        Medium.BROWN_WAX -> -32f
        Medium.GOLD_MOULDED -> 32f
        Medium.BLUE_AMBEROL -> -150f
        Medium.DIAMOND_DISC -> 110f
        Medium.LONG_PLAY -> 74f
        Medium.EDIPHONE -> -90f
        Medium.VOICEWRITER -> 150f
    }

@Composable
fun tintOf(medium: Medium): Tint = tint(medium.turn)

private val Medium.badge: Badge
    get() = when (this) {
        Medium.TINFOIL -> Badge.SUNNY
        Medium.BROWN_WAX -> Badge.PUFFY
        Medium.GOLD_MOULDED -> Badge.GEM
        Medium.BLUE_AMBEROL -> Badge.CLOVER
        Medium.DIAMOND_DISC -> Badge.COOKIE
        Medium.LONG_PLAY -> Badge.FLOWER
        Medium.EDIPHONE -> Badge.SQUARE
        Medium.VOICEWRITER -> Badge.CIRCLE
    }

/** A little cylinder or disc in its real color, on one of Material's shapes, which changes while it is [active]. */
@Composable
fun MediumBadge(medium: Medium, container: Color, modifier: Modifier = Modifier, size: Dp = 48.dp, active: Boolean = false) {
    val b = medium.badge.preferred()
    val shape = rememberMorphingShape(if (active) b.active else b.rest, turn = if (b == Badge.SQUARE) 0f else 60f)
    Box(modifier.size(size).background(container, shape), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size * 0.5f)) {
            val color = medium.surface
            val w = this.size.width
            if (medium.machine == Machine.DISC || medium.machine == Machine.VOICEWRITER) {
                drawCircle(color)
                drawCircle(Color.White.copy(alpha = 0.35f), w * 0.36f, style = Stroke(w * 0.03f))
                drawCircle(Color.White.copy(alpha = 0.85f), w * 0.16f)
                drawCircle(color, w * 0.04f)
            } else {
                val r = CornerRadius(w * 0.1f)
                val top = Offset(0f, w * 0.18f)
                val body = Size(w, w * 0.64f)
                drawRoundRect(Brush.verticalGradient(listOf(lerp(color, Color.White, 0.55f), color, lerp(color, Color.Black, 0.4f)), top.y, top.y + body.height), top, body, r)
                for (i in 1..5) drawLine(Color.White.copy(alpha = 0.3f), Offset(w * i / 6, top.y), Offset(w * i / 6, top.y + body.height), w * 0.025f)
            }
        }
    }
}
