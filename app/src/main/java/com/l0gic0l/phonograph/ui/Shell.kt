package com.l0gic0l.phonograph.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Album
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.HistoryEdu
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationItemIconPosition
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.withResumed
import com.l0gic0l.phonograph.ui.adaptive.Fold
import com.l0gic0l.phonograph.ui.adaptive.LocalFold
import com.l0gic0l.phonograph.ui.adaptive.LocalRoom
import com.l0gic0l.phonograph.ui.adaptive.LocalScreenSettled
import com.l0gic0l.phonograph.ui.adaptive.Room
import com.l0gic0l.phonograph.ui.adaptive.rememberFold
import com.l0gic0l.phonograph.ui.adaptive.roomFor
import com.l0gic0l.phonograph.ui.components.LocalReachesBottom
import com.l0gic0l.phonograph.ui.history.HistoryScreen
import com.l0gic0l.phonograph.ui.ideas.IdeasScreen
import com.l0gic0l.phonograph.ui.motion.AnimationSpeed
import com.l0gic0l.phonograph.ui.settings.SettingsScreen
import com.l0gic0l.phonograph.ui.shelf.ShelfScreen
import com.l0gic0l.phonograph.ui.studio.StudioScreen
import com.l0gic0l.phonograph.ui.studio.rememberRecord
import com.l0gic0l.phonograph.ui.theme.LocalDark
import com.l0gic0l.phonograph.ui.theme.PhonographTheme
import com.l0gic0l.phonograph.ui.theme.corner

/** The five places in the app. */
internal enum class Spot(val label: String, val icon: ImageVector, val chosen: ImageVector) {
    STUDIO("Recorder", Icons.Outlined.GraphicEq, Icons.Rounded.GraphicEq),
    HISTORY("History", Icons.Outlined.HistoryEdu, Icons.Rounded.HistoryEdu),
    IDEAS("Ideas", Icons.Outlined.Lightbulb, Icons.Rounded.Lightbulb),
    SHELF("Shelf", Icons.Outlined.Album, Icons.Rounded.Album),
    SETTINGS("Settings", Icons.Outlined.Settings, Icons.Rounded.Settings),
}

/** The whole app. */
@Composable
fun Shell(app: PhonographModel, fold: Fold = rememberFold()) {
    val prefs = app.prefs
    SideEffect { AnimationSpeed.user = prefs.motionSpeed.factor }
    PhonographTheme(prefs) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                CompositionLocalProvider(LocalFold provides fold, LocalRoom provides roomFor(maxWidth, maxHeight, fold)) { Frame(app) }
            }
        }
        val view = LocalView.current
        val dark = LocalDark.current
        val activity = LocalActivity.current
        SideEffect { view.keepScreenOn = prefs.keepScreenOn || app.doing != Doing.NOTHING }
        LaunchedEffect(activity, dark) {
            val window = activity?.window ?: return@LaunchedEffect
            WindowCompat.getInsetsController(window, view).run { isAppearanceLightStatusBars = !dark; isAppearanceLightNavigationBars = !dark }
        }
    }
}

