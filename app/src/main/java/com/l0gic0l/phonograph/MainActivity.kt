package com.l0gic0l.phonograph

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.ui.platform.createLifecycleAwareWindowRecomposer
import androidx.core.content.IntentCompat
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.l0gic0l.phonograph.audio.Loudspeaker
import com.l0gic0l.phonograph.audio.Microphone
import com.l0gic0l.phonograph.audio.PhoneFiles
import com.l0gic0l.phonograph.audio.PhoneFilm
import com.l0gic0l.phonograph.ui.PhonographModel
import com.l0gic0l.phonograph.ui.Shell
import com.l0gic0l.phonograph.ui.motion.AnimationSpeed
import java.io.File

class MainActivity : ComponentActivity() {
    private val model by viewModels<PhonographModel> {
        viewModelFactory { initializer { PhonographModel(filesDir, File(cacheDir, "shared"), Microphone(), Loudspeaker(applicationContext), loader = PhoneFiles(applicationContext), filmer = PhoneFilm()) } }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        AnimationSpeed.refresh(this)
        // The same recomposer setContent would make, except that animations run at the app's own speed.
        val recomposer = window.decorView.createLifecycleAwareWindowRecomposer(AnimationSpeed, lifecycle)
        setContent(parent = recomposer) { Shell(model) }
        // After a turn of the phone the same intent is still there, and has been answered.
        if (savedInstanceState == null) take(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        take(intent)
    }

    /** Another app shares a sound. */
    private fun take(intent: Intent) {
        if (intent.action == Intent.ACTION_SEND) IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)?.let(model::bring)
    }

    override fun onStart() {
        super.onStart()
        AnimationSpeed.refresh(this)
    }

    override fun onStop() {
        super.onStop()
        // Out of sight the microphone has no business, and a phonograph in a pocket is a surprise.
        if (!isChangingConfigurations) model.stop()
    }
}
