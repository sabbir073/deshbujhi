package com.smartlab.deshbujhi.core.designsystem

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.compose.runtime.staticCompositionLocalOf
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/** False when the player turned the light tick of buttons off in settings. */
val LocalHapticsEnabled = staticCompositionLocalOf { true }

/** The sounds of the game, or null in previews and tests. */
val LocalGameSounds = staticCompositionLocalOf<GameSounds?> { null }

/**
 * The two short sounds of the game: a rising chime for a good result and a soft
 * low note for a bad one. They are made in code, so the app carries no sound files.
 */
class GameSounds {
    /** Set from the player's settings; nothing plays while it is false. */
    @Volatile
    var enabled: Boolean = true

    fun right() = play(RIGHT)

    fun wrong() = play(WRONG)

    private fun play(notes: List<Note>) {
        if (!enabled) return
        // A sound is a nicety: a phone that cannot play it must not disturb the game.
        runCatching {
            val samples = render(notes)
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                )
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(samples.size * BYTES_PER_SAMPLE)
                .build()
            track.write(samples, 0, samples.size)
            track.setNotificationMarkerPosition(samples.size)
            track.setPlaybackPositionUpdateListener(object : AudioTrack.OnPlaybackPositionUpdateListener {
                override fun onMarkerReached(finished: AudioTrack) = finished.release()

                override fun onPeriodicNotification(track: AudioTrack) = Unit
            })
            track.play()
        }
    }

    private class Note(val hertz: Double, val millis: Int)

    private companion object {
        const val SAMPLE_RATE = 22_050
        const val BYTES_PER_SAMPLE = 2
        const val VOLUME = 0.35

        // How fast a note dies away; a higher number gives a shorter, bell-like note.
        const val DECAY = 6.0

        val RIGHT = listOf(Note(659.25, 110), Note(880.0, 110), Note(1318.5, 260))
        val WRONG = listOf(Note(311.13, 160), Note(233.08, 300))

        fun render(notes: List<Note>): ShortArray {
            val out = ShortArray(notes.sumOf { it.millis * SAMPLE_RATE / 1000 })
            var at = 0
            for (note in notes) {
                val length = note.millis * SAMPLE_RATE / 1000
                for (i in 0 until length) {
                    val t = i.toDouble() / SAMPLE_RATE
                    val fade = exp(-DECAY * i / length)
                    out[at++] = (sin(2 * PI * note.hertz * t) * fade * VOLUME * Short.MAX_VALUE).toInt().toShort()
                }
            }
            return out
        }
    }
}
