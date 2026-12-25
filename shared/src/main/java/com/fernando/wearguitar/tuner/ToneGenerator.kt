package com.fernando.wearguitar.tuner

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Synthesizes instrument-appropriate reference tones on the phone or watch speaker
 * so players can tune by ear or confirm the target string pitch.
 */
class ToneGenerator {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var playJob: Job? = null

    fun playNote(
        frequencyHz: Double,
        timbre: InstrumentTimbre = InstrumentTimbre.PLUCKED_WARM,
        durationMs: Int = 1400
    ) {
        playJob?.cancel()
        playJob = scope.launch {
            val sampleRate = 44100
            val numSamples = (sampleRate * durationMs) / 1000
            val pcm = ShortArray(numSamples)

            val twoPiF = 2.0 * PI * frequencyHz
            val attackSec = if (timbre == InstrumentTimbre.BOWED_STRING) 0.085 else 0.010
            val attackSamples = (sampleRate * attackSec).toInt().coerceAtLeast(1)
            val releaseSamples = (sampleRate * 0.12).toInt().coerceAtLeast(1)

            for (i in 0 until numSamples) {
                val t = i.toDouble() / sampleRate
                val attack = if (i < attackSamples) i.toDouble() / attackSamples else 1.0
                val release = if (i > numSamples - releaseSamples) {
                    (numSamples - i).toDouble() / releaseSamples
                } else {
                    1.0
                }

                val envelope = when (timbre) {
                    InstrumentTimbre.BOWED_STRING -> attack * release * exp(-0.45 * t)
                    InstrumentTimbre.PLUCKED_BRIGHT -> attack * exp(-2.9 * t)
                    InstrumentTimbre.BASS_DEEP -> attack * exp(-1.7 * t)
                    InstrumentTimbre.PLUCKED_ELECTRIC -> attack * exp(-2.0 * t)
                    InstrumentTimbre.PLUCKED_WARM -> attack * exp(-2.2 * t)
                }

                val wave = when (timbre) {
                    InstrumentTimbre.BASS_DEEP -> {
                        // Boost upper harmonics so low bass notes (30–60 Hz) remain clearly audible on small speakers
                        0.40 * sin(twoPiF * t) +
                            0.34 * sin(2.0 * twoPiF * t) * exp(-0.8 * t) +
                            0.18 * sin(3.0 * twoPiF * t) * exp(-1.3 * t) +
                            0.08 * sin(4.0 * twoPiF * t) * exp(-1.9 * t)
                    }

                    InstrumentTimbre.PLUCKED_BRIGHT -> {
                        // Snappy harmonic profile for ukulele, banjo, cavaquinho, mandolin
                        0.50 * sin(twoPiF * t) +
                            0.28 * sin(2.0 * twoPiF * t) * exp(-1.5 * t) +
                            0.14 * sin(3.0 * twoPiF * t) * exp(-2.2 * t) +
                            0.08 * sin(4.0 * twoPiF * t) * exp(-3.0 * t)
                    }

                    InstrumentTimbre.BOWED_STRING -> {
                        // Smooth sustained harmonics for violin, classical viola, cello
                        0.56 * sin(twoPiF * t) +
                            0.24 * sin(2.0 * twoPiF * t) +
                            0.12 * sin(3.0 * twoPiF * t) +
                            0.06 * sin(4.0 * twoPiF * t) +
                            0.02 * sin(5.0 * twoPiF * t)
                    }

                    InstrumentTimbre.PLUCKED_ELECTRIC -> {
                        0.58 * sin(twoPiF * t) +
                            0.26 * sin(2.0 * twoPiF * t) * exp(-1.0 * t) +
                            0.11 * sin(3.0 * twoPiF * t) * exp(-1.8 * t) +
                            0.05 * sin(4.0 * twoPiF * t) * exp(-2.6 * t)
                    }

                    InstrumentTimbre.PLUCKED_WARM -> {
                        0.62 * sin(twoPiF * t) +
                            0.24 * sin(2.0 * twoPiF * t) * exp(-1.2 * t) +
                            0.10 * sin(3.0 * twoPiF * t) * exp(-2.4 * t) +
                            0.04 * sin(4.0 * twoPiF * t) * exp(-3.5 * t)
                    }
                }

                val sample = (wave * envelope * 0.72 * Short.MAX_VALUE)
                    .toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                pcm[i] = sample.toShort()
            }

            val track = AudioTrack.Builder()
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
                .setBufferSizeInBytes(pcm.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            try {
                track.write(pcm, 0, pcm.size)
                track.play()
                val startMs = System.currentTimeMillis()
                while (isActive && System.currentTimeMillis() - startMs < durationMs + 50) {
                    kotlinx.coroutines.delay(40)
                }
            } finally {
                runCatching {
                    if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                        track.stop()
                    }
                    track.release()
                }
            }
        }
    }

    fun playContinuous(
        frequencyHz: Double,
        timbre: InstrumentTimbre = InstrumentTimbre.BOWED_STRING
    ) {
        playJob?.cancel()
        playJob = scope.launch {
            val sampleRate = 44100
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

            val track = AudioTrack.Builder()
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
                .setBufferSizeInBytes(minBuf * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            val chunkSize = 1024
            val pcm = ShortArray(chunkSize)
            val phaseInc = 2.0 * PI * frequencyHz / sampleRate
            var phase = 0.0
            var totalSamples = 0L
            val fadeInSamples = (sampleRate * 0.04).toLong().coerceAtLeast(1L)

            try {
                track.play()
                while (isActive) {
                    for (i in 0 until chunkSize) {
                        val fade = if (totalSamples < fadeInSamples) {
                            totalSamples.toDouble() / fadeInSamples
                        } else {
                            1.0
                        }
                        val wave = when (timbre) {
                            InstrumentTimbre.BASS_DEEP ->
                                0.42 * sin(phase) + 0.34 * sin(2.0 * phase) + 0.16 * sin(3.0 * phase) + 0.08 * sin(4.0 * phase)
                            InstrumentTimbre.PLUCKED_BRIGHT ->
                                0.54 * sin(phase) + 0.26 * sin(2.0 * phase) + 0.14 * sin(3.0 * phase) + 0.06 * sin(4.0 * phase)
                            InstrumentTimbre.BOWED_STRING ->
                                0.56 * sin(phase) + 0.24 * sin(2.0 * phase) + 0.12 * sin(3.0 * phase) + 0.06 * sin(4.0 * phase) + 0.02 * sin(5.0 * phase)
                            InstrumentTimbre.PLUCKED_ELECTRIC ->
                                0.60 * sin(phase) + 0.25 * sin(2.0 * phase) + 0.10 * sin(3.0 * phase) + 0.05 * sin(4.0 * phase)
                            InstrumentTimbre.PLUCKED_WARM ->
                                0.62 * sin(phase) + 0.24 * sin(2.0 * phase) + 0.10 * sin(3.0 * phase) + 0.04 * sin(4.0 * phase)
                        }
                        pcm[i] = (wave * fade * 0.58 * Short.MAX_VALUE)
                            .toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                            .toShort()
                        phase += phaseInc
                        if (phase >= 2.0 * PI) phase -= 2.0 * PI
                        totalSamples++
                    }
                    track.write(pcm, 0, chunkSize)
                }
            } finally {
                runCatching {
                    if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                        track.stop()
                    }
                    track.release()
                }
            }
        }
    }

    fun stop() {
        playJob?.cancel()
        playJob = null
    }
}
