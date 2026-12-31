@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.l0gic0l.phonograph.ui.settings

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FormatPaint
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.Interests
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MotionPhotosOff
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.RoundedCorner
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Texture
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.WbIncandescent
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.ui.platform.LocalContext
import com.l0gic0l.phonograph.data.Backdrop
import com.l0gic0l.phonograph.data.Contrast
import com.l0gic0l.phonograph.data.Corners
import com.l0gic0l.phonograph.data.IconShape
import com.l0gic0l.phonograph.data.MotionSpeed
import com.l0gic0l.phonograph.data.MotionStyle
import com.l0gic0l.phonograph.data.PaletteStyle
import com.l0gic0l.phonograph.data.Source
import com.l0gic0l.phonograph.data.Surface as Noise
import com.l0gic0l.phonograph.data.ThemeMode
import com.l0gic0l.phonograph.data.UiPrefs
import com.l0gic0l.phonograph.ui.PhonographModel
import com.l0gic0l.phonograph.ui.components.PageColumn
import com.l0gic0l.phonograph.ui.components.PageScaffold
import com.l0gic0l.phonograph.ui.expressive.SectionTitle
import com.l0gic0l.phonograph.ui.expressive.rememberMorphingShape
import com.l0gic0l.phonograph.ui.expressive.stackShape
import com.l0gic0l.phonograph.ui.motion.decorativeMotion
import com.l0gic0l.phonograph.ui.theme.tint
import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Context
import android.graphics.drawable.Icon as AndroidIcon
import android.os.Build
import androidx.annotation.RequiresApi
import com.l0gic0l.phonograph.R
import com.l0gic0l.phonograph.RecordTile
import java.time.LocalDate
import kotlinx.coroutines.delay

