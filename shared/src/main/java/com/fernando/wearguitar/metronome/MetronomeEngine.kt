package com.fernando.wearguitar.metronome

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Sample-accurate Wear OS metronome audio & haptic engine.
 * Streams PCM frames directly to AudioTrack so timing never drifts even at high BPM.
 */
class MetronomeEngine(context: Context) {
    private val sampleRate = 44100
    private val chunkSize = 512 // ~11.6ms chunk for responsive BPM/option changes

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var playJob: Job? = null

    @Volatile
    private var config = MetronomeConfig()

    private val _beatState = MutableStateFlow(MetronomeBeatState())
    val beatState: StateFlow<MetronomeBeatState> = _beatState.asStateFlow()

    // Pre-synthesized 35ms click buffers per sound preset
    private val classicAccent = synthWoodblock(1320.0, 0.92)
    private val classicBeat = synthWoodblock(920.0, 0.72)
    private val classicSub = synthWoodblock(640.0, 0.42)

    private val clickAccent = synthClick(2200.0, 0.90)
    private val clickBeat = synthClick(1500.0, 0.68)
    private val clickSub = synthClick(1050.0, 0.38)

    private val drumAccent = synthRimshot(520.0, 0.92, noiseMix = 0.55)
    private val drumBeat = synthRimshot(360.0, 0.72, noiseMix = 0.38)
    private val drumSub = synthHiHat(0.36)

    private val silentClick = ShortArray(1)

    fun updateConfig(newConfig: MetronomeConfig) {
        config = newConfig
    }

    fun start(initialConfig: MetronomeConfig) {
        config = initialConfig
        if (playJob?.isActive == true) return

        playJob = scope.launch {
            val minBufBytes = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            val bufferBytes = maxOf(minBufBytes, chunkSize * 4)

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(bufferBytes)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            val outChunk = ShortArray(chunkSize)
            var samplesUntilNextPulse = 0
            var activeClick: ShortArray? = null
            var activeClickPos = 0

            var currentBeat = 0
            var currentSub = 0
            var pulseCounter = 0L

            try {
                track.play()
                _beatState.value = MetronomeBeatState(isPlaying = true, currentBeat = 1, currentSubBeat = 0)

                while (isActive) {
                    val cfg = config
                    val totalBeats = cfg.timeSignature.beatsPerMeasure
                    val subsPerBeat = cfg.subdivision.pulsesPerBeat
                    val samplesPerPulse = MetronomeTiming.samplesPerPulse(cfg.bpm, subsPerBeat, sampleRate)

                    for (i in 0 until chunkSize) {
                        if (samplesUntilNextPulse <= 0) {
                            val isMainBeat = currentSub == 0
                            if (isMainBeat) {
                                currentBeat = (currentBeat % totalBeats) + 1
                            }
                            val isAccent = isMainBeat && currentBeat == 1 && cfg.accentFirstBeat && totalBeats > 1

                            activeClick = selectSample(cfg.sound, isMainBeat, isAccent)
                            activeClickPos = 0
                            pulseCounter++

                            val beatSnapshot = currentBeat
                            val subSnapshot = currentSub
                            val countSnapshot = pulseCounter

                            _beatState.value = MetronomeBeatState(
                                isPlaying = true,
                                currentBeat = beatSnapshot,
                                currentSubBeat = subSnapshot,
                                pulseCounter = countSnapshot
                            )

                            if (isMainBeat && cfg.vibrateOnBeat) {
                                triggerHaptic(isAccent)
                            }

                            currentSub = (currentSub + 1) % subsPerBeat
                            samplesUntilNextPulse = samplesPerPulse
                        }

                        val clickBuf = activeClick
                        if (clickBuf != null && activeClickPos < clickBuf.size) {
                            outChunk[i] = clickBuf[activeClickPos++]
                        } else {
                            outChunk[i] = 0
                            activeClick = null
                        }

                        samplesUntilNextPulse--
                    }

                    val written = track.write(outChunk, 0, chunkSize)
                    if (written < 0) break
                }
            } finally {
                runCatching {
                    if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                        track.stop()
                    }
                    track.release()
                }
                _beatState.value = MetronomeBeatState(isPlaying = false, currentBeat = 0, currentSubBeat = 0)
            }
        }
    }

    fun stop() {
        playJob?.cancel()
        playJob = null
        _beatState.value = MetronomeBeatState(isPlaying = false, currentBeat = 0, currentSubBeat = 0)
    }

    private fun selectSample(sound: MetronomeSound, isMainBeat: Boolean, isAccent: Boolean): ShortArray {
        return when (sound) {
            MetronomeSound.CLASSIC -> when {
                isAccent -> classicAccent
                isMainBeat -> classicBeat
                else -> classicSub
            }
            MetronomeSound.CLICK -> when {
                isAccent -> clickAccent
                isMainBeat -> clickBeat
                else -> clickSub
            }
            MetronomeSound.DRUM -> when {
                isAccent -> drumAccent
                isMainBeat -> drumBeat
                else -> drumSub
            }
            MetronomeSound.SILENT -> silentClick
        }
    }

    private fun triggerHaptic(isAccent: Boolean) {
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        val durationMs = if (isAccent) 36L else 20L
        val amplitude = if (isAccent) 245 else 155
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(durationMs)
            }
        }
    }

    private fun synthWoodblock(freqHz: Double, volume: Double): ShortArray {
        val len = (sampleRate * 0.036).toInt()
        val buf = ShortArray(len)
        for (i in 0 until len) {
            val t = i.toDouble() / sampleRate
            val env = exp(-120.0 * t)
            val body = sin(2.0 * PI * freqHz * t) + 0.35 * sin(2.0 * PI * freqHz * 2.4 * t) * exp(-220.0 * t)
            buf[i] = (body * env * volume * Short.MAX_VALUE)
                .toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
        return buf
    }

    private fun synthClick(freqHz: Double, volume: Double): ShortArray {
        val len = (sampleRate * 0.020).toInt()
        val buf = ShortArray(len)
        for (i in 0 until len) {
            val t = i.toDouble() / sampleRate
            val env = exp(-260.0 * t)
            val body = sin(2.0 * PI * freqHz * t)
            buf[i] = (body * env * volume * Short.MAX_VALUE)
                .toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
        return buf
    }

    private fun synthRimshot(freqHz: Double, volume: Double, noiseMix: Double): ShortArray {
        val len = (sampleRate * 0.042).toInt()
        val buf = ShortArray(len)
        val rng = Random(42)
        for (i in 0 until len) {
            val t = i.toDouble() / sampleRate
            val tone = sin(2.0 * PI * freqHz * t) * exp(-95.0 * t)
            val snap = (rng.nextDouble() * 2.0 - 1.0) * exp(-180.0 * t)
            val mixed = (1.0 - noiseMix) * tone + noiseMix * snap
            buf[i] = (mixed * volume * Short.MAX_VALUE)
                .toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
        return buf
    }

    private fun synthHiHat(volume: Double): ShortArray {
        val len = (sampleRate * 0.025).toInt()
        val buf = ShortArray(len)
        val rng = Random(99)
        var prev = 0.0
        for (i in 0 until len) {
            val t = i.toDouble() / sampleRate
            val white = rng.nextDouble() * 2.0 - 1.0
            // Simple 1st-order high-pass filter for crisp hi-hat tick
            val hp = white - prev * 0.85
            prev = white
            val env = exp(-210.0 * t)
            buf[i] = (hp * env * volume * Short.MAX_VALUE)
                .toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
        return buf
    }
}
