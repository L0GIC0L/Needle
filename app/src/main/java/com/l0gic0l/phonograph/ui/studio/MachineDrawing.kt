@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.l0gic0l.phonograph.ui.studio

import androidx.compose.foundation.Canvas
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.graphics.shapes.Morph
import com.l0gic0l.phonograph.core.Machine
import com.l0gic0l.phonograph.core.Medium
import com.l0gic0l.phonograph.data.Tab
import com.l0gic0l.phonograph.ui.expressive.morphPath
import com.l0gic0l.phonograph.ui.theme.Tint
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** The real color of what was recorded on. */
val Medium.surface: Color
    get() = when (this) {
        Medium.TINFOIL -> Color(0xFFB9C0C6)
        Medium.BROWN_WAX -> Color(0xFF8A5A34)
        Medium.GOLD_MOULDED -> Color(0xFF2B2726)
        Medium.BLUE_AMBEROL -> Color(0xFF2457B8)
        Medium.DIAMOND_DISC -> Color(0xFF1E1B1C)
        Medium.LONG_PLAY -> Color(0xFF26201D)
        Medium.EDIPHONE -> Color(0xFF5E3B28)
        Medium.VOICEWRITER -> Color(0xFFB5152B)
    }

/** The colors of a machine: the horn takes the theme's strong color and the wood leans towards it. */
class Ink internal constructor(val wood: Color, val woodDark: Color, val horn: Color, val hornDark: Color, val metal: Color, val metalDark: Color, val wave: Color)

/** The colors of a machine in the colors of [tint]. */
@Composable
internal fun rememberInk(tint: Tint): Ink = remember(tint) {
    val wood = lerp(Color(0xFF8C5A2E), tint.strong, 0.18f)
    Ink(wood, lerp(wood, Color.Black, 0.35f), tint.strong, lerp(tint.strong, Color.Black, 0.4f), Color(0xFFD9B26A), Color(0xFF8E6A2C), tint.strong)
}

/** Turns in a second as they are shown. The fast ones have half the speed: at the real one the eye sees only a blur. */
internal val Medium.shownTurns: Double get() = turnsPerSecond.let { if (it > 0.5) it / 2 else it }

private const val W = 320f
private const val H = 240f

/**
 * The machine for [medium]. [turns] is how often the drum has gone round, [along] how far the needle is, 0 to 1, and
 * [level] how loud it is. Waves leave the horn, or go into it while [hearing]. The [slip] has
 * marks at parts of the whole. All are read only while drawing.
 */
@Composable
fun MachineDrawing(medium: Medium, tint: Tint, turns: () -> Float, along: () -> Float, level: () -> Float, hearing: Boolean, modifier: Modifier = Modifier, slip: () -> List<Pair<Float, Tab>> = { emptyList() }, shaved: () -> Int = { 0 }) {
    val ink = rememberInk(tint)
    val letters = rememberTextMeasurer()
    Canvas(modifier) { machine(medium, tint, ink, letters, turns(), along(), level(), hearing, slip(), shaved()) }
}

private val LABEL by lazy { Morph(MaterialShapes.Cookie9Sided, MaterialShapes.Cookie9Sided) }

/** The machine as large as fits, in the middle. */
internal fun DrawScope.machine(medium: Medium, tint: Tint, ink: Ink, letters: TextMeasurer, turns: Float, along: Float, level: Float, hearing: Boolean, slip: List<Pair<Float, Tab>> = emptyList(), shaved: Int = 0) {
    val k = minOf(size.width / W, size.height / H)
    translate((size.width - W * k) / 2, (size.height - H * k) / 2) {
        scale(k, k, Offset.Zero) {
            val a = along.coerceIn(0f, 1f)
            val l = level.coerceIn(0f, 1f)
            when (medium.machine) {
                Machine.TINFOIL -> tinfoil(ink, medium, turns, a, l, hearing)
                Machine.VOICEWRITER -> voicewriter(ink, tint, letters, turns, a, l, hearing, slip)
                Machine.DISC -> disc(ink, medium, tint, LABEL, turns, a, l, hearing)
                else -> cylinder(ink, medium, turns, a, l, hearing, if (medium.soft) shaved else 0)
            }
        }
    }
}

