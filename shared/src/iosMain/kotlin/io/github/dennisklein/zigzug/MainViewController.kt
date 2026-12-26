package io.github.dennisklein.zigzug

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.window.ComposeUIViewController
import io.github.dennisklein.zigzug.ui.App
import io.github.dennisklein.zigzug.ui.isImmersive
import io.github.dennisklein.zigzug.ui.isLight
import platform.UIKit.UIApplication
import platform.UIKit.UIViewController

/**
 * The full app.
 *
 * @param onScreen tells for each new screen if it uses the full display and if it is light
 */
fun MainViewController(onScreen: (immersive: Boolean, light: Boolean) -> Unit): UIViewController {
    val model = AppModel(DefaultsStorage())
    val feedback = Feedback()
    return ComposeUIViewController {
        LaunchedEffect(model.screen) {
            onScreen(model.screen.isImmersive, model.screen.isLight)
            UIApplication.sharedApplication.idleTimerDisabled = model.screen.isImmersive
        }
        LaunchedEffect(Unit) {
            model.signals.collect { feedback.give(it, model.state.sound, model.state.vibration) }
        }
        App(model)
    }
}
