package com.fernando.wearguitar.tuner

import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt

enum class InstrumentTimbre {
    PLUCKED_ELECTRIC,
    PLUCKED_WARM,
    PLUCKED_BRIGHT,
    BASS_DEEP,
    BOWED_STRING
}

enum class Instrument(
    val id: String,
    val displayName: String,
    val shortName: String,
    val subtitle: String,
    val minFrequencyHz: Double,
    val maxFrequencyHz: Double,
    val timbre: InstrumentTimbre
) {
    ELECTRIC_GUITAR(
        id = "electric_guitar",
        displayName = "Electric Guitar",
        shortName = "Electric",
        subtitle = "6 & 7-string",
        minFrequencyHz = 55.0,
        maxFrequencyHz = 1200.0,
        timbre = InstrumentTimbre.PLUCKED_ELECTRIC
    ),
    ACOUSTIC_GUITAR(
        id = "acoustic_guitar",
        displayName = "Acoustic Guitar",
        shortName = "Acoustic",
        subtitle = "6-string",
        minFrequencyHz = 55.0,
        maxFrequencyHz = 1200.0,
        timbre = InstrumentTimbre.PLUCKED_WARM
    ),
    BASS(
        id = "bass",
        displayName = "Bass Guitar",
        shortName = "Bass",
        subtitle = "4 & 5-string",
        minFrequencyHz = 27.5,
        maxFrequencyHz = 480.0,
        timbre = InstrumentTimbre.BASS_DEEP
    ),
    UKULELE(
        id = "ukulele",
        displayName = "Ukulele",
        shortName = "Ukulele",
        subtitle = "4-string",
        minFrequencyHz = 110.0,
        maxFrequencyHz = 1400.0,
        timbre = InstrumentTimbre.PLUCKED_BRIGHT
    ),
    BANJO(
        id = "banjo",
        displayName = "Banjo",
        shortName = "Banjo",
        subtitle = "4 & 5-string",
        minFrequencyHz = 100.0,
        maxFrequencyHz = 1400.0,
        timbre = InstrumentTimbre.PLUCKED_BRIGHT
    ),
    CAVAQUINHO(
        id = "cavaquinho",
        displayName = "Cavaquinho",
        shortName = "Cavaquinho",
        subtitle = "4-string",
        minFrequencyHz = 180.0,
        maxFrequencyHz = 1500.0,
        timbre = InstrumentTimbre.PLUCKED_BRIGHT
    ),
    VIOLA_CAIPIRA(
        id = "viola_caipira",
        displayName = "Viola Caipira",
        shortName = "Viola Caipira",
        subtitle = "10-string (5 courses)",
        minFrequencyHz = 80.0,
        maxFrequencyHz = 1400.0,
        timbre = InstrumentTimbre.PLUCKED_WARM
    ),
    CLASSICAL_VIOLA(
        id = "classical_viola",
        displayName = "Classical Viola",
        shortName = "Viola",
        subtitle = "4-string bowed",
        minFrequencyHz = 100.0,
        maxFrequencyHz = 1400.0,
        timbre = InstrumentTimbre.BOWED_STRING
    ),
    VIOLIN(
        id = "violin",
        displayName = "Violin",
        shortName = "Violin",
        subtitle = "4-string bowed",
        minFrequencyHz = 160.0,
        maxFrequencyHz = 1600.0,
        timbre = InstrumentTimbre.BOWED_STRING
    ),
    MANDOLIN(
        id = "mandolin",
        displayName = "Mandolin",
        shortName = "Mandolin",
        subtitle = "8-string (4 courses)",
        minFrequencyHz = 160.0,
        maxFrequencyHz = 1600.0,
        timbre = InstrumentTimbre.PLUCKED_BRIGHT
    ),
    CELLO(
        id = "cello",
        displayName = "Cello",
        shortName = "Cello",
        subtitle = "4-string bowed",
        minFrequencyHz = 55.0,
        maxFrequencyHz = 1000.0,
        timbre = InstrumentTimbre.BOWED_STRING
    ),
    CHROMATIC(
        id = "chromatic",
        displayName = "Chromatic",
        shortName = "Chromatic",
        subtitle = "All 12 notes",
        minFrequencyHz = 27.5,
        maxFrequencyHz = 1600.0,
        timbre = InstrumentTimbre.PLUCKED_WARM
    );

    companion object {
        fun byId(id: String): Instrument = entries.firstOrNull { it.id == id } ?: ELECTRIC_GUITAR
    }
}

