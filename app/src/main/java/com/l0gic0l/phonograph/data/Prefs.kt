package com.l0gic0l.phonograph.data

import kotlinx.serialization.Serializable

enum class ThemeMode(val label: String) { SYSTEM("System"), LIGHT("Light"), DARK("Dark") }

/** How colorful the theme is. It works on the accent colors and on wallpaper colors alike. */
enum class PaletteStyle(val label: String) { SOFT("Soft"), VIBRANT("Vibrant"), PLAYFUL("Playful"), MONO("Mono") }

/** How far text and outlines stand out from what is behind them. */
enum class Contrast(val label: String, val amount: Float) { NORMAL("Normal", 0f), MEDIUM("Medium", 0.5f), HIGH("High", 1f) }

/** Rounding of cards and buttons relative to the default. */
enum class Corners(val label: String, val factor: Float) { SHARP("Sharp", 0.25f), SOFT("Soft", 0.6f), ROUND("Round", 1f), EXTRA("Extra", 1.35f) }

/** Outline of the icons. */
enum class IconShape(val label: String) { MIXED("Mixed"), COOKIE("Cookie"), CIRCLE("Circle"), SQUARE("Square") }

/** Material's two motion schemes: one overshoots and settles, the other glides to a stop. */
enum class MotionStyle(val label: String) { BOUNCY("Bouncy"), SMOOTH("Smooth") }

/** Length of every animation relative to the default. */
enum class MotionSpeed(val label: String, val factor: Float) { SLOW("Slow", 1.7f), NORMAL("Normal", 1f), FAST("Fast", 0.6f) }

/** What moves behind the machine. */
enum class Backdrop(val label: String) { SHAPES("Shapes"), WAVES("Waves"), GLOW("Glow"), NONE("None") }

/** How much of the hiss and crackle is played. */
enum class Surface(val label: String, val amount: Double) { CLEAN("None", 0.0), LIGHT("Light", 0.45), TRUE("Full", 1.0) }

/** Accent colors, as turns of the built-in palette round the color wheel. Brass is the app's own. */
enum class AccentColor(val label: String, val hueShift: Float) {
    BRASS("Brass", -176f), OAK("Oak", 168f), ROSE("Rose", 118f), PURPLE("Purple", 50f), BLUE("Amberol blue", 0f), CUSTOM("Custom", 0f),
}

@Serializable
data class UiPrefs(
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
    /** Black backgrounds in the dark theme. */
    val pureBlack: Boolean = false,
    val accent: AccentColor = AccentColor.BRASS,
    /** Degrees the palette is turned by when [accent] is CUSTOM. */
    val customHue: Float = 0f,
    val palette: PaletteStyle = PaletteStyle.VIBRANT,
    val contrast: Contrast = Contrast.NORMAL,
    val corners: Corners = Corners.ROUND,
    val iconShape: IconShape = IconShape.MIXED,
    /** Each medium and chapter in a color of its own. */
    val eraColors: Boolean = true,
    val motion: MotionStyle = MotionStyle.BOUNCY,
    val motionSpeed: MotionSpeed = MotionSpeed.NORMAL,
    val backdrop: Backdrop = Backdrop.SHAPES,
    val reduceMotion: Boolean = false,
    val surface: Surface = Surface.TRUE,
    /** Recordings wear out as they are played. */
    val wear: Boolean = true,
    /** A new recording is played back as soon as it is made. */
    val playBack: Boolean = false,
    val keepScreenOn: Boolean = false,
) {
    val accentHue get() = if (accent == AccentColor.CUSTOM) customHue else accent.hueShift
}
