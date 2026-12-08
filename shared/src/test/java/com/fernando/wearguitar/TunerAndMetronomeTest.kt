package com.fernando.wearguitar

import com.fernando.wearguitar.metronome.MetronomeTiming
import com.fernando.wearguitar.tuner.Instrument
import com.fernando.wearguitar.tuner.TuningPresets
import com.fernando.wearguitar.tuner.YinPitchDetector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sin

class TunerAndMetronomeTest {

    private val sampleRate = 44100

    private fun synthesizeStringWave(freqHz: Double, numSamples: Int = 4096): FloatArray {
        return FloatArray(numSamples) { i ->
            val t = i.toDouble() / sampleRate
            // Fundamental + 2nd & 3rd string-like harmonics
            (0.60 * sin(2.0 * PI * freqHz * t) +
                0.28 * sin(2.0 * PI * 2.0 * freqHz * t) +
                0.12 * sin(2.0 * PI * 3.0 * freqHz * t)).toFloat()
        }
    }

    @Test
    fun yinDetectsEveryInstrumentAndTuningPresetAccurately() {
        val nonChromaticTunings = TuningPresets.ALL.filter { !it.isChromatic }
        assertTrue("Expected at least 30 instrument tunings", nonChromaticTunings.size >= 30)

        for (tuning in nonChromaticTunings) {
            val detector = YinPitchDetector(
                sampleRate = sampleRate,
                minFrequencyHz = tuning.instrument.minFrequencyHz,
                maxFrequencyHz = tuning.instrument.maxFrequencyHz
            )
            for (string in tuning.strings) {
                val samples = synthesizeStringWave(string.frequencyHz)
                val result = detector.detect(samples)
                assertNotNull(
                    "Expected pitch for ${tuning.instrument.displayName} / ${tuning.name} string ${string.number} (${string.noteName}${string.octave} = ${string.frequencyHz} Hz)",
                    result
                )

                val centsError = abs(TuningPresets.centsDifference(result!!.frequencyHz, string.frequencyHz))
                assertTrue(
                    "Expected < 3 cents error for ${tuning.instrument.displayName} ${tuning.name} ${string.noteName}${string.octave}, got $centsError cents (detected ${result.frequencyHz} vs ${string.frequencyHz})",
                    centsError < 3.0
                )

                val match = TuningPresets.match(result.frequencyHz, tuning)
                assertEquals(
                    "Matched wrong string for ${tuning.instrument.displayName} ${tuning.name}",
                    string.number,
                    match.matchedString?.number
                )
                assertTrue("Expected in-tune match for ${string.noteName}${string.octave}", match.isInTune)
            }
        }
    }

    @Test
    fun yinDetectsFiveStringBassLowB0AndFourStringLowE1() {
        val bassDetector = YinPitchDetector(
            sampleRate = sampleRate,
            minFrequencyHz = Instrument.BASS.minFrequencyHz,
            maxFrequencyHz = Instrument.BASS.maxFrequencyHz
        )
        val bass5 = TuningPresets.byId("bass_5_standard")
        val lowB0 = bass5.strings.first() // B0 (~30.87 Hz)
        val resultB0 = bassDetector.detect(synthesizeStringWave(lowB0.frequencyHz))
        assertNotNull("Expected detection for 5-string bass B0", resultB0)
        val matchB0 = TuningPresets.match(resultB0!!.frequencyHz, bass5)
        assertEquals("B", matchB0.targetNoteName)
        assertEquals(0, matchB0.targetOctave)
        assertTrue("Expected B0 in tune, got ${matchB0.centsOff}c", matchB0.isInTune)

        val bass4 = TuningPresets.byId("bass_4_standard")
        val lowE1 = bass4.strings.first() // E1 (~41.20 Hz)
        val resultE1 = bassDetector.detect(synthesizeStringWave(lowE1.frequencyHz))
        assertNotNull("Expected detection for 4-string bass E1", resultE1)
        val matchE1 = TuningPresets.match(resultE1!!.frequencyHz, bass4)
        assertEquals("E", matchE1.targetNoteName)
        assertEquals(1, matchE1.targetOctave)
        assertTrue("Expected E1 in tune, got ${matchE1.centsOff}c", matchE1.isInTune)
    }