data class InstrumentString(
    val number: Int,          // Highest number (thickest / top position) down to 1 (thinnest)
    val noteName: String,     // e.g. "E", "Eb", "F#"
    val octave: Int,          // e.g. 1, 2, 3, 4, 5
    val frequencyHz: Double,
    val shortLabel: String = noteName
)

data class InstrumentTuning(
    val id: String,
    val instrument: Instrument,
    val name: String,
    val subtitle: String,
    val strings: List<InstrumentString>,
    val isChromatic: Boolean = false
)

// Compatibility aliases for existing call sites
typealias GuitarString = InstrumentString
typealias GuitarTuning = InstrumentTuning

data class PitchMatch(
    val detectedHz: Double,
    val targetNoteName: String,
    val targetOctave: Int,
    val targetHz: Double,
    val centsOff: Double,
    val matchedString: InstrumentString? = null
) {
    val isInTune: Boolean get() = abs(centsOff) <= IN_TUNE_THRESHOLD_CENTS

    companion object {
        const val IN_TUNE_THRESHOLD_CENTS = 5.0
    }
}

object TuningPresets {
    // Equal temperament (A4 = 440 Hz)
    private val NOTE_NAMES = arrayOf(
        "C", "C#", "D", "Eb", "E", "F", "F#", "G", "Ab", "A", "Bb", "B"
    )

    fun midiToFrequency(midi: Int): Double =
        440.0 * 2.0.pow((midi - 69) / 12.0)

    private fun s(
        number: Int,
        noteName: String,
        octave: Int,
        midi: Int,
        shortLabel: String = noteName
    ): InstrumentString =
        InstrumentString(
            number = number,
            noteName = noteName,
            octave = octave,
            frequencyHz = midiToFrequency(midi),
            shortLabel = shortLabel
        )