private fun DrawScope.box(color: Color, x: Float, y: Float, w: Float, h: Float, r: Float = 4f) = drawRoundRect(color, Offset(x, y), Size(w, h), CornerRadius(r))

/** A shadow on the table. */
private fun DrawScope.shadow(x: Float, y: Float, w: Float) = drawOval(Color.Black.copy(alpha = 0.14f), Offset(x, y - 6), Size(w, 12f))

/** A drum lying on its side. Its ridges come up over the top and go down behind it as it [turns]; left of [cut] it is engraved. */
private fun DrawScope.drum(x: Float, cy: Float, w: Float, r: Float, color: Color, turns: Float, cut: Float) {
    val light = lerp(color, Color.White, 0.42f)
    val dark = lerp(color, Color.Black, 0.45f)
    val outline = Path().apply { addRoundRect(androidx.compose.ui.geometry.RoundRect(Rect(x, cy - r, x + w, cy + r), CornerRadius(5f))) }
    drawPath(outline, Brush.verticalGradient(0f to dark, 0.28f to light, 0.55f to color, 1f to dark, startY = cy - r, endY = cy + r))
    clipPath(outline) {
        for (n in 0 until 8) {
            val angle = 2 * PI.toFloat() * (turns + n / 8f)
            val front = cos(angle)
            if (front > 0) drawLine(Color.White.copy(alpha = 0.28f * front), Offset(x, cy - r * sin(angle)), Offset(x + w, cy - r * sin(angle)), 1.6f * front + 0.3f)
        }
        var g = x + 4
        while (g < x + w - 2) {
            drawLine(Color.Black.copy(alpha = if (g < cut) 0.42f else 0.10f), Offset(g, cy - r), Offset(g + 1.2f, cy + r), if (g < cut) 1.1f else 0.8f)
            g += 3.6f
        }
    }
}

/** A crank seen from the side, so that its circle is a narrow oval. */
private fun DrawScope.crank(ink: Ink, x: Float, y: Float, reach: Float, turns: Float) {
    val angle = 2 * PI.toFloat() * turns
    val end = Offset(x + 9 + 7 * cos(angle), y - reach * sin(angle))
    drawLine(ink.metalDark, Offset(x, y), end, 6f, StrokeCap.Round)
    drawLine(ink.metal, Offset(x, y), end, 3f, StrokeCap.Round)
    drawCircle(ink.metalDark, 5.5f, Offset(x, y))
    drawLine(ink.woodDark, end, end + Offset(15f, 0f), 9f, StrokeCap.Round)
    drawLine(ink.wood, end + Offset(1f, -1.5f), end + Offset(14f, -1.5f), 4f, StrokeCap.Round)
}

/** Arcs that travel out of [from], or into it. */
private fun DrawScope.waves(color: Color, from: Offset, facing: Float, reach: Float, turns: Float, level: Float, inward: Boolean) {
    if (level < 0.015f) return
    val strength = (0.25f + level * 1.4f).coerceAtMost(1f)
    for (n in 0 until 4) {
        var p = ((turns * 0.9f + n / 4f) % 1f + 1f) % 1f
        if (inward) p = 1 - p
        val r = 12 + reach * p
        drawArc(color.copy(alpha = strength * (1 - p) * 0.8f), facing - 34, 68f, false, from - Offset(r, r), Size(2 * r, 2 * r), style = Stroke(3.4f, cap = StrokeCap.Round))
    }
}

