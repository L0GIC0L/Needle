package com.l0gic0l.phonograph.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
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
        app = PhonographModel(folder.root, File(folder.root, "shared"), ear, mouth, kotlinx.coroutines.Dispatchers.Main.immediate, now = { 1_700_000_000_000 })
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
    @Test fun blue() { start(UiPrefs(dynamicColor = false, reduceMotion = true, theme = ThemeMode.DARK)); app.seek(0.4f); app.pick(Medium.BLUE_AMBEROL); compose.waitForIdle(); shot("studio_blue_dark") }
    @Test fun ediphone() { start(); app.tryIdea(ideas[8]); compose.waitForIdle(); shot("studio_ediphone_idea") }
    @Test fun voicewriter() { start(tune = null); shot("studio_voicewriter") }
    @Test fun voicewriterDark() {
        start(UiPrefs(dynamicColor = false, reduceMotion = true, theme = ThemeMode.DARK), tune = null)
        app.seek(0.3f); app.mark(Tab.LENGTH); app.seek(0.55f); app.mark(Tab.CORRECTION); app.seek(0.7f); app.mark(Tab.LENGTH); compose.waitForIdle()
        shot("studio_voicewriter_dark")
        compose.onNodeWithContentDescription("Correction at", substring = true).performScrollTo(); shot("studio_voicewriter_slip")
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
    @Test fun ideasPage() {
        start(); tab("Ideas"); shot("ideas")
        compose.onNodeWithText("Try it on Voicewriter").performClick(); compose.waitForIdle()
        assertEquals(1, app.idea?.number)
        assertEquals(Medium.VOICEWRITER, app.medium)
    }
    @Test fun shelf() { start(); tab("Shelf"); shot("shelf"); compose.onNodeWithText("Daisy Bell").performClick(); compose.waitUntil(10_000) { app.current?.name == "Daisy Bell" } }
    @Test fun settings() { start(); tab("Settings"); shot("settings") }

    @Test @Config(qualifiers = "w891dp-h411dp-xxhdpi") fun landscape() { start(tune = null); shot("wide_landscape") }
    @Test @Config(qualifiers = "w841dp-h701dp-xhdpi") fun unfolded() { start(tune = null); shot("wide_fold") }
    @Test @Config(qualifiers = "w841dp-h701dp-xhdpi") fun tabletop() { start(fold = Fold(tabletop = true, hinge = Rect(0f, 701f, 1682f, 701f))); shot("wide_tabletop") }
    @Test @Config(qualifiers = "w841dp-h701dp-xhdpi") fun ideasUnfolded() { start(); tab("Ideas"); shot("wide_ideas") }
    @Test @Config(qualifiers = "w320dp-h640dp-xhdpi", fontScale = 1.5f) fun smallPhoneLargeLetters() { start(tune = null); shot("small_large_letters") }
}