@Composable
fun SettingsScreen(app: PhonographModel) {
    val p = app.prefs
    fun set(next: UiPrefs) = app.update(next)
    val links = LocalUriHandler.current
    val context = LocalContext.current
    val files = context.applicationContext.contentResolver
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { to -> if (to != null) app.backUp { files.openOutputStream(to, "wt") } }
    // Any file can be picked, as not every app that passes a backup on says that it is a ZIP. The shelf looks into it.
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { from -> if (from != null) app.restore { files.openInputStream(from) } }
    PageScaffold("Settings", null) { page ->
        PageColumn(page) {
            Row(Modifier.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                LivingMark(72.dp)
                Column(Modifier.padding(start = 16.dp)) {
                    Text("Needle", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("No network, no account. Your voice stays on this phone.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Section(
                "Sound", -40f,
                { ChoiceRow("Surface noise", "Hiss, crackle and an unsteady drum", Icons.Rounded.GraphicEq, Noise.entries.map { it.label }, p.surface.ordinal) { set(p.copy(surface = Noise.entries[it])) } },
                { SwitchRow("Wear", "Recordings get worse each time they are played", Icons.Rounded.Texture, p.wear) { set(p.copy(wear = it)) } },
                { SwitchRow("Say it back", "Play a new recording as soon as it is made", Icons.Rounded.PlayCircle, p.playBack) { set(p.copy(playBack = it)) } },
            )
            Section(
                "Color", 0f,
                { ChoiceRow("Theme", null, Icons.Rounded.Brightness6, ThemeMode.entries.map { it.label }, p.theme.ordinal, listOf(Icons.Rounded.Brightness6, Icons.Rounded.LightMode, Icons.Rounded.DarkMode)) { set(p.copy(theme = ThemeMode.entries[it])) } },
                { SwitchRow("Dynamic color", "Use the colors of your wallpaper, from Android 12", Icons.Rounded.Wallpaper, p.dynamicColor) { set(p.copy(dynamicColor = it)) } },
                { AccentRow(p.accent, p.customHue, !p.dynamicColor, { set(p.copy(accent = it)) }) { set(p.copy(customHue = it)) } },
                { ChoiceRow("Palette", null, Icons.Rounded.FormatPaint, PaletteStyle.entries.map { it.label }, p.palette.ordinal) { set(p.copy(palette = PaletteStyle.entries[it])) } },
                { SwitchRow("Era colors", "Each medium and chapter in a color of its own", Icons.Rounded.Palette, p.eraColors) { set(p.copy(eraColors = it)) } },
                { ChoiceRow("Contrast", null, Icons.Rounded.Contrast, Contrast.entries.map { it.label }, p.contrast.ordinal) { set(p.copy(contrast = Contrast.entries[it])) } },
                { SwitchRow("Pure black", "In the dark theme", Icons.Rounded.DarkMode, p.pureBlack) { set(p.copy(pureBlack = it)) } },
            )
            Section(
                "Shape and motion", 60f,
                { ChoiceRow("Corners", null, Icons.Rounded.RoundedCorner, Corners.entries.map { it.label }, p.corners.ordinal) { set(p.copy(corners = Corners.entries[it])) } },
                { ChoiceRow("Icon shapes", null, Icons.Rounded.Interests, IconShape.entries.map { it.label }, p.iconShape.ordinal) { set(p.copy(iconShape = IconShape.entries[it])) } },
                { ChoiceRow("Behind the machine", null, Icons.Rounded.AutoAwesome, Backdrop.entries.map { it.label }, p.backdrop.ordinal) { set(p.copy(backdrop = Backdrop.entries[it])) } },
                { ChoiceRow("Motion", null, Icons.Rounded.Animation, MotionStyle.entries.map { it.label }, p.motion.ordinal) { set(p.copy(motion = MotionStyle.entries[it])) } },
                { ChoiceRow("Speed of animations", null, Icons.Rounded.Speed, MotionSpeed.entries.map { it.label }, p.motionSpeed.ordinal) { set(p.copy(motionSpeed = MotionSpeed.entries[it])) } },
                { SwitchRow("Reduce motion", "Decoration holds still", Icons.Rounded.MotionPhotosOff, p.reduceMotion) { set(p.copy(reduceMotion = it)) } },
                { SwitchRow("Keep the screen on", "It always stays on while the machine runs", Icons.Rounded.LightMode, p.keepScreenOn) { set(p.copy(keepScreenOn = it)) } },
            )
            Section(
                "Your recordings", 85f,
                { ActionRow("Back up the shelf", "All recordings, names and marks in one file", Icons.Rounded.FileUpload) { save.launch("Needle ${LocalDate.now()}.zip") } },
                { ActionRow("Bring back a backup", "Adds what is missing here, and changes nothing else", Icons.Rounded.FileDownload) { open.launch(arrayOf("*/*")) } },
            )
            if (Build.VERSION.SDK_INT >= 33) Section(
                "At hand", 100f,
                { ActionRow("Add the quick tile", "Swipe down and tap Record. There is a widget for the home screen too.", Icons.Rounded.Mic) { addTile(context) } },
            )
            Section("Where the history comes from", 110f, *Source.entries.map<Source, @Composable () -> Unit> { s ->
                { ActionRow(s.label, null, Icons.AutoMirrored.Rounded.MenuBook) { runCatching { links.openUri(s.url) } } }
            }.toTypedArray())
        }
    }
}

/** Android itself asks whether the tile may be added. */
@RequiresApi(33)
private fun addTile(context: Context) = context.getSystemService(StatusBarManager::class.java)
    .requestAddTileService(ComponentName(context, RecordTile::class.java), context.getString(R.string.record), AndroidIcon.createWithResource(context, R.drawable.ic_mic), context.mainExecutor) {}

@Composable
private fun Section(title: String, turn: Float, vararg rows: @Composable () -> Unit) {
    CompositionLocalProvider(LocalPageColours provides tint(turn)) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            SectionTitle(title, Modifier.padding(bottom = 6.dp))
            rows.forEachIndexed { i, row -> Surface(Modifier.fillMaxWidth(), shape = stackShape(i, rows.size), color = MaterialTheme.colorScheme.surfaceContainer) { row() } }
        }
    }
}

private val markShapes = listOf(
    MaterialShapes.Cookie9Sided, MaterialShapes.Clover4Leaf, MaterialShapes.Sunny, MaterialShapes.Cookie6Sided,
    MaterialShapes.Flower, MaterialShapes.SoftBurst, MaterialShapes.Cookie4Sided,
)
private val markIcons = listOf(Icons.Rounded.Mic, Icons.Rounded.Album, Icons.Rounded.WbIncandescent, Icons.Rounded.MusicNote, Icons.Rounded.Hearing, Icons.Rounded.RecordVoiceOver)

/**
 * The app's mark: a shape that turns into another one every few seconds, carrying a new symbol each time.
 * A tap moves it on. It is only decoration, so TalkBack passes over it.
 */
@Composable
private fun LivingMark(size: Dp) {
    val scheme = MaterialTheme.colorScheme
    val moving = decorativeMotion()
    var step by remember { mutableIntStateOf(0) }
    LaunchedEffect(moving) {
        while (moving) {
            delay(3200)
            step++
        }
    }
    val pop = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    Box(
        Modifier.size(size).clearAndSetSemantics {}.background(scheme.primary, rememberMorphingShape(markShapes[step % markShapes.size], turn = 90f))
            .clickable(interactionSource = null, indication = null) { step++ },
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(step, transitionSpec = { (scaleIn(pop, 0.2f) + fadeIn()) togetherWith (scaleOut(pop, 0.2f) + fadeOut()) }, label = "mark") {
            Icon(markIcons[it % markIcons.size], null, Modifier.size(size * 0.5f), tint = scheme.onPrimary)
        }
    }
}