private fun DrawScope.tinfoil(ink: Ink, medium: Medium, turns: Float, along: Float, level: Float, hearing: Boolean) {
    val y = 112f
    shadow(26f, 216f, 268f)
    box(ink.woodDark, 30f, 198f, 260f, 18f, 6f)
    box(ink.wood, 30f, 194f, 260f, 15f, 6f)
    // The threaded shaft carries the drum sideways as it turns.
    drawLine(ink.metalDark, Offset(30f, y), Offset(284f, y), 9f, StrokeCap.Round)
    var s = 32f
    while (s < 282) { drawLine(ink.metal, Offset(s, y - 3.5f), Offset(s + 2, y + 3.5f), 1.4f); s += 4.5f }
    for (x in listOf(58f, 246f)) {
        drawPath(Path().apply { moveTo(x - 6, y - 10); lineTo(x + 18, y - 10); lineTo(x + 24, 196f); lineTo(x - 12, 196f); close() }, Brush.horizontalGradient(listOf(ink.metal, ink.metalDark), x - 12, x + 24))
        drawCircle(ink.metalDark, 6f, Offset(x + 6, y))
    }
    val left = 82f + 58 * along
    // The needle stays where it is and the drum passes it.
    drum(left, y, 98f, 46f, medium.surface, turns, 160f)
    // The seam where the ends of the foil meet.
    val seam = 2 * PI.toFloat() * turns
    if (cos(seam) > 0) drawLine(Color.Black.copy(alpha = 0.5f * cos(seam)), Offset(left + 2, y - 46 * sin(seam)), Offset(left + 96, y - 46 * sin(seam)), 2.2f)
    // The flywheel keeps it going.
    drawOval(ink.hornDark, Offset(22f, y - 50), Size(17f, 100f))
    drawOval(ink.horn, Offset(18f, y - 50), Size(17f, 100f))
    drawOval(ink.hornDark, Offset(22.5f, y - 34), Size(8f, 68f))
    for (n in 0 until 3) {
        val spoke = PI.toFloat() * (turns + n / 3f)
        drawLine(ink.horn, Offset(26.5f - 6 * cos(spoke), y - 42 * sin(spoke)), Offset(26.5f + 6 * cos(spoke), y + 42 * sin(spoke)), 4f)
    }
    crank(ink, 284f, y, 40f, turns)
    // The mouthpiece on its little stand, with the needle behind it.
    drawPath(Path().apply { moveTo(154f, 158f); lineTo(166f, 158f); lineTo(172f, 196f); lineTo(148f, 196f); close() }, ink.metalDark)
    val shake = level * 1.6f
    val mouth = Offset(160f, 146f + shake)
    drawCircle(ink.metalDark, 25f, mouth + Offset(0f, 2f))
    drawCircle(ink.metal, 24f, mouth)
    drawCircle(ink.hornDark, 17.5f, mouth)
    drawCircle(Brush.radialGradient(listOf(ink.horn, ink.hornDark), mouth, 17f), 15f + 2 * level, mouth)
    drawCircle(ink.metal, 3f, mouth)
    waves(ink.wave, mouth, 90f, 52f, turns, level, hearing)
}

