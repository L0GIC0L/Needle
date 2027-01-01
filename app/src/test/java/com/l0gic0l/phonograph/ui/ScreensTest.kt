package com.l0gic0l.phonograph.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Rect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import org.junit.Assert.assertTrue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import com.github.takahirom.roborazzi.captureRoboImage
import com.l0gic0l.phonograph.core.Medium
import com.l0gic0l.phonograph.data.Tab
import com.l0gic0l.phonograph.data.ThemeMode
import com.l0gic0l.phonograph.data.UiPrefs
import com.l0gic0l.phonograph.data.ideas
import com.l0gic0l.phonograph.ui.adaptive.Fold
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class ScreensTest {
    @get:Rule(order = 0) val folder = TemporaryFolder()
    @get:Rule(order = 1) val compose = createAndroidComposeRule<ComponentActivity>()
    private val ear = TestEar()
    private val mouth = TestMouth()
    private lateinit var app: PhonographModel

    private fun start(prefs: UiPrefs = UiPrefs(dynamicColor = false, reduceMotion = true, theme = ThemeMode.LIGHT), fold: Fold = Fold(), tune: String? = "Mary") {
        app = PhonographModel(folder.root, File(folder.root, "shared"), ear, mouth, kotlinx.coroutines.Dispatchers.Main.immediate, now = { 1_700_000_000_000 }, loader = { _, _, far -> far(0.6f); kotlinx.coroutines.awaitCancellation() })
        app.update(prefs)
        compose.setContent { Shell(app, fold) }
        compose.waitUntil(3_000) { app.current != null }
        if (tune != null) { app.take(app.recordings.first { it.name.startsWith(tune) }, false); compose.waitUntil(3_000) { app.current?.name?.startsWith(tune) == true } }
        compose.waitForIdle()
    }

    private fun shot(name: String) = compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    private fun tab(name: String) { compose.onNodeWithText(name).performClick(); compose.waitForIdle() }

    /** Stops the clock some way into a performance, as the machine never rests while it runs. */
    private fun midway(name: String, after: () -> Unit) {
        compose.mainClock.autoAdvance = false
        after()
        repeat(60) { compose.mainClock.advanceTimeBy(32); Thread.sleep(5); org.robolectric.shadows.ShadowLooper.idleMainLooper() }
        shot(name)
    }

    @Test fun studio() { start(); shot("studio_tinfoil") }
    @Test fun studioBelow() { start(); compose.onNodeWithText("Here it records", substring = true).performScrollTo(); shot("studio_below") }
    @Test fun wax() { start(); app.seek(0.4f); app.pick(Medium.GOLD_MOULDED); compose.waitForIdle(); shot("studio_gold") }
    @Test fun thinWax() {
        com.l0gic0l.phonograph.data.Shelf(File(folder.root, "shelf")).run { save(open().map { it.copy(medium = Medium.BROWN_WAX.id, shaved = 8) }) }
        start(tune = null)
        compose.waitForIdle(); shot("studio_thin_wax")
        compose.onNodeWithText("Shaved 8 times").performScrollTo(); shot("studio_shave")
    }
    @Test fun blue() { start(UiPrefs(dynamicColor = false, reduceMotion = true, theme = ThemeMode.DARK)); app.seek(0.4f); app.pick(Medium.BLUE_AMBEROL); compose.waitForIdle(); shot("studio_blue_dark") }
    @Test fun ediphone() { start(); app.tryIdea(ideas[8]); compose.waitForIdle(); shot("studio_ediphone_idea") }
    @Test fun voicewriter() { start(tune = null); shot("studio_voicewriter") }
    @Test fun voicewriterDark() {
        start(UiPrefs(dynamicColor = false, reduceMotion = true, theme = ThemeMode.DARK), tune = null)
        app.seek(0.3f); app.mark(Tab.LENGTH); app.seek(0.55f); app.mark(Tab.CORRECTION); app.seek(0.7f); app.mark(Tab.LENGTH); compose.waitForIdle()
        shot("studio_voicewriter_dark")
        compose.onNodeWithContentDescription("Correction at", substring = true).performScrollTo(); shot("studio_voicewriter_slip")
    }
    @Test fun aWishFromOutsideRecordsFromAnyScreen() {
        org.robolectric.Shadows.shadowOf(compose.activity.application).grantPermissions(android.Manifest.permission.RECORD_AUDIO)
        ear.paused = 80; start(tune = null); tab("Settings")
        midway("studio_wish") { app.wishToRecord() }
        assertEquals(Doing.RECORDING, app.doing)
        compose.onNodeWithContentDescription("Stop recording").assertExists()
    }
    @Test fun widget() {
        val c = compose.activity
        for ((n, w) in listOf("wide" to 160, "small" to 70)) {
            val v = android.view.LayoutInflater.from(c).inflate(com.l0gic0l.phonograph.R.layout.widget_record, null)
            if (n == "small") v.findViewById<android.view.View>(com.l0gic0l.phonograph.R.id.label).visibility = android.view.View.GONE
            compose.runOnUiThread { c.setContentView(android.widget.FrameLayout(c).apply { addView(v, (w * 3), 70 * 3) }) }
            compose.waitForIdle(); v.captureRoboImage("src/test/screenshots/widget_$n.png")
        }
    }
    @Test fun voicewriterRecording() { ear.paused = 80; start(tune = null); midway("studio_voicewriter_recording") { app.record() } }
    @Test fun discPlaying() { mouth.paused = 40; start(); app.pick(Medium.DIAMOND_DISC); midway("studio_disc_playing") { app.togglePlay() } }
    @Test fun waxRecording() { ear.paused = 80; start(); app.pick(Medium.BROWN_WAX); midway("studio_wax_recording") { app.record() } }

    @Test fun history() {
        start(); tab("History")
        compose.onNodeWithText("“Mary had a little lamb”").performClick(); compose.waitForIdle()
        shot("history")
        compose.onNodeWithText("Go to Tinfoil").performScrollTo().performClick(); compose.waitForIdle()
        compose.onNodeWithContentDescription("Record").assertExists()
    }

    @Test fun historyDiscs() { start(); tab("History"); compose.onNodeWithText("Discs").performScrollTo().performClick(); compose.waitForIdle(); shot("history_discs") }
    @Test fun anIdeaIsInSightWhereverThePageWasLeft() {
        start(); compose.onNodeWithText("Lasted").performScrollTo(); compose.waitForIdle()
        tab("Ideas"); app.tryIdea(ideas[0]); tab("Recorder"); compose.waitForIdle()
        compose.onNodeWithText("Dear sir", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Edison Voicewriter V.P.").assertIsDisplayed()
    }
    @Test fun ideasPage() {
        start(); tab("Ideas"); shot("ideas")
        compose.onNodeWithText("Try it on Voicewriter").performClick(); compose.waitForIdle()
        assertEquals(1, app.idea?.number)
        assertEquals(Medium.VOICEWRITER, app.medium)
    }
    @Test fun shelf() { start(); tab("Shelf"); shot("shelf"); compose.onNodeWithText("Daisy Bell").performClick(); compose.waitUntil(10_000) { app.current?.name == "Daisy Bell" } }
    @Test fun aSoundComesIn() {
        start(); tab("Shelf"); compose.onNodeWithContentDescription("Add a sound from the phone").assertExists()
        app.bring(android.net.Uri.EMPTY); compose.waitForIdle(); shot("shelf_bringing")
        compose.onNodeWithText("Stop").performClick(); compose.waitForIdle()
        compose.onNodeWithText("Cutting it into Tinfoil").assertDoesNotExist()
    }
    @Test fun thenAndNow() {
        mouth.paused = 40; start(); app.pick(Medium.DIAMOND_DISC)
        midway("studio_then") { app.togglePlay() }
        compose.runOnUiThread { app.compare(true) }; repeat(20) { compose.mainClock.advanceTimeBy(32); org.robolectric.shadows.ShadowLooper.idleMainLooper() }
        compose.onNodeWithText("This is the clean recording").assertExists(); shot("studio_now")
    }
    @Test fun thePicturesOfAVideo() {
        lateinit var tints: List<Pair<com.l0gic0l.phonograph.ui.theme.Tint, com.l0gic0l.phonograph.ui.studio.Ink>>
        val media = listOf(Medium.BROWN_WAX, Medium.DIAMOND_DISC, Medium.VOICEWRITER)
        compose.setContent { com.l0gic0l.phonograph.ui.theme.PhonographTheme(UiPrefs(dynamicColor = false, theme = ThemeMode.LIGHT)) { tints = media.map { m -> com.l0gic0l.phonograph.ui.components.tintOf(m).let { it to com.l0gic0l.phonograph.ui.studio.rememberInk(it) } } } }
        compose.waitForIdle()
        val sound = ShortArray(6 * com.l0gic0l.phonograph.core.RATE) { (12_000 * kotlin.math.sin(it * 0.05) * kotlin.math.sin(it * 0.0004)).toInt().toShort() }
        media.zip(tints).forEach { (m, t) ->
            val painter = com.l0gic0l.phonograph.ui.studio.FilmPainter(compose.activity, "A rather long name for what is only a short little song", m, t.first, t.second)
            val began = System.nanoTime()
            repeat(60) { painter.paint(it, sound, com.l0gic0l.phonograph.core.hills(sound)) }
            println("a picture takes ${(System.nanoTime() - began) / 60_000_000} ms")
            val seen = painter.paint(60, sound, com.l0gic0l.phonograph.core.hills(sound))
            android.graphics.Bitmap.createBitmap(seen, 720, 720, android.graphics.Bitmap.Config.ARGB_8888).captureRoboImage("src/test/screenshots/film_${m.name.lowercase()}.png")
        }
    }
    @Test fun trimming() {
        val prefs = UiPrefs(dynamicColor = false, reduceMotion = true, theme = ThemeMode.LIGHT)
        val app = PhonographModel(folder.root, File(folder.root, "shared"), ear, mouth, kotlinx.coroutines.Dispatchers.Main.immediate)
        compose.waitUntil(3_000) { app.current != null }
        val r = app.recordings.first { it.name.startsWith("Daisy") }
        var kept by androidx.compose.runtime.mutableStateOf(1f..r.seconds.toFloat())
        compose.setContent { com.l0gic0l.phonograph.ui.theme.PhonographTheme(prefs) { androidx.compose.material3.Surface { com.l0gic0l.phonograph.ui.shelf.Handles(app, r, r.outline, 1f..r.seconds.toFloat(), kept) { kept = it } } } }
        compose.onNodeWithContentDescription("What to keep").performTouchInput { swipe(androidx.compose.ui.geometry.Offset(right - 12 * density, centerY), center) }
        compose.waitForIdle(); shot("shelf_trim")
        assertTrue("$kept", kept.start == 1f && kept.endInclusive < r.seconds * 0.65)
        compose.onNodeWithText("Keep all").performClick(); compose.waitForIdle(); assertEquals(0f..r.seconds.toFloat(), kept)
        compose.onNodeWithText("Cut the silence").performClick(); compose.waitForIdle(); assertEquals(1f, kept.start)
    }
    @Test fun shelfWhilePlaying() {
        mouth.paused = 160; start(tune = "Daisy")
        compose.mainClock.autoAdvance = false
        app.togglePlay()
        repeat(60) { compose.mainClock.advanceTimeBy(32); Thread.sleep(5); org.robolectric.shadows.ShadowLooper.idleMainLooper() }
        compose.onNodeWithText("Shelf").performClick()
        repeat(40) { compose.mainClock.advanceTimeBy(32); org.robolectric.shadows.ShadowLooper.idleMainLooper() }
        shot("shelf_playing")
        compose.onNodeWithContentDescription("Pause Daisy Bell").assertExists()
    }
    @Test fun emptyShelf() {
        start(tune = null); app.recordings.toList().forEach { app.delete(it) }; compose.waitForIdle(); tab("Shelf"); shot("shelf_empty")
        compose.onNodeWithText("Record something", substring = true).assertExists()
    }

    /** One machine leaves on the left while the next comes in from the right, and it stands still in the end. */
    @Test fun changingTheMachine() {
        start(UiPrefs(dynamicColor = false, theme = ThemeMode.LIGHT, backdrop = com.l0gic0l.phonograph.data.Backdrop.NONE), tune = null)
        compose.mainClock.autoAdvance = false
        compose.runOnUiThread { app.pick(Medium.TINFOIL) }
        repeat(7) { compose.mainClock.advanceTimeByFrame(); org.robolectric.shadows.ShadowLooper.idleMainLooper() }
        shot("studio_changing")
        compose.mainClock.autoAdvance = true; compose.waitForIdle(); shot("studio_changed")
        compose.onNodeWithContentDescription("The first phonograph, 1877").assertExists()
        assertEquals(Medium.TINFOIL, app.medium)
    }
    @Test @Config(qualifiers = "w841dp-h701dp-xhdpi") fun shelfUnfolded() { start(); tab("Shelf"); shot("wide_shelf") }
    @Test @Config(qualifiers = "w841dp-h701dp-xhdpi") fun historyUnfolded() { start(); tab("History"); shot("wide_history") }
    @Test @Config(qualifiers = "w841dp-h701dp-xhdpi") fun settingsUnfolded() { start(); tab("Settings"); shot("wide_settings") }

    @Test fun settings() { start(); tab("Settings"); shot("settings") }

    @Test @Config(qualifiers = "w891dp-h411dp-xxhdpi") fun landscape() { start(tune = null); shot("wide_landscape") }
    @Test @Config(qualifiers = "w841dp-h701dp-xhdpi") fun unfolded() { start(tune = null); shot("wide_fold") }
    @Test @Config(qualifiers = "w841dp-h701dp-xhdpi") fun tabletop() { start(fold = Fold(tabletop = true, hinge = Rect(0f, 701f, 1682f, 701f))); shot("wide_tabletop") }
    @Test @Config(qualifiers = "w841dp-h701dp-xhdpi") fun ideasUnfolded() { start(); tab("Ideas"); shot("wide_ideas") }
    @Test @Config(qualifiers = "w320dp-h640dp-xhdpi", fontScale = 1.5f) fun smallPhoneLargeLetters() { start(tune = null); shot("small_large_letters") }
}
