package com.l0gic0l.phonograph

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.ui.platform.createLifecycleAwareWindowRecomposer
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.l0gic0l.phonograph.audio.Loudspeaker
import com.l0gic0l.phonograph.audio.Microphone
import com.l0gic0l.phonograph.ui.PhonographModel
import com.l0gic0l.phonograph.ui.Shell
import com.l0gic0l.phonograph.ui.motion.AnimationSpeed
import java.io.File

class MainActivity : ComponentActivity() {
    private val model by viewModels<PhonographModel> {
        viewModelFactory { initializer { PhonographModel(filesDir, File(cacheDir, "shared"), Microphone(), Loudspeaker(applicationContext)) } }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        AnimationSpeed.refresh(this)
        // The same recomposer setContent would make, except that animations run at the app's own speed.
        val recomposer = window.decorView.createLifecycleAwareWindowRecomposer(AnimationSpeed, lifecycle)
        setContent(parent = recomposer) { Shell(model) }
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