private fun DrawScope.cylinder(ink: Ink, medium: Medium, turns: Float, along: Float, level: Float, hearing: Boolean, shaved: Int) {
    val inside = medium == Medium.BLUE_AMBEROL
    val office = medium.machine == Machine.OFFICE
    val top = if (inside) 116f else 150f
    val y = top - 40
    shadow(28f, 222f, 222f)
    box(ink.woodDark, 34f, 210f, 210f, 12f, 5f)
    drawRoundRect(Brush.verticalGradient(listOf(lerp(ink.wood, Color.White, 0.12f), ink.wood, ink.woodDark), top, 214f), Offset(42f, top), Size(194f, 214 - top), CornerRadius(6f))
    box(ink.woodDark, 34f, top - 8, 210f, 12f, 5f)
    box(ink.wood, 34f, top - 9, 210f, 9f, 4.5f)
    if (inside) {
        // The Amberola hides its horn behind a grille.
        val grille = Path().apply { addRoundRect(androidx.compose.ui.geometry.RoundRect(Rect(78f, 134f, 200f, 200f), CornerRadius(20f))) }
        drawPath(grille, ink.hornDark)
        clipPath(grille) {
            for (n in -4..12) {
                drawLine(ink.horn, Offset(70f + n * 14, 134f), Offset(70f + n * 14 + 40, 200f), 4f)
                drawLine(ink.horn, Offset(70f + n * 14 + 40, 134f), Offset(70f + n * 14, 200f), 4f)
            }
        }
        drawPath(grille, ink.metal, style = Stroke(3f))
    } else {
        // A banner across the box, where the maker's name was.
        drawRoundRect(ink.metal, Offset(84f, 170f), Size(110f, 20f), CornerRadius(10f), style = Stroke(2.4f))
        val mark = Path().apply { moveTo(98f, 181f); for (n in 0..40) lineTo(98f + n * 2.05f, 180f + 4.5f * sin(n * 0.62f) * sin(n * PI.toFloat() / 40)) }
        drawPath(mark, ink.metal, style = Stroke(1.8f, cap = StrokeCap.Round))
    }
    // Bearings, drum, and the rail the needle travels on.
    for (x in listOf(56f, 204f)) box(ink.metalDark, x, y - 6, 12f, top - y - 2, 3f)
    drawLine(ink.metalDark, Offset(50f, y), Offset(226f, y), 7f, StrokeCap.Round)
    val at = 82 + 108 * along
    // Every shave takes a little of the wax, and the needle reaches further down.
    val thin = shaved * 0.9f
    drum(74f, y, 124f, 27f - thin, medium.surface, turns, at)
    box(ink.metalDark, 200f, y - 13, 7f, 26f, 2f)
    drawLine(ink.metalDark, Offset(54f, y - 37), Offset(218f, y - 37), 4.5f, StrokeCap.Round)
    val bob = level * 1.5f + thin
    if (office) {
        val cup = Offset(278f, 128f)
        val tube = Path().apply { moveTo(at, y - 42); cubicTo(at + 10, y - 96, 236f, 10f, 262f, 62f); cubicTo(276f, 92f, 274f, 104f, cup.x, cup.y - 14) }
        drawPath(tube, ink.hornDark, style = Stroke(11f, cap = StrokeCap.Round))
        drawPath(tube, ink.horn, style = Stroke(6f, cap = StrokeCap.Round))
        drawPath(Path().apply { moveTo(cup.x - 8, cup.y - 16); lineTo(cup.x + 8, cup.y - 16); lineTo(cup.x + 19, cup.y + 10); lineTo(cup.x - 19, cup.y + 10); close() }, ink.horn)
        drawOval(ink.hornDark, Offset(cup.x - 19, cup.y + 4), Size(38f, 13f))
        waves(ink.wave, cup + Offset(0f, 10f), 90f, 46f, turns, level, hearing)
    } else if (!inside) {
        val bell = Offset(at + 74, 56f)
        val horn = Path().apply {
            moveTo(at - 4, y - 42)
            cubicTo(at - 2, y - 70, at + 48, 62f, bell.x - 8, bell.y - 46)
            lineTo(bell.x + 4, bell.y + 46)
            cubicTo(at + 52, 84f, at + 14, y - 58, at + 5, y - 40)
            close()
        }
        drawPath(horn, Brush.linearGradient(listOf(ink.hornDark, ink.horn, lerp(ink.horn, Color.White, 0.35f), ink.horn), Offset(at, y - 30), Offset(bell.x, bell.y - 46)))
        val mouth = Rect(bell.x - 18, bell.y - 48, bell.x + 16, bell.y + 48)
        drawOval(lerp(ink.horn, Color.White, 0.25f), mouth.topLeft, mouth.size)
        drawOval(Brush.horizontalGradient(listOf(Color.Black.copy(alpha = 0.55f), ink.hornDark, ink.horn), mouth.left, mouth.right), Offset(mouth.left + 3, mouth.top + 4), Size(mouth.width - 6, mouth.height - 8))
        for (n in 0 until 9) {
            val angle = 2 * PI.toFloat() * n / 9
            drawLine(lerp(ink.horn, Color.White, 0.25f).copy(alpha = 0.55f), bell + Offset(-5f, 0f), bell + Offset(-1 + 14 * cos(angle), 43 * sin(angle)), 1.4f)
        }
        waves(ink.wave, bell + Offset(4f, 0f), 0f, 54f, turns, level, hearing)
    }
    // The reproducer: a round box with the diaphragm in it.
    box(ink.metalDark, at - 9, y - 44, 18f, 12f, 3f)
    drawCircle(ink.metal, 8.5f, Offset(at, y - 34 + bob))
    drawCircle(ink.metalDark, 4f, Offset(at, y - 34 + bob))
    // Spring motors turn slower than the drum. The crank only winds them.
    crank(ink, 238f, 186f, 20f, if (hearing || level > 0) turns * 0.12f else 0.1f)
    if (inside) waves(ink.wave, Offset(139f, 168f), 0f, 128f, turns, level, hearing)
}

