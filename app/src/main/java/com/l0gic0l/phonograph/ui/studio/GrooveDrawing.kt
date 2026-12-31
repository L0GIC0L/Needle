package com.l0gic0l.phonograph.ui.studio

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import com.l0gic0l.phonograph.core.Medium
import com.l0gic0l.phonograph.core.RATE
import com.l0gic0l.phonograph.core.STEP

/** Seconds of groove to either side of the needle. */
private const val REACH = 1.1

/**
 * The groove cut open lengthwise. Edison's needle went up and down, "hill and dale", and never sideways, so a loud
 * moment is a deep one. The needle stands in the middle and the groove runs past below it.
 * The hills have [rise] of their height, 1 being all of it.
 */
@Composable
fun GrooveDrawing(medium: Medium, needle: Color, hills: () -> FloatArray, place: () -> Double, modifier: Modifier = Modifier, rise: () -> Float = { 1f }) {
    Canvas(modifier) { groove(medium, needle, hills(), place(), rise()) }
}

/** The groove at [place] seconds. */
internal fun DrawScope.groove(medium: Medium, needle: Color, all: FloatArray, place: Double, rise: Float = 1f) {
    val middle = place * RATE / STEP
    val span = REACH * RATE / STEP
    val rest = size.height * 0.52f
    val swing = size.height * 0.34f * rise
    fun x(i: Int) = (size.width / 2 + (i - middle) / span * size.width / 2).toFloat()
    // Every other step is a hill and the ones between are dales.
    fun y(i: Int): Float {
        val h = all.getOrElse(i) { 0f }
        return rest + (if (i and 1 == 0) -0.7f else 1f) * h * swing
    }
    val first = (middle - span).toInt() - 1
    val last = (middle + span).toInt() + 2
    val edge = Path().apply {
        moveTo(x(first), y(first))
        for (i in first until last) {
            val mid = (x(i) + x(i + 1)) / 2
            cubicTo(mid, y(i), mid, y(i + 1), x(i + 1), y(i + 1))
        }
    }
    val body = Path().apply { addPath(edge); lineTo(size.width + 4, size.height); lineTo(-4f, size.height); close() }
    val color = medium.surface
    drawPath(body, Brush.verticalGradient(listOf(lerp(color, Color.White, 0.22f), color, lerp(color, Color.Black, 0.35f)), rest - swing, size.height))
    drawPath(edge, lerp(color, Color.White, 0.6f), style = Stroke(1.5.dp.toPx(), cap = StrokeCap.Round))
    val at = middle.toInt()
    val part = (middle - at).toFloat()
    val tip = Offset(size.width / 2, y(at) + (y(at + 1) - y(at)) * part * part * (3 - 2 * part))
    val half = 7.dp.toPx()
    drawPath(Path().apply { moveTo(tip.x, tip.y); lineTo(tip.x - half, tip.y - half * 1.8f); lineTo(tip.x - half, -4f); lineTo(tip.x + half, -4f); lineTo(tip.x + half, tip.y - half * 1.8f); close() }, needle)
}
