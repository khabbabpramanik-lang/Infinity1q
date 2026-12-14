package com.example.engine

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class AudioSynthEngine {

    suspend fun playMelody(bpm: Int = 118, scaleName: String = "Cyber Synth"): Result<Unit> =
        withContext(Dispatchers.Default) {
            var track: AudioTrack? = null
            try {
                val sampleRate = 22050
                val notesHz = when (scaleName) {
                    "Lo-Fi Chill" -> listOf(261.63, 329.63, 392.0, 493.88, 392.0, 329.63, 293.66, 349.23)
                    "8-Bit Game" -> listOf(329.63, 392.0, 523.25, 659.25, 587.33, 523.25, 392.0, 523.25)
                    "Cartoon Bounce" -> listOf(261.63, 293.66, 329.63, 392.0, 440.0, 392.0, 329.63, 261.63)
                    else -> listOf(220.0, 261.63, 329.63, 440.0, 392.0, 329.63, 349.23, 293.66)
                }

                val beatSamples = (sampleRate * 60.0 / bpm.coerceIn(70, 180) / 2.0).toInt()
                val totalSamples = beatSamples * notesHz.size
                val pcm = ShortArray(totalSamples)

                var sampleIndex = 0
                for (freq in notesHz) {
                    for (i in 0 until beatSamples) {
                        val t = i.toDouble() / sampleRate
                        val env = exp(-4.5 * i / beatSamples.toDouble())
                        val fundamental = sin(2.0 * PI * freq * t)
                        val harmonic = 0.35 * sin(2.0 * PI * (freq * 2.0) * t)
                        val value = ((fundamental + harmonic) * env * 0.45 * Short.MAX_VALUE).toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        pcm[sampleIndex++] = value.toShort()
                    }
                }

                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(maxOf(minBuf, pcm.size * 2))
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(pcm, 0, pcm.size)
                track.play()

                val durationMs = (totalSamples * 1000L) / sampleRate
                val step = 100L
                var elapsed = 0L
                while (elapsed < durationMs && isActive) {
                    kotlinx.coroutines.delay(step)
                    elapsed += step
                }
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(e)
            } finally {
                runCatching {
                    track?.stop()
                    track?.release()
                }
            }
        }
}
