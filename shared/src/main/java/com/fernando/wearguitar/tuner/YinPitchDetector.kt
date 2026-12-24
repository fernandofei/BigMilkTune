package com.fernando.wearguitar.tuner

import kotlin.math.abs
import kotlin.math.sqrt

data class YinPitchResult(
    val frequencyHz: Double,
    val confidence: Double,
    val rms: Double
)

/**
 * Pure Kotlin implementation of the YIN fundamental frequency estimator
 * (de Cheveigne & Kawahara, 2002), supporting multi-instrument string tuning
 * from 5-string bass (B0 ~ 30.87 Hz) up to violin / mandolin / cavaquinho (1600 Hz).
 */
class YinPitchDetector(
    private val sampleRate: Int = 44100,
    private val minFrequencyHz: Double = 27.5,
    private val maxFrequencyHz: Double = 1600.0,
    private val threshold: Double = 0.20,
    private val minRms: Double = 0.0015
) {
    /**
     * For bass-range instruments (maxFrequencyHz <= 600 Hz), 2x decimation cuts CPU cost by 4x
     * while acting as a gentle low-pass filter and preserving sub-cent accuracy via parabolic interpolation.
     */
    private val decimationFactor: Int = if (maxFrequencyHz <= 600.0 && sampleRate >= 44100) 2 else 1
    private val effectiveSampleRate: Int = sampleRate / decimationFactor

    private val minTau: Int = (effectiveSampleRate / maxFrequencyHz).toInt().coerceAtLeast(2)
    private val maxTau: Int = (effectiveSampleRate / minFrequencyHz).toInt()

    fun detect(samples: FloatArray): YinPitchResult? {
        // 1. Compute DC-removed RMS signal energy on original samples
        var mean = 0.0
        for (s in samples) mean += s
        mean /= samples.size

        var sumSq = 0.0
        for (i in samples.indices) {
            val centered = samples[i] - mean
            sumSq += centered * centered
        }
        val rms = sqrt(sumSq / samples.size)
        if (rms < minRms) return null

        val workSamples: FloatArray = if (decimationFactor == 2) {
            val decSize = samples.size / 2
            FloatArray(decSize) { i ->
                val idx = i * 2
                ((samples[idx] + samples[idx + 1]) * 0.5f) - mean.toFloat()
            }
        } else {
            samples
        }

        val halfSize = workSamples.size / 2
        if (halfSize <= maxTau) return null

        val limitTau = maxTau.coerceAtMost(halfSize - 1)
        val yinBuffer = DoubleArray(limitTau + 1)

        // 2. Difference function d(tau)
        for (tau in 1..limitTau) {
            var sum = 0.0
            for (i in 0 until halfSize) {
                val delta = workSamples[i] - workSamples[i + tau]
                sum += delta * delta
            }
            yinBuffer[tau] = sum
        }

        // 3. Cumulative mean normalized difference function d'(tau)
        yinBuffer[0] = 1.0
        var runningSum = 0.0
        for (tau in 1..limitTau) {
            runningSum += yinBuffer[tau]
            yinBuffer[tau] = if (runningSum == 0.0) 1.0 else yinBuffer[tau] * tau / runningSum
        }

        // 4. Absolute threshold search within active instrument pitch range
        var tauEstimate = -1
        var tau = minTau
        while (tau < limitTau) {
            if (yinBuffer[tau] < threshold) {
                while (tau + 1 < limitTau && yinBuffer[tau + 1] < yinBuffer[tau]) {
                    tau++
                }
                tauEstimate = tau
                break
            }
            tau++
        }

        // Fallback to global minimum if reasonably periodic
        if (tauEstimate == -1) {
            var bestTau = -1
            var bestVal = 0.35
            for (t in minTau until limitTau) {
                if (yinBuffer[t] < bestVal) {
                    bestVal = yinBuffer[t]
                    bestTau = t
                }
            }
            tauEstimate = bestTau
        }

        if (tauEstimate == -1) return null

        // 5. Parabolic interpolation for sub-sample precision
        val betterTau = parabolicInterpolation(yinBuffer, tauEstimate)
        val frequency = effectiveSampleRate / betterTau
        if (frequency < minFrequencyHz || frequency > maxFrequencyHz) return null

        val confidence = (1.0 - yinBuffer[tauEstimate]).coerceIn(0.0, 1.0)
        return YinPitchResult(
            frequencyHz = frequency,
            confidence = confidence,
            rms = rms
        )
    }

    private fun parabolicInterpolation(buffer: DoubleArray, tau: Int): Double {
        if (tau <= 0 || tau >= buffer.size - 1) return tau.toDouble()
        val s0 = buffer[tau - 1]
        val s1 = buffer[tau]
        val s2 = buffer[tau + 1]
        val denominator = 2.0 * (2.0 * s1 - s2 - s0)
        if (abs(denominator) < 1e-12) return tau.toDouble()
        val adjustment = (s2 - s0) / denominator
        return tau + adjustment.coerceIn(-1.0, 1.0)
    }
}