@Composable
private fun Frame(app: PhonographModel) {
    val room = LocalRoom.current
    var spot by rememberSaveable { mutableStateOf(Spot.STUDIO) }
    val bar = remember { SnackbarHostState() }
    LaunchedEffect(app) {
        app.messages.collect { m ->
            val answer = bar.showSnackbar(m.text, if (m.undo == null) null else "Undo", duration = if (m.undo == null) SnackbarDuration.Short else SnackbarDuration.Long)
            if (answer == SnackbarResult.ActionPerformed) m.undo?.invoke()
            app.settleDeletes(m)
        }
    }
    LaunchedEffect(app) { app.arrivals.collect { spot = Spot.STUDIO } }
    val record by rememberUpdatedState(rememberRecord(app))
    val life = LocalLifecycleOwner.current.lifecycle
    // Android gives the microphone only to an app in sight.
    LaunchedEffect(app, life) { app.wishes.collect { spot = Spot.STUDIO; life.withResumed { record() } } }
    BackHandler(spot != Spot.STUDIO) { spot = Spot.STUDIO }
    val wide = room == Room.RAIL || room == Room.PAIR || room == Room.BOOK
    // Five names side by side have no room for the largest letters.
    val density = LocalDensity.current
    val barDensity = Density(density.density, density.fontScale.coerceAtMost(1.15f))
    Around(rail = wide, nav = { CompositionLocalProvider(LocalDensity provides barDensity) {
        if (wide) NavigationRail {
            Spacer(Modifier.weight(1f))
            for (s in Spot.entries) NavigationRailItem(s == spot, { spot = s }, { SpotIcon(s, s == spot) }, label = { Text(s.label, maxLines = 1) })
            Spacer(Modifier.weight(1f))
        } else ShortNavigationBar {
            val position = if (room == Room.PHONE) NavigationItemIconPosition.Top else NavigationItemIconPosition.Start
            for (s in Spot.entries) ShortNavigationBarItem(s == spot, { spot = s }, { SpotIcon(s, s == spot) }, { Text(s.label, maxLines = 1) }, iconPosition = position)
        }
    } }) {
        val taken = WindowInsets.safeDrawing.only(if (wide) WindowInsetsSides.Start else WindowInsetsSides.Bottom)
        Box(Modifier.fillMaxSize().consumeWindowInsets(taken)) {
            CompositionLocalProvider(LocalReachesBottom provides wide) {
                val kept = rememberSaveableStateHolder()
                AnimatedContent(
                    spot, Modifier.fillMaxSize(),
                    transitionSpec = { (fadeIn(tween(220, 60)) + scaleIn(tween(280, 60, LinearOutSlowInEasing), 0.96f)) togetherWith fadeOut(tween(90)) },
                    label = "spot",
                ) { s ->
                    val settled = transition.currentState == transition.targetState
                    CompositionLocalProvider(LocalScreenSettled provides settled) {
                        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                            kept.SaveableStateProvider(s.name) {
                                when (s) {
                                    Spot.STUDIO -> StudioScreen(app)
                                    Spot.HISTORY -> HistoryScreen(onHear = { app.pick(it); spot = Spot.STUDIO })
                                    Spot.IDEAS -> IdeasScreen(onTry = { app.tryIdea(it); spot = Spot.STUDIO })
                                    Spot.SHELF -> ShelfScreen(app, onOpen = { r, play -> app.take(r, play); spot = Spot.STUDIO })
                                    Spot.SETTINGS -> SettingsScreen(app)
                                }
                            }
                        }
                    }
                }
            }
            Column(Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)), horizontalAlignment = Alignment.CenterHorizontally) {
                Underway(app.bringing, "Cutting it into ${app.medium.label}", app::stopBringing)
                Underway(app.filming, "Making the video", app::stopFilming)
                Underway(app.packing, "Backing up the shelf")
                Underway(app.unpacking, "Reading the backup")
                SnackbarHost(bar)
            }
        }
    }
}

/** Something that takes a while, like a sound from elsewhere on its way in; null when there is nothing. */
@Composable
private fun Underway(far: Float?, what: String, onStop: (() -> Unit)? = null) {
    // What it said last stays while it leaves.
    var shown by remember { mutableFloatStateOf(0f) }
    SideEffect { if (far != null) shown = far }
    val scheme = MaterialTheme.colorScheme
    AnimatedVisibility(far != null, enter = fadeIn() + slideInVertically { it / 2 }, exit = fadeOut() + slideOutVertically { it / 2 }) {
        Surface(Modifier.padding(16.dp), shape = corner(28.dp), color = scheme.primaryContainer, contentColor = scheme.onPrimaryContainer, shadowElevation = 4.dp) {
            Row(Modifier.padding(start = 20.dp, end = if (onStop == null) 24.dp else 8.dp, top = 6.dp, bottom = 6.dp).heightIn(min = 48.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator({ shown }, Modifier.size(24.dp), color = scheme.primary, trackColor = scheme.primary.copy(alpha = 0.2f))
                Text(what, style = MaterialTheme.typography.titleSmall)
                if (onStop != null) TextButton(onStop) { Text("Stop") }
            }
        }
    }
}

/** The bar along the bottom or the rail at the side, and the app in what is left. The app stays the same one when that changes. */
@Composable
private fun Around(rail: Boolean, nav: @Composable () -> Unit, content: @Composable () -> Unit) {
    Layout(listOf(content, nav), Modifier.fillMaxSize()) { (main, bar), room ->
        val b = bar.first().measure(room.copy(minWidth = 0, minHeight = 0))
        val left = if (rail) b.width else 0
        val m = main.first().measure(Constraints.fixed(room.maxWidth - left, room.maxHeight - if (rail) 0 else b.height))
        layout(room.maxWidth, room.maxHeight) {
            m.place(left, 0)
            b.place(0, if (rail) 0 else room.maxHeight - b.height)
        }
    }
}

/** An icon that does a small turn, or a hop, when it is chosen. */
@Composable
private fun SpotIcon(spot: Spot, chosen: Boolean) {
    val at by animateFloatAsState(if (chosen) 1f else 0f, MaterialTheme.motionScheme.slowSpatialSpec(), label = "spot")
    Icon(if (chosen) spot.chosen else spot.icon, null, Modifier.graphicsLayer {
        when (spot) {
            Spot.SHELF -> rotationZ = 360 * at
            Spot.SETTINGS -> rotationZ = 90 * at
            else -> translationY = -8.dp.toPx() * at * (1 - at) * 4
        }
    })
}