    @Test
    fun yinDetectsLowDropCAndFlatSharpCents() {
        val detector = YinPitchDetector(
            sampleRate = sampleRate,
            minFrequencyHz = Instrument.ELECTRIC_GUITAR.minFrequencyHz,
            maxFrequencyHz = Instrument.ELECTRIC_GUITAR.maxFrequencyHz
        )
        val dropC = TuningPresets.byId("drop_c")
        val lowC = dropC.strings.first() // C2 (~65.41 Hz)
        // Simulate 15 cents flat
        val flatFreq = lowC.frequencyHz * 2.0.pow(-15.0 / 1200.0)
        val result = detector.detect(synthesizeStringWave(flatFreq))
        assertNotNull(result)

        val match = TuningPresets.match(result!!.frequencyHz, dropC)
        assertEquals("C", match.targetNoteName)
        assertEquals(2, match.targetOctave)
        assertFalse(match.isInTune)
        assertEquals(-15.0, match.centsOff, 2.5)
    }

    @Test
    fun yinIgnoresSilence() {
        val detector = YinPitchDetector(sampleRate = sampleRate)
        val silence = FloatArray(4096) { 0f }
        assertNull(detector.detect(silence))
    }

    @Test
    fun chromaticModeMatchesFullMultiInstrumentRange() {
        val chromatic = TuningPresets.byId("chromatic")
        val detector = YinPitchDetector(
            sampleRate = sampleRate,
            minFrequencyHz = Instrument.CHROMATIC.minFrequencyHz,
            maxFrequencyHz = Instrument.CHROMATIC.maxFrequencyHz
        )
        val referencePoints = listOf(
            Triple(41.2034, "E", 1),   // Bass E1
            Triple(196.0, "G", 3),     // Violin / Guitar G3
            Triple(440.0, "A", 4),     // Concert A4 / Ukulele A4
            Triple(587.3295, "D", 5),  // Cavaquinho high D5
            Triple(659.2551, "E", 5)   // Violin / Mandolin / PT Cavaquinho E5
        )
        for ((freq, expectedNote, expectedOctave) in referencePoints) {
            val res = detector.detect(synthesizeStringWave(freq))
            assertNotNull("Expected chromatic detection at $freq Hz", res)
            val match = TuningPresets.match(res!!.frequencyHz, chromatic)
            assertEquals(expectedNote, match.targetNoteName)
            assertEquals(expectedOctave, match.targetOctave)
            assertTrue("Expected in tune at $freq Hz, got ${match.centsOff}c", match.isInTune)
            assertNull(match.matchedString)
        }
    }

    @Test
    fun allInstrumentsHaveAtLeastOneTuningAndUniqueIds() {
        val ids = TuningPresets.ALL.map { it.id }
        assertEquals("Tuning IDs must be unique", ids.size, ids.toSet().size)

        for (instrument in TuningPresets.INSTRUMENTS) {
            val tunings = TuningPresets.forInstrument(instrument)
            assertTrue("Expected at least one tuning for ${instrument.displayName}", tunings.isNotEmpty())
        }
    }

    @Test
    fun metronomeTimingAndTapTempoAreExact() {
        // 120 BPM quarter notes at 44100 Hz = 22050 samples per beat
        assertEquals(22050, MetronomeTiming.samplesPerPulse(bpm = 120, pulsesPerBeat = 1, sampleRate = 44100))
        // 120 BPM eighth notes = 11025 samples per pulse
        assertEquals(11025, MetronomeTiming.samplesPerPulse(bpm = 120, pulsesPerBeat = 2, sampleRate = 44100))
        // Tap tempo every 500ms = 120 BPM
        assertEquals(120, MetronomeTiming.calculateTapTempo(listOf(1000L, 1500L, 2000L, 2500L)))
        // Single tap returns null
        assertNull(MetronomeTiming.calculateTapTempo(listOf(1000L)))
    }
}
