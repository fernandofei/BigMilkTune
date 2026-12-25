package com.fernando.wearguitar.tuner

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs

data class TunerAudioReading(
    val frequencyHz: Double? = null,
    val confidence: Double = 0.0,
    val rms: Double = 0.0,
    val isListening: Boolean = false,
    val error: String? = null
)

class TunerEngine {
    private val sampleRate = 44100
    private val windowSize = 4096
    private val hopSize = 1024

    @Volatile
    private var minFrequencyHz: Double = 55.0

    @Volatile
    private var maxFrequencyHz: Double = 1200.0

    @Volatile
    private var sensitivity: Float = 0.55f

    @Volatile
    private var minConfidence: Double = 0.65

    @Volatile
    private var detector = buildDetector(55.0, 1200.0, 0.55f)

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var captureJob: Job? = null

    private val _reading = MutableStateFlow(TunerAudioReading())
    val reading: StateFlow<TunerAudioReading> = _reading.asStateFlow()

    private fun buildDetector(minHz: Double, maxHz: Double, sens: Float): YinPitchDetector {
        val s = sens.coerceIn(0f, 1f).toDouble()
        val minRms = 0.015 * Math.pow(0.0006 / 0.015, s)
        val threshold = 0.14 + (0.25 - 0.14) * s
        minConfidence = 0.78 - (0.78 - 0.55) * s
        return YinPitchDetector(
            sampleRate = sampleRate,
            minFrequencyHz = minHz,
            maxFrequencyHz = maxHz,
            threshold = threshold,
            minRms = minRms
        )
    }

    fun setFrequencyRange(minHz: Double, maxHz: Double) {
        minFrequencyHz = minHz
        maxFrequencyHz = maxHz
        detector = buildDetector(minHz, maxHz, sensitivity)
    }

    fun setSensitivity(value: Float) {
        sensitivity = value.coerceIn(0f, 1f)
        detector = buildDetector(minFrequencyHz, maxFrequencyHz, sensitivity)
    }

    @SuppressLint("MissingPermission")
    fun start() {
        if (captureJob?.isActive == true) return

        captureJob = scope.launch {
            val minBufBytes = AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            if (minBufBytes <= 0) {
                _reading.value = TunerAudioReading(error = "Microphone unavailable")
                return@launch
            }

            val bufferBytes = maxOf(minBufBytes * 2, windowSize * 2)
            val recorder = createRecorder(bufferBytes)
            if (recorder == null || recorder.state != AudioRecord.STATE_INITIALIZED) {
                recorder?.release()
                _reading.value = TunerAudioReading(error = "Mic startup error")
                return@launch
            }

            val ringBuffer = FloatArray(windowSize)
            val analysisBuffer = FloatArray(windowSize)
            val readChunk = ShortArray(hopSize)
            var ringPos = 0
            var filled = 0

            val recentFreqs = ArrayDeque<Double>(3)
            var smoothedFreq: Double? = null
            var lastValidTimestamp = 0L

            try {
                recorder.startRecording()
                _reading.value = TunerAudioReading(isListening = true)

                while (isActive) {
                    val readCount = recorder.read(readChunk, 0, readChunk.size)
                    if (readCount <= 0) continue

                    for (i in 0 until readCount) {
                        ringBuffer[ringPos] = readChunk[i] / 32768.0f
                        ringPos = (ringPos + 1) % windowSize
                    }
                    filled = (filled + readCount).coerceAtMost(windowSize)
                    if (filled < windowSize) continue

                    // Linearize ring buffer into analysisBuffer
                    val tailLen = windowSize - ringPos
                    System.arraycopy(ringBuffer, ringPos, analysisBuffer, 0, tailLen)
                    if (ringPos > 0) {
                        System.arraycopy(ringBuffer, 0, analysisBuffer, tailLen, ringPos)
                    }

                    val result = detector.detect(analysisBuffer)
                    val now = System.currentTimeMillis()

                    if (result != null && result.confidence >= minConfidence) {
                        if (recentFreqs.size == 3) recentFreqs.removeFirst()
                        recentFreqs.addLast(result.frequencyHz)

                        val medianFreq = medianOf(recentFreqs)
                        smoothedFreq = when {
                            smoothedFreq == null -> medianFreq
                            // Reset smoothing quickly when player switches to another string (> 1 semitone jump)
                            abs(TuningPresets.centsDifference(medianFreq, smoothedFreq!!)) > 80.0 -> medianFreq
                            else -> smoothedFreq!! * 0.65 + medianFreq * 0.35
                        }
                        lastValidTimestamp = now

                        _reading.value = TunerAudioReading(
                            frequencyHz = smoothedFreq,
                            confidence = result.confidence,
                            rms = result.rms,
                            isListening = true
                        )
                    } else if (now - lastValidTimestamp > 1400L) {
                        recentFreqs.clear()
                        smoothedFreq = null
                        _reading.value = TunerAudioReading(
                            frequencyHz = null,
                            confidence = 0.0,
                            rms = result?.rms ?: 0.0,
                            isListening = true
                        )
                    }
                }
            } catch (e: Exception) {
                _reading.value = TunerAudioReading(error = "Microphone stopped")
            } finally {
                runCatching {
                    if (recorder.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                        recorder.stop()
                    }
                    recorder.release()
                }
                _reading.value = TunerAudioReading(isListening = false)
            }
        }
    }

    fun stop() {
        captureJob?.cancel()
        captureJob = null
        _reading.value = TunerAudioReading(isListening = false)
    }

    @SuppressLint("MissingPermission")
    private fun createRecorder(bufferBytes: Int): AudioRecord? {
        val sources = intArrayOf(
            MediaRecorder.AudioSource.MIC,
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            MediaRecorder.AudioSource.UNPROCESSED
        )
        for (source in sources) {
            val candidate = runCatching {
                AudioRecord(
                    source,
                    sampleRate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    bufferBytes
                )
            }.getOrNull()
            if (candidate != null && candidate.state == AudioRecord.STATE_INITIALIZED) {
                return candidate
            }
            candidate?.release()
        }
        return null
    }

    private fun medianOf(values: ArrayDeque<Double>): Double {
        val sorted = values.sorted()
        return sorted[sorted.size / 2]
    }
}
