package com.l0gic0l.phonograph.ui.studio

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.createFontFamilyResolver
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import com.l0gic0l.phonograph.audio.FRAMES
import com.l0gic0l.phonograph.audio.SIDE
import com.l0gic0l.phonograph.core.Medium
import com.l0gic0l.phonograph.core.RATE
import com.l0gic0l.phonograph.core.peak
import com.l0gic0l.phonograph.ui.theme.Tint

/** Paints the pictures of a video, one after the other and on one thread: the machine at work, its groove, and what is heard. */
class FilmPainter(context: Context, private val name: String, private val medium: Medium, private val tint: Tint, private val ink: Ink) {
    private val bitmap = Bitmap.createBitmap(SIDE, SIDE, Bitmap.Config.ARGB_8888)
    private val canvas = Canvas(bitmap.asImageBitmap())
    private val scope = CanvasDrawScope()
    private val density = Density(2f)
    private val letters = TextMeasurer(createFontFamilyResolver(context), density, LayoutDirection.Ltr)
    private val colors = IntArray(SIDE * SIDE)
    private var level = 0f

    /** Picture [n] of a video with [sound], whose groove has [hills]. */
    fun paint(n: Int, sound: ShortArray, hills: FloatArray): IntArray {
        val at = n.toDouble() / FRAMES
        val from = (at * RATE).toInt().coerceAtMost(sound.size)
        // It falls slower than it rises, or the waves would flicker.
        level = maxOf(peak(sound, from, (from + RATE / FRAMES).coerceAtMost(sound.size)), level * 0.8f)
        val far = (from.toFloat() / sound.size.coerceAtLeast(1))
        scope.draw(density, LayoutDirection.Ltr, canvas, Size(SIDE.toFloat(), SIDE.toFloat())) { scene(at, far, hills) }
        bitmap.getPixels(colors, 0, SIDE, 0, 0, SIDE, SIDE)
        return colors
    }

    private fun DrawScope.scene(at: Double, far: Float, hills: FloatArray) {
        drawRect(tint.container)
        inset(40f, 30f, 40f, 280f) { machine(medium, tint, ink, letters, (at * medium.shownTurns).toFloat(), far, level, false) }
        translate(0f, 460f) { clipRect(0f, 0f, size.width, 110f) { inset(0f, 0f, 0f, size.height - 110f) { groove(medium, tint.strong, hills, at) } } }
        fun line(text: String, y: Float, style: TextStyle) {
            val laid = letters.measure(text, style.copy(color = tint.onContainer), TextOverflow.Ellipsis, softWrap = false, maxLines = 1, constraints = Constraints(maxWidth = SIDE - 80))
            drawText(laid, topLeft = Offset((SIDE - laid.size.width) / 2f, y))
        }
        line(name, 590f, TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold))
        line("as heard on ${medium.label}, ${medium.year}", 652f, TextStyle(fontSize = 14.sp))
    }
}
