package com.fernando.wearguitar

import android.app.Application
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import com.fernando.wearguitar.metronome.MetronomeBeatState
import com.fernando.wearguitar.metronome.MetronomeConfig
import com.fernando.wearguitar.metronome.MetronomeEngine
import com.fernando.wearguitar.metronome.MetronomeSound
import com.fernando.wearguitar.metronome.MetronomeTiming
import com.fernando.wearguitar.metronome.Subdivision
import com.fernando.wearguitar.metronome.TimeSignature
import com.fernando.wearguitar.tuner.Instrument
import com.fernando.wearguitar.tuner.InstrumentString
import com.fernando.wearguitar.tuner.InstrumentTuning
import com.fernando.wearguitar.tuner.PitchMatch
import com.fernando.wearguitar.tuner.ToneGenerator
import com.fernando.wearguitar.tuner.TunerAudioReading
import com.fernando.wearguitar.tuner.TunerEngine
import com.fernando.wearguitar.tuner.TuningPresets
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class TunerUiState(
    val selectedTuning: InstrumentTuning = TuningPresets.ALL.first(),
    val lockedString: InstrumentString? = null,
    val lastPlayedStringNumber: Int? = null,
    val toneRepeatIntervalSeconds: Int? = null,
    val micSensitivity: Float = 0.55f
) {
    val selectedInstrument: Instrument get() = selectedTuning.instrument
}

class WearGuitarViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = application.getSharedPreferences("wearguitar_prefs", Context.MODE_PRIVATE)

    private val tunerEngine = TunerEngine()
    private val toneGenerator = ToneGenerator()
    private val metronomeEngine = MetronomeEngine(application)

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (application.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        application.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    private val initialTuning = TuningPresets.byId(prefs.getString(KEY_TUNING, "standard") ?: "standard")
    private val initialSensitivity = prefs.getFloat(KEY_MIC_SENSITIVITY, 0.55f).coerceIn(0f, 1f)

    private val _tunerUiState = MutableStateFlow(
        TunerUiState(
            selectedTuning = initialTuning,
            micSensitivity = initialSensitivity
        )
    )
    val tunerUiState: StateFlow<TunerUiState> = _tunerUiState.asStateFlow()

    val tunerAudioReading: StateFlow<TunerAudioReading> = tunerEngine.reading

    private val _metronomeConfig = MutableStateFlow(loadMetronomeConfig())
    val metronomeConfig: StateFlow<MetronomeConfig> = _metronomeConfig.asStateFlow()

    val metronomeBeatState: StateFlow<MetronomeBeatState> = metronomeEngine.beatState

    private val tapTimestamps = mutableListOf<Long>()
    private var repeatJob: Job? = null

    init {
        tunerEngine.setSensitivity(initialSensitivity)
        tunerEngine.setFrequencyRange(
            initialTuning.instrument.minFrequencyHz,
            initialTuning.instrument.maxFrequencyHz
        )
    }

    fun setMicSensitivity(value: Float) {
        val clamped = value.coerceIn(0f, 1f)
        prefs.edit().putFloat(KEY_MIC_SENSITIVITY, clamped).apply()
        tunerEngine.setSensitivity(clamped)
        _tunerUiState.update { it.copy(micSensitivity = clamped) }
    }

    // --- Tuner controls ---

    fun startTuner() {
        stopMetronome()
        val instrument = _tunerUiState.value.selectedInstrument
        tunerEngine.setFrequencyRange(instrument.minFrequencyHz, instrument.maxFrequencyHz)
        tunerEngine.start()
    }

    fun stopTuner() {
        stopToneRepeat()
        tunerEngine.stop()
        toneGenerator.stop()
    }

    fun selectInstrument(instrument: Instrument) {
        if (_tunerUiState.value.selectedInstrument == instrument) return
        selectTuning(TuningPresets.defaultForInstrument(instrument))
    }

    fun selectTuning(tuning: InstrumentTuning) {
        stopToneRepeat()
        prefs.edit().putString(KEY_TUNING, tuning.id).apply()
        tunerEngine.setFrequencyRange(
            tuning.instrument.minFrequencyHz,
            tuning.instrument.maxFrequencyHz
        )
        _tunerUiState.update {
            it.copy(
                selectedTuning = tuning,
                lockedString = null,
                lastPlayedStringNumber = null
            )
        }
    }

    fun toggleLockString(string: InstrumentString) {
        _tunerUiState.update { current ->
            val nextLocked = if (current.lockedString?.number == string.number) null else string
            current.copy(lockedString = nextLocked)
        }
    }

    fun clearLockedString() {
        stopToneRepeat()
        _tunerUiState.update { it.copy(lockedString = null) }
    }

    fun playReferenceString(string: InstrumentString) {
        val timbre = _tunerUiState.value.selectedInstrument.timbre
        _tunerUiState.update { it.copy(lastPlayedStringNumber = string.number) }
        if (_tunerUiState.value.toneRepeatIntervalSeconds == 0) {
            repeatJob?.cancel()
            repeatJob = null
            toneGenerator.playContinuous(string.frequencyHz, timbre = timbre)
        } else {
            toneGenerator.playNote(string.frequencyHz, timbre = timbre)
            restartToneRepeatIfNeeded(string)
        }
    }

    fun cycleToneRepeatInterval() {
        val next = when (_tunerUiState.value.toneRepeatIntervalSeconds) {
            null -> 1
            1 -> 3
            3 -> 5
            5 -> 0 // Continuous
            else -> null
        }
        _tunerUiState.update { it.copy(toneRepeatIntervalSeconds = next) }
        if (next == null) {
            stopToneRepeat()
        } else {
            val state = _tunerUiState.value
            val target = state.lockedString
                ?: state.selectedTuning.strings.firstOrNull { it.number == state.lastPlayedStringNumber }
            if (target != null) restartToneRepeatIfNeeded(target)
        }
    }

    private fun restartToneRepeatIfNeeded(string: InstrumentString) {
        repeatJob?.cancel()
        repeatJob = null
        val intervalSec = _tunerUiState.value.toneRepeatIntervalSeconds ?: return
        val timbre = _tunerUiState.value.selectedInstrument.timbre
        if (intervalSec == 0) {
            toneGenerator.playContinuous(string.frequencyHz, timbre = timbre)
            return
        }
        repeatJob = viewModelScope.launch {
            while (isActive) {
                delay(intervalSec * 1000L)
                if (_tunerUiState.value.toneRepeatIntervalSeconds != intervalSec) break
                toneGenerator.playNote(string.frequencyHz, timbre = timbre)
            }
        }
    }

    private fun stopToneRepeat() {
        repeatJob?.cancel()
        repeatJob = null
        toneGenerator.stop()
    }

    fun matchPitch(reading: TunerAudioReading, uiState: TunerUiState): PitchMatch? {
        val freq = reading.frequencyHz ?: return null
        return TuningPresets.match(freq, uiState.selectedTuning, uiState.lockedString)
    }

    fun triggerInTuneHaptic() {
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(25L, 140))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(25L)
            }
        }
    }

    // --- Metronome controls ---

    fun toggleMetronome() {
        if (metronomeBeatState.value.isPlaying) {
            stopMetronome()
        } else {
            stopTuner()
            metronomeEngine.start(_metronomeConfig.value)
        }
    }

    fun stopMetronome() {
        metronomeEngine.stop()
    }

    fun adjustBpm(delta: Int) {
        updateMetronomeConfig { cfg ->
            cfg.copy(bpm = (cfg.bpm + delta).coerceIn(MetronomeConfig.MIN_BPM, MetronomeConfig.MAX_BPM))
        }
    }

    fun setBpm(bpm: Int) {
        updateMetronomeConfig { cfg ->
            cfg.copy(bpm = bpm.coerceIn(MetronomeConfig.MIN_BPM, MetronomeConfig.MAX_BPM))
        }
    }

    fun onTapTempo() {
        val now = System.currentTimeMillis()
        if (tapTimestamps.isNotEmpty() && now - tapTimestamps.last() > 2500L) {
            tapTimestamps.clear()
        }
        tapTimestamps.add(now)
        while (tapTimestamps.size > 6) {
            tapTimestamps.removeAt(0)
        }
        val estimated = MetronomeTiming.calculateTapTempo(tapTimestamps)
        if (estimated != null) {
            setBpm(estimated)
        }
    }

    fun cycleTimeSignature() {
        updateMetronomeConfig { it.copy(timeSignature = it.timeSignature.next()) }
    }

    fun setTimeSignature(ts: TimeSignature) {
        updateMetronomeConfig { it.copy(timeSignature = ts) }
    }

    fun cycleSubdivision() {
        updateMetronomeConfig { it.copy(subdivision = it.subdivision.next()) }
    }

    fun setSubdivision(sub: Subdivision) {
        updateMetronomeConfig { it.copy(subdivision = sub) }
    }

    fun cycleSound() {
        updateMetronomeConfig { it.copy(sound = it.sound.next()) }
    }

    fun setSound(sound: MetronomeSound) {
        updateMetronomeConfig { it.copy(sound = sound) }
    }

    fun toggleAccentFirstBeat() {
        updateMetronomeConfig { it.copy(accentFirstBeat = !it.accentFirstBeat) }
    }

    fun toggleVibrateOnBeat() {
        updateMetronomeConfig { it.copy(vibrateOnBeat = !it.vibrateOnBeat) }
    }

    private fun updateMetronomeConfig(transform: (MetronomeConfig) -> MetronomeConfig) {
        _metronomeConfig.update { current ->
            val updated = transform(current)
            metronomeEngine.updateConfig(updated)
            saveMetronomeConfig(updated)
            updated
        }
    }

    private fun loadMetronomeConfig(): MetronomeConfig {
        val bpm = prefs.getInt(KEY_BPM, 120).coerceIn(MetronomeConfig.MIN_BPM, MetronomeConfig.MAX_BPM)
        val ts = runCatching {
            TimeSignature.valueOf(prefs.getString(KEY_TIME_SIG, TimeSignature.FOUR_FOUR.name)!!)
        }.getOrDefault(TimeSignature.FOUR_FOUR)
        val sub = runCatching {
            Subdivision.valueOf(prefs.getString(KEY_SUBDIV, Subdivision.QUARTER.name)!!)
        }.getOrDefault(Subdivision.QUARTER)
        val sound = runCatching {
            MetronomeSound.valueOf(prefs.getString(KEY_SOUND, MetronomeSound.CLASSIC.name)!!)
        }.getOrDefault(MetronomeSound.CLASSIC)
        val accent = prefs.getBoolean(KEY_ACCENT, true)
        val vibrate = prefs.getBoolean(KEY_VIBRATE, true)
        return MetronomeConfig(
            bpm = bpm,
            timeSignature = ts,
            subdivision = sub,
            sound = sound,
            accentFirstBeat = accent,
            vibrateOnBeat = vibrate
        )
    }

    private fun saveMetronomeConfig(cfg: MetronomeConfig) {
        prefs.edit()
            .putInt(KEY_BPM, cfg.bpm)
            .putString(KEY_TIME_SIG, cfg.timeSignature.name)
            .putString(KEY_SUBDIV, cfg.subdivision.name)
            .putString(KEY_SOUND, cfg.sound.name)
            .putBoolean(KEY_ACCENT, cfg.accentFirstBeat)
            .putBoolean(KEY_VIBRATE, cfg.vibrateOnBeat)
            .apply()
    }

    override fun onCleared() {
        super.onCleared()
        tunerEngine.stop()
        toneGenerator.stop()
        metronomeEngine.stop()
    }

    companion object {
        private const val KEY_TUNING = "tuning_id"
        private const val KEY_MIC_SENSITIVITY = "mic_sensitivity"
        private const val KEY_BPM = "metronome_bpm"
        private const val KEY_TIME_SIG = "metronome_time_sig"
        private const val KEY_SUBDIV = "metronome_subdiv"
        private const val KEY_SOUND = "metronome_sound"
        private const val KEY_ACCENT = "metronome_accent"
        private const val KEY_VIBRATE = "metronome_vibrate"
    }
}
