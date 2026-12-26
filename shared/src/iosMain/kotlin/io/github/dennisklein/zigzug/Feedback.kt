package io.github.dennisklein.zigzug

import kotlinx.cinterop.ExperimentalForeignApi
import platform.AVFAudio.AVAudioPlayer
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryAmbient
import platform.Foundation.NSBundle
import platform.UIKit.UIImpactFeedbackGenerator
import platform.UIKit.UIImpactFeedbackStyle

/** What the table can hear and feel. The sounds are the files of the Android app. */
@OptIn(ExperimentalForeignApi::class)
class Feedback {
    private val sounds = mapOf(
        Signal.Turn to player("turn"),
        Signal.Round to player("round"),
        Signal.Out to player("out"),
    )
    private val light = UIImpactFeedbackGenerator(UIImpactFeedbackStyle.UIImpactFeedbackStyleLight)
    private val heavy = UIImpactFeedbackGenerator(UIImpactFeedbackStyle.UIImpactFeedbackStyleHeavy)

    init {
        // The silent switch has an effect, and music from a different app continues.
        AVAudioSession.sharedInstance().setCategory(AVAudioSessionCategoryAmbient, error = null)
    }

    fun give(signal: Signal, sound: Boolean, vibration: Boolean) {
        if (sound) sounds.getValue(signal).run {
            currentTime = 0.0
            play()
        }
        if (vibration) (if (signal == Signal.Turn) light else heavy).impactOccurred()
    }

    private fun player(name: String): AVAudioPlayer {
        val file = checkNotNull(NSBundle.mainBundle.URLForResource(name, "wav")) { "$name.wav is not in the app" }
        return AVAudioPlayer(contentsOfURL = file, error = null).apply { prepareToPlay() }
    }
}
