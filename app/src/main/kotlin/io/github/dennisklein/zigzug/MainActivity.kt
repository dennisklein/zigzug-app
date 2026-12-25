package io.github.dennisklein.zigzug

import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.dennisklein.zigzug.ui.App
import io.github.dennisklein.zigzug.ui.isImmersive
import io.github.dennisklein.zigzug.ui.isLight

class MainActivity : ComponentActivity() {
    private val model: AppModel by lazy {
        val factory = viewModelFactory {
            initializer { AppModel(PreferencesStorage(applicationContext)) }
        }
        ViewModelProvider(this, factory)[AppModel::class.java]
    }
    private lateinit var sounds: Sounds

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val transparent = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(transparent, transparent)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) window.isNavigationBarContrastEnforced = false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        sounds = Sounds(this)
        setContent {
            LaunchedEffect(model.screen) { adaptWindow(model.screen) }
            LaunchedEffect(Unit) { model.signals.collect(::give) }
            App(model)
        }
    }

    override fun onDestroy() {
        sounds.release()
        super.onDestroy()
    }

    private fun give(signal: Signal) {
        if (model.state.sound) sounds.play(signal)
        if (model.state.vibration) {
            window.decorView.performHapticFeedback(
                if (signal == Signal.Turn) HapticFeedbackConstants.VIRTUAL_KEY else HapticFeedbackConstants.LONG_PRESS,
            )
        }
    }

    private fun adaptWindow(screen: Screen) {
        val bars = WindowInsetsControllerCompat(window, window.decorView)
        bars.isAppearanceLightStatusBars = screen.isLight
        bars.isAppearanceLightNavigationBars = screen.isLight
        if (screen.isImmersive) {
            bars.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            bars.hide(WindowInsetsCompat.Type.systemBars())
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            bars.show(WindowInsetsCompat.Type.systemBars())
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }
}