    val ALL: List<InstrumentTuning> = listOf(
        // --- Electric Guitar ---
        InstrumentTuning(
            id = "standard",
            instrument = Instrument.ELECTRIC_GUITAR,
            name = "Standard",
            subtitle = "E A D G B e",
            strings = listOf(
                s(6, "E", 2, 40, "E"),
                s(5, "A", 2, 45, "A"),
                s(4, "D", 3, 50, "D"),
                s(3, "G", 3, 55, "G"),
                s(2, "B", 3, 59, "B"),
                s(1, "E", 4, 64, "e")
            )
        ),
        InstrumentTuning(
            id = "drop_d",
            instrument = Instrument.ELECTRIC_GUITAR,
            name = "Drop D",
            subtitle = "D A D G B e",
            strings = listOf(
                s(6, "D", 2, 38, "D"),
                s(5, "A", 2, 45, "A"),
                s(4, "D", 3, 50, "D"),
                s(3, "G", 3, 55, "G"),
                s(2, "B", 3, 59, "B"),
                s(1, "E", 4, 64, "e")
            )
        ),
        InstrumentTuning(
            id = "eb_standard",
            instrument = Instrument.ELECTRIC_GUITAR,
            name = "Eb (Half-Step Down)",
            subtitle = "Eb Ab Db Gb Bb eb",
            strings = listOf(
                s(6, "Eb", 2, 39, "Eb"),
                s(5, "Ab", 2, 44, "Ab"),
                s(4, "Db", 3, 49, "Db"),
                s(3, "Gb", 3, 54, "Gb"),
                s(2, "Bb", 3, 58, "Bb"),
                s(1, "Eb", 4, 63, "eb")
            )
        ),
        InstrumentTuning(
            id = "d_standard",
            instrument = Instrument.ELECTRIC_GUITAR,
            name = "D Standard",
            subtitle = "D G C F A d",
            strings = listOf(
                s(6, "D", 2, 38, "D"),
                s(5, "G", 2, 43, "G"),
                s(4, "C", 3, 48, "C"),
                s(3, "F", 3, 53, "F"),
                s(2, "A", 3, 57, "A"),
                s(1, "D", 4, 62, "d")
            )
        ),
        InstrumentTuning(
            id = "drop_c",
            instrument = Instrument.ELECTRIC_GUITAR,
            name = "Drop C",
            subtitle = "C G C F A d",
            strings = listOf(
                s(6, "C", 2, 36, "C"),
                s(5, "G", 2, 43, "G"),
                s(4, "C", 3, 48, "C"),
                s(3, "F", 3, 53, "F"),
                s(2, "A", 3, 57, "A"),
                s(1, "D", 4, 62, "d")
            )
        ),
        InstrumentTuning(
            id = "electric_7_standard",
            instrument = Instrument.ELECTRIC_GUITAR,
            name = "7-String Standard",
            subtitle = "B E A D G B e",
            strings = listOf(
                s(7, "B", 1, 35, "B"),
                s(6, "E", 2, 40, "E"),
                s(5, "A", 2, 45, "A"),
                s(4, "D", 3, 50, "D"),
                s(3, "G", 3, 55, "G"),
                s(2, "B", 3, 59, "b"),
                s(1, "E", 4, 64, "e")
            )
        ),

        // --- Acoustic Guitar ---
        InstrumentTuning(
            id = "acoustic_standard",
            instrument = Instrument.ACOUSTIC_GUITAR,
            name = "Standard",
            subtitle = "E A D G B e",
            strings = listOf(
                s(6, "E", 2, 40, "E"),
                s(5, "A", 2, 45, "A"),
                s(4, "D", 3, 50, "D"),
                s(3, "G", 3, 55, "G"),
                s(2, "B", 3, 59, "B"),
                s(1, "E", 4, 64, "e")
            )
        ),
        InstrumentTuning(
            id = "acoustic_drop_d",
            instrument = Instrument.ACOUSTIC_GUITAR,
            name = "Drop D",
            subtitle = "D A D G B e",
            strings = listOf(
                s(6, "D", 2, 38, "D"),
                s(5, "A", 2, 45, "A"),
                s(4, "D", 3, 50, "D"),
                s(3, "G", 3, 55, "G"),
                s(2, "B", 3, 59, "B"),
                s(1, "E", 4, 64, "e")
            )
        ),
        InstrumentTuning(
            id = "open_g",
            instrument = Instrument.ACOUSTIC_GUITAR,
            name = "Open G",
            subtitle = "D G D G B d",
            strings = listOf(
                s(6, "D", 2, 38, "D"),
                s(5, "G", 2, 43, "G"),
                s(4, "D", 3, 50, "D"),
                s(3, "G", 3, 55, "G"),
                s(2, "B", 3, 59, "B"),
                s(1, "D", 4, 62, "d")
            )
        ),
        InstrumentTuning(
            id = "open_d",
            instrument = Instrument.ACOUSTIC_GUITAR,
            name = "Open D",
            subtitle = "D A D F# A d",
            strings = listOf(
                s(6, "D", 2, 38, "D"),
                s(5, "A", 2, 45, "A"),
                s(4, "D", 3, 50, "D"),
                s(3, "F#", 3, 54, "F#"),
                s(2, "A", 3, 57, "A"),
                s(1, "D", 4, 62, "d")
            )
        ),
        InstrumentTuning(
            id = "dadgad",
            instrument = Instrument.ACOUSTIC_GUITAR,
            name = "DADGAD",
            subtitle = "D A D G A d",
            strings = listOf(
                s(6, "D", 2, 38, "D"),
                s(5, "A", 2, 45, "A"),
                s(4, "D", 3, 50, "D"),
                s(3, "G", 3, 55, "G"),
                s(2, "A", 3, 57, "A"),
                s(1, "D", 4, 62, "d")
            )
        ),
        InstrumentTuning(
            id = "open_c",
            instrument = Instrument.ACOUSTIC_GUITAR,
            name = "Open C",
            subtitle = "C G C G C e",
            strings = listOf(
                s(6, "C", 2, 36, "C"),
                s(5, "G", 2, 43, "G"),
                s(4, "C", 3, 48, "C"),
                s(3, "G", 3, 55, "G"),
                s(2, "C", 4, 60, "c"),
                s(1, "E", 4, 64, "e")
            )
        ),

        // --- Bass Guitar ---
        InstrumentTuning(
            id = "bass_4_standard",
            instrument = Instrument.BASS,
            name = "4-String Standard",
            subtitle = "E1 A1 D2 G2",
            strings = listOf(
                s(4, "E", 1, 28, "E"),
                s(3, "A", 1, 33, "A"),
                s(2, "D", 2, 38, "D"),
                s(1, "G", 2, 43, "G")
            )
        ),
        InstrumentTuning(
            id = "bass_4_drop_d",
            instrument = Instrument.BASS,
            name = "4-String Drop D",
            subtitle = "D1 A1 D2 G2",
            strings = listOf(
                s(4, "D", 1, 26, "D"),
                s(3, "A", 1, 33, "A"),
                s(2, "D", 2, 38, "d"),
                s(1, "G", 2, 43, "G")
            )
        ),
        InstrumentTuning(
            id = "bass_4_eb",
            instrument = Instrument.BASS,
            name = "4-String Eb (Half-Step)",
            subtitle = "Eb1 Ab1 Db2 Gb2",
            strings = listOf(
                s(4, "Eb", 1, 27, "Eb"),
                s(3, "Ab", 1, 32, "Ab"),
                s(2, "Db", 2, 37, "Db"),
                s(1, "Gb", 2, 42, "Gb")
            )
        ),
        InstrumentTuning(
            id = "bass_5_standard",
            instrument = Instrument.BASS,
            name = "5-String Standard",
            subtitle = "B0 E1 A1 D2 G2",
            strings = listOf(
                s(5, "B", 0, 23, "B"),
                s(4, "E", 1, 28, "E"),
                s(3, "A", 1, 33, "A"),
                s(2, "D", 2, 38, "D"),
                s(1, "G", 2, 43, "G")
            )
        ),

        // --- Ukulele ---
        InstrumentTuning(
            id = "ukulele_standard",
            instrument = Instrument.UKULELE,
            name = "Standard (High-G)",
            subtitle = "G4 C4 E4 A4",
            strings = listOf(
                s(4, "G", 4, 67, "G"),
                s(3, "C", 4, 60, "C"),
                s(2, "E", 4, 64, "E"),
                s(1, "A", 4, 69, "A")
            )
        ),
        InstrumentTuning(
            id = "ukulele_low_g",
            instrument = Instrument.UKULELE,
            name = "Low-G",
            subtitle = "G3 C4 E4 A4",
            strings = listOf(
                s(4, "G", 3, 55, "G"),
                s(3, "C", 4, 60, "C"),
                s(2, "E", 4, 64, "E"),
                s(1, "A", 4, 69, "A")
            )
        ),
        InstrumentTuning(
            id = "ukulele_baritone",
            instrument = Instrument.UKULELE,
            name = "Baritone",
            subtitle = "D3 G3 B3 E4",
            strings = listOf(
                s(4, "D", 3, 50, "D"),
                s(3, "G", 3, 55, "G"),
                s(2, "B", 3, 59, "B"),
                s(1, "E", 4, 64, "E")
            )
        ),
        InstrumentTuning(
            id = "ukulele_d_tuning",
            instrument = Instrument.UKULELE,
            name = "D Tuning (Traditional)",
            subtitle = "A4 D4 F#4 B4",
            strings = listOf(
                s(4, "A", 4, 69, "A"),
                s(3, "D", 4, 62, "D"),
                s(2, "F#", 4, 66, "F#"),
                s(1, "B", 4, 71, "B")
            )
        ),

        // --- Banjo ---
        InstrumentTuning(
            id = "banjo_open_g",
            instrument = Instrument.BANJO,
            name = "5-String Open G",
            subtitle = "g4 D3 G3 B3 D4",
            strings = listOf(
                s(5, "G", 4, 67, "g"),
                s(4, "D", 3, 50, "D"),
                s(3, "G", 3, 55, "G"),
                s(2, "B", 3, 59, "B"),
                s(1, "D", 4, 62, "d")
            )
        ),
        InstrumentTuning(
            id = "banjo_double_c",
            instrument = Instrument.BANJO,
            name = "5-String Double C",
            subtitle = "g4 C3 G3 C4 D4",
            strings = listOf(
                s(5, "G", 4, 67, "g"),
                s(4, "C", 3, 48, "C"),
                s(3, "G", 3, 55, "G"),
                s(2, "C", 4, 60, "c"),
                s(1, "D", 4, 62, "d")
            )
        ),
        InstrumentTuning(
            id = "banjo_open_d",
            instrument = Instrument.BANJO,
            name = "5-String Open D",
            subtitle = "f#4 D3 F#3 A3 D4",
            strings = listOf(
                s(5, "F#", 4, 66, "f#"),
                s(4, "D", 3, 50, "D"),
                s(3, "F#", 3, 54, "F#"),
                s(2, "A", 3, 57, "A"),
                s(1, "D", 4, 62, "d")
            )
        ),
        InstrumentTuning(
            id = "banjo_tenor",
            instrument = Instrument.BANJO,
            name = "4-String Tenor (Jazz)",
            subtitle = "C3 G3 D4 A4",
            strings = listOf(
                s(4, "C", 3, 48, "C"),
                s(3, "G", 3, 55, "G"),
                s(2, "D", 4, 62, "D"),
                s(1, "A", 4, 69, "A")
            )
        ),

        // --- Cavaquinho ---
        InstrumentTuning(
            id = "cavaquinho_br",
            instrument = Instrument.CAVAQUINHO,
            name = "Brazilian Standard",
            subtitle = "D4 G4 B4 D5",
            strings = listOf(
                s(4, "D", 4, 62, "D"),
                s(3, "G", 4, 67, "G"),
                s(2, "B", 4, 71, "B"),
                s(1, "D", 5, 74, "d")
            )
        ),
        InstrumentTuning(
            id = "cavaquinho_pt",
            instrument = Instrument.CAVAQUINHO,
            name = "Portuguese Standard",
            subtitle = "D4 G4 B4 E5",
            strings = listOf(
                s(4, "D", 4, 62, "D"),
                s(3, "G", 4, 67, "G"),
                s(2, "B", 4, 71, "B"),
                s(1, "E", 5, 76, "e")
            )
        ),
        InstrumentTuning(
            id = "cavaquinho_c",
            instrument = Instrument.CAVAQUINHO,
            name = "C Tuning (Minho)",
            subtitle = "C4 G4 A4 D5",
            strings = listOf(
                s(4, "C", 4, 60, "C"),
                s(3, "G", 4, 67, "G"),
                s(2, "A", 4, 69, "A"),
                s(1, "D", 5, 74, "d")
            )
        ),

        // --- Viola Caipira (10-string / 5 courses) ---
        InstrumentTuning(
            id = "viola_caipira_cebolao_d",
            instrument = Instrument.VIOLA_CAIPIRA,
            name = "Cebolao in D",
            subtitle = "A2 D3 F#3 A3 D4",
            strings = listOf(
                s(5, "A", 2, 45, "A"),
                s(4, "D", 3, 50, "D"),
                s(3, "F#", 3, 54, "F#"),
                s(2, "A", 3, 57, "a"),
                s(1, "D", 4, 62, "d")
            )
        ),
        InstrumentTuning(
            id = "viola_caipira_cebolao_e",
            instrument = Instrument.VIOLA_CAIPIRA,
            name = "Cebolao in E",
            subtitle = "B2 E3 G#3 B3 E4",
            strings = listOf(
                s(5, "B", 2, 47, "B"),
                s(4, "E", 3, 52, "E"),
                s(3, "G#", 3, 56, "G#"),
                s(2, "B", 3, 59, "b"),
                s(1, "E", 4, 64, "e")
            )
        ),
        InstrumentTuning(
            id = "viola_caipira_rio_abaixo",
            instrument = Instrument.VIOLA_CAIPIRA,
            name = "Rio Abaixo (Open G)",
            subtitle = "G2 D3 G3 B3 D4",
            strings = listOf(
                s(5, "G", 2, 43, "G"),
                s(4, "D", 3, 50, "D"),
                s(3, "G", 3, 55, "g"),
                s(2, "B", 3, 59, "B"),
                s(1, "D", 4, 62, "d")
            )
        ),

        // --- Classical Viola ---
        InstrumentTuning(
            id = "classical_viola_standard",
            instrument = Instrument.CLASSICAL_VIOLA,
            name = "Standard",
            subtitle = "C3 G3 D4 A4",
            strings = listOf(
                s(4, "C", 3, 48, "C"),
                s(3, "G", 3, 55, "G"),
                s(2, "D", 4, 62, "D"),
                s(1, "A", 4, 69, "A")
            )
        ),

        // --- Violin ---
        InstrumentTuning(
            id = "violin_standard",
            instrument = Instrument.VIOLIN,
            name = "Standard",
            subtitle = "G3 D4 A4 E5",
            strings = listOf(
                s(4, "G", 3, 55, "G"),
                s(3, "D", 4, 62, "D"),
                s(2, "A", 4, 69, "A"),
                s(1, "E", 5, 76, "E")
            )
        ),

        // --- Mandolin ---
        InstrumentTuning(
            id = "mandolin_standard",
            instrument = Instrument.MANDOLIN,
            name = "Standard (4 Courses)",
            subtitle = "G3 D4 A4 E5",
            strings = listOf(
                s(4, "G", 3, 55, "G"),
                s(3, "D", 4, 62, "D"),
                s(2, "A", 4, 69, "A"),
                s(1, "E", 5, 76, "E")
            )
        ),

        // --- Cello ---
        InstrumentTuning(
            id = "cello_standard",
            instrument = Instrument.CELLO,
            name = "Standard",
            subtitle = "C2 G2 D3 A3",
            strings = listOf(
                s(4, "C", 2, 36, "C"),
                s(3, "G", 2, 43, "G"),
                s(2, "D", 3, 50, "D"),
                s(1, "A", 3, 57, "A")
            )
        ),

        // --- Chromatic ---
        InstrumentTuning(
            id = "chromatic",
            instrument = Instrument.CHROMATIC,
            name = "Chromatic",
            subtitle = "All 12 notes (28–1600 Hz)",
            strings = emptyList(),
            isChromatic = true
        )
    )