private fun DrawScope.disc(ink: Ink, medium: Medium, tint: Tint, label: Morph, turns: Float, along: Float, level: Float, hearing: Boolean) {
    val c = Offset(128f, 120f)
    box(Color.Black.copy(alpha = 0.14f), 20f, 16f, 284f, 214f, 22f)
    box(ink.woodDark, 18f, 12f, 284f, 214f, 20f)
    drawRoundRect(Brush.linearGradient(listOf(lerp(ink.wood, Color.White, 0.14f), ink.wood), Offset(18f, 12f), Offset(302f, 220f)), Offset(18f, 10f), Size(284f, 210f), CornerRadius(20f))
    drawCircle(ink.metalDark, 100f, c + Offset(0f, 3f))
    drawCircle(ink.metal, 99f, c)
    drawCircle(medium.surface, 95f, c)
    val step = if (medium == Medium.LONG_PLAY) 2.2f else 4.4f
    var r = 38f
    while (r < 93) { drawCircle(Color.White.copy(alpha = 0.10f), r, c, style = Stroke(0.7f)); r += step }
    // Light glides over a turning record without turning itself.
    for (from in listOf(-62f, 118f)) drawArc(Brush.sweepGradient(listOf(Color.White.copy(alpha = 0.13f), Color.White.copy(alpha = 0.13f)), c), from, 26f, true, c - Offset(93f, 93f), Size(186f, 186f))
    val degrees = turns * 360
    drawPath(morphPath(label, 0f, Size(66f, 66f), degrees, c.x - 33, c.y - 33), tint.container)
    val spot = degrees * PI.toFloat() / 180
    drawCircle(tint.strong, 5f, c + Offset(19 * cos(spot), 19 * sin(spot)))
    drawCircle(tint.strong.copy(alpha = 0.5f), 3.4f, c + Offset(-19 * cos(spot), -19 * sin(spot)))
    drawCircle(ink.metalDark, 4f, c)
    // The arm carries the horn's throat; it comes in from the edge to the label.
    val far = 91 - 50 * along
    val lean = -0.30f + 0.34f * along
    val point = c + Offset(far * cos(lean), far * sin(lean) + level)
    val pivot = Offset(262f, 176f)
    drawCircle(ink.metalDark, 27f, pivot + Offset(0f, 2f))
    drawCircle(ink.metal, 25f, pivot)
    drawCircle(Brush.radialGradient(listOf(Color.Black.copy(alpha = 0.7f), ink.hornDark, ink.horn), pivot, 20f), 19f, pivot)
    val bend = Offset(264f, 64f)
    val arm = Path().apply { moveTo(pivot.x, pivot.y - 18); quadraticTo(bend.x + 12, bend.y - 6, bend.x - 22, bend.y); lineTo(point.x, point.y) }
    drawPath(arm, ink.hornDark, style = Stroke(13f, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
    drawPath(arm, ink.horn, style = Stroke(8f, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
    drawCircle(ink.metalDark, 13f, point)
    drawCircle(ink.metal, 11.5f, point)
    drawPath(Path().apply { moveTo(point.x, point.y - 6); lineTo(point.x + 5.5f, point.y); lineTo(point.x, point.y + 6); lineTo(point.x - 5.5f, point.y); close() }, Color.White)
    waves(ink.wave.let { lerp(it, Color.White, 0.55f) }, pivot, 180f, 60f, turns, level, hearing)
}

/** Letters with their middle at [at], [size] units high and [apart] from each other. */
private fun DrawScope.letters(measurer: TextMeasurer, text: String, at: Offset, size: Float, color: Color, apart: Float = 0f) {
    val laid = measurer.measure(text, TextStyle(color, size.toSp(), FontWeight.Bold, letterSpacing = apart.toSp()), softWrap = false)
    drawText(laid, topLeft = at - Offset(laid.size.width / 2f, laid.size.height / 2f))
}

/** The Voicewriter from above: the loudspeaker, the red disc, the knob, and along the front the index slip with its two tabs. */
private fun DrawScope.voicewriter(ink: Ink, tint: Tint, measurer: TextMeasurer, turns: Float, along: Float, level: Float, hearing: Boolean, slip: List<Pair<Float, Tab>>) {
    val silver = lerp(Color(0xFFB9BEC2), tint.strong, 0.10f)
    val bright = lerp(silver, Color.White, 0.55f)
    val grey = lerp(silver, Color.Black, 0.32f)
    val dark = lerp(silver, Color.Black, 0.78f)
    val red = Color(0xFFC8102E)
    box(Color.Black.copy(alpha = 0.16f), 12f, 18f, 300f, 216f, 20f)
    box(dark, 10f, 10f, 300f, 216f, 18f)
    drawRoundRect(Brush.verticalGradient(listOf(bright, silver, grey), 8f, 220f), Offset(10f, 8f), Size(300f, 212f), CornerRadius(18f))
    drawRoundRect(Brush.linearGradient(listOf(lerp(silver, Color.Black, 0.12f), grey), Offset(18f, 14f), Offset(300f, 150f)), Offset(18f, 15f), Size(284f, 137f), CornerRadius(12f))
    // The loudspeaker, which is the microphone's place too while it listens.
    for (row in 0 until 6) for (col in 0 until 8) box(dark, 30f + col * 8.2f, 26f + row * 7.4f, 5.2f, 4.6f, 1.2f)
    letters(measurer, "EDISON", Offset(63f, 98f), 11f, bright, 3f)

    // The disc, thin and clear enough to see the case through it. Its front edge lies under the plate below.
    val c = Offset(202f, 98f)
    drawCircle(Color.Black.copy(alpha = 0.18f), 85f, c + Offset(2f, 3f))
    drawCircle(Medium.VOICEWRITER.surface.copy(alpha = 0.90f), 85f, c)
    var r = 47f
    while (r < 82) { drawCircle(Color.White.copy(alpha = 0.10f), r, c, style = Stroke(0.7f)); r += 3.1f }
    // What has been pressed into it is a little duller, from the edge inwards.
    val pressed = 35f * along
    if (pressed > 0.5f) drawCircle(Color.Black.copy(alpha = 0.16f), 82f - pressed / 2, c, style = Stroke(pressed))
    for (from in listOf(-68f, 112f)) drawArc(Color.White.copy(alpha = 0.16f), from, 24f, true, c - Offset(84f, 84f), Size(168f, 168f))
    rotate(turns * 360, c) {
        for (from in listOf(18f, 198f)) drawArc(Color.White, from, 144f, false, c - Offset(40f, 40f), Size(80f, 80f), style = Stroke(2.2f, cap = StrokeCap.Round))
        for (side in listOf(-1, 1)) {
            val m = c + Offset(31f * side, 0f)
            drawPath(Path().apply { moveTo(m.x, m.y - 10); lineTo(m.x + 10, m.y); lineTo(m.x, m.y + 10); lineTo(m.x - 10, m.y); close() }, Color.White)
            letters(measurer, if (side < 0) "B" else "No", m, if (side < 0) 10f else 7.5f, red)
        }
        letters(measurer, "Edison", c + Offset(0f, -29f), 9f, Color.White)
        letters(measurer, "WEST ORANGE, N.J.", c + Offset(0f, 28f), 4.6f, Color.White, 0.3f)
    }
    drawCircle(silver, 18f, c)
    drawCircle(grey, 18f, c, style = Stroke(1.2f))
    drawCircle(dark, 3.2f, c)

    // The bright plate in front, over the edge of the disc, with the knob in its hollow.
    drawRoundRect(Brush.verticalGradient(listOf(Color.White, silver, bright, silver), 152f, 200f), Offset(18f, 152f), Size(284f, 46f), CornerRadius(9f))
    val knob = Offset(66f, 162f)
    drawCircle(Brush.verticalGradient(listOf(grey, bright), knob.y - 31, knob.y + 31), 31f, knob)
    drawCircle(dark, 23f, knob + Offset(0f, 2.5f))
    rotate(if (hearing) 28f else if (level > 0) -28f else 0f, knob) {
        for (n in 0 until 28) rotate(n * 360f / 28, knob) { drawLine(grey, knob + Offset(0f, -23.5f), knob + Offset(0f, -20f), 2.4f) }
        drawCircle(Brush.linearGradient(listOf(bright, grey), knob - Offset(16f, 16f), knob + Offset(16f, 16f)), 20f, knob)
        drawLine(dark, knob + Offset(0f, -18f), knob + Offset(0f, -13f), 2f, StrokeCap.Round)
    }
    drawCircle(if (hearing) Color(0xFFFF3B4E) else red, 8.5f, knob)

    // The slip: paper with a line for every minute, the marks, and the pointer that travels with the point.
    val left = 122f
    val wide = 170f
    box(dark, left - 4, 166f, wide + 8, 24f, 4f)
    box(Color(0xFFF6F0DF), left, 169f, wide, 18f, 2f)
    for (n in 0..30) drawLine(Color.Black.copy(alpha = 0.45f), Offset(left + 3 + n * (wide - 6) / 30, 187f), Offset(left + 3 + n * (wide - 6) / 30, if (n % 10 == 0) 179f else 183f), 0.9f)
    for ((at, tab) in slip) {
        val x = left + 3 + (wide - 6) * at.coerceIn(0f, 1f)
        drawLine(if (tab == Tab.LENGTH) red else dark, Offset(x, 170f), Offset(x, 180f), 2.6f)
    }
    val x = left + 3 + (wide - 6) * along
    drawLine(red, Offset(x, 164f), Offset(x, 189f), 1.8f)
    drawPath(Path().apply { moveTo(x - 5, 160f); lineTo(x + 5, 160f); lineTo(x, 168f); close() }, red)

    // The two tabs at the front.
    box(dark, 122f, 202f, 52f, 17f, 3f)
    box(red, 122f, 201f, 26f, 17f, 3f)
    letters(measurer, "L", Offset(135f, 209.5f), 12f, Color.White)
    letters(measurer, "C", Offset(161f, 209.5f), 12f, Color.White)
    letters(measurer, "VOICEWRITER", Offset(238f, 210f), 8.5f, dark, 2f)
    waves(lerp(ink.wave, Color.White, 0.35f), Offset(61f, 47f), 40f, 46f, turns * 3, level, hearing)
}
