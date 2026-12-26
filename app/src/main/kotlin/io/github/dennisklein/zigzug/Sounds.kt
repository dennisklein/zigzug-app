package io.github.dennisklein.zigzug

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool

class Sounds(context: Context) {
    private val pool = SoundPool.Builder()
        .setMaxStreams(2)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()

    private val sounds = mapOf(
        Signal.Turn to pool.load(context, R.raw.turn, 1),
        Signal.Round to pool.load(context, R.raw.round, 1),
        Signal.Out to pool.load(context, R.raw.out, 1),
    )

    fun play(signal: Signal) {
        pool.play(sounds.getValue(signal), 1f, 1f, 1, 0, 1f)
    }

    fun release() = pool.release()
}