    val INSTRUMENTS: List<Instrument> = Instrument.entries

    fun forInstrument(instrument: Instrument): List<InstrumentTuning> =
        ALL.filter { it.instrument == instrument }

    fun defaultForInstrument(instrument: Instrument): InstrumentTuning =
        forInstrument(instrument).firstOrNull() ?: ALL.first()

    fun byId(id: String): InstrumentTuning = ALL.firstOrNull { it.id == id } ?: ALL.first()

    fun centsDifference(detectedHz: Double, targetHz: Double): Double =
        1200.0 * (ln(detectedHz / targetHz) / ln(2.0))

    fun match(
        frequencyHz: Double,
        tuning: InstrumentTuning,
        lockedString: InstrumentString? = null
    ): PitchMatch {
        if (lockedString != null) {
            return PitchMatch(
                detectedHz = frequencyHz,
                targetNoteName = lockedString.noteName,
                targetOctave = lockedString.octave,
                targetHz = lockedString.frequencyHz,
                centsOff = centsDifference(frequencyHz, lockedString.frequencyHz),
                matchedString = lockedString
            )
        }

        if (tuning.isChromatic || tuning.strings.isEmpty()) {
            val exactMidi = 69.0 + 12.0 * (ln(frequencyHz / 440.0) / ln(2.0))
            val nearestMidi = exactMidi.roundToInt()
            val noteIndex = ((nearestMidi % 12) + 12) % 12
            val octave = (nearestMidi / 12) - 1
            val targetHz = midiToFrequency(nearestMidi)
            return PitchMatch(
                detectedHz = frequencyHz,
                targetNoteName = NOTE_NAMES[noteIndex],
                targetOctave = octave,
                targetHz = targetHz,
                centsOff = centsDifference(frequencyHz, targetHz),
                matchedString = null
            )
        }

        val closest = tuning.strings.minBy { str ->
            abs(centsDifference(frequencyHz, str.frequencyHz))
        }
        return PitchMatch(
            detectedHz = frequencyHz,
            targetNoteName = closest.noteName,
            targetOctave = closest.octave,
            targetHz = closest.frequencyHz,
            centsOff = centsDifference(frequencyHz, closest.frequencyHz),
            matchedString = closest
        )
    }
}
