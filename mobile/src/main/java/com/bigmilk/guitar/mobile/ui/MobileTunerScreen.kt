package com.bigmilk.guitar.mobile.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.bigmilk.guitar.mobile.R
import com.bigmilk.guitar.mobile.theme.MobileColors
import com.fernando.wearguitar.TunerUiState
import com.fernando.wearguitar.tuner.Instrument
import com.fernando.wearguitar.tuner.InstrumentString
import com.fernando.wearguitar.tuner.InstrumentTuning
import com.fernando.wearguitar.tuner.PitchMatch
import com.fernando.wearguitar.tuner.TunerAudioReading
import com.fernando.wearguitar.tuner.TuningPresets
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MobileTunerScreen(
    uiState: TunerUiState,
    audioReading: TunerAudioReading,
    pitchMatch: PitchMatch?,
    onStartListening: () -> Unit,
    onStopListening: () -> Unit,
    onSelectInstrument: (Instrument) -> Unit,
    onSelectTuning: (InstrumentTuning) -> Unit,
    onPlayReferenceString: (InstrumentString) -> Unit,
    onToggleLockString: (InstrumentString) -> Unit,
    onClearLockedString: () -> Unit,
    onCycleToneRepeatInterval: () -> Unit = {},
    onSensitivityChange: (Float) -> Unit = {},
    onInTuneHaptic: () -> Unit
) {
    val context = LocalContext.current
    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    var showTuningSheet by remember { mutableStateOf(false) }

    val instrumentRowState = rememberLazyListState()
    LaunchedEffect(uiState.selectedInstrument) {
        val idx = TuningPresets.INSTRUMENTS.indexOf(uiState.selectedInstrument)
        if (idx >= 0) {
            instrumentRowState.animateScrollToItem((idx - 1).coerceAtLeast(0))
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        if (granted) onStartListening()
    }

    LaunchedEffect(hasMicPermission) {
        if (hasMicPermission) onStartListening()
    }

    DisposableEffect(Unit) {
        onDispose { onStopListening() }
    }

    var lastHapticTime by remember { mutableLongStateOf(0L) }
    var wasInTune by remember { mutableStateOf(false) }
    LaunchedEffect(pitchMatch?.isInTune, pitchMatch?.targetNoteName) {
        val inTuneNow = pitchMatch?.isInTune == true
        val now = System.currentTimeMillis()
        if (inTuneNow && !wasInTune && now - lastHapticTime > 1200L) {
            onInTuneHaptic()
            lastHapticTime = now
        }
        wasInTune = inTuneNow
    }

    val clampedCents = (pitchMatch?.centsOff ?: 0.0).coerceIn(-50.0, 50.0).toFloat()
    val animatedCents by animateFloatAsState(
        targetValue = if (pitchMatch != null) clampedCents else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "mobile_tuner_needle"
    )

    val statusColor by animateColorAsState(
        targetValue = when {
            pitchMatch == null -> MobileColors.TextSecondary
            pitchMatch.isInTune -> MobileColors.TuneGreen
            abs(pitchMatch.centsOff) <= 18.0 -> MobileColors.TuneAmber
            else -> MobileColors.TuneRed
        },
        label = "mobile_tuner_color"
    )

    val configuration = LocalConfiguration.current
    val isCompactHeight = configuration.screenHeightDp < 700

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF1F0A10), MobileColors.Background)
                )
            )
            .verticalScroll(rememberScrollState())
            .padding(vertical = if (isCompactHeight) 8.dp else 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top section: Brand header + quick horizontal instrument strip
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_guitar_badge),
                        contentDescription = "BigMilkTune",
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .border(1.5.dp, MobileColors.CandyAppleRed, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "BigMilkTune",
                            color = MobileColors.TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = uiState.selectedInstrument.displayName,
                            color = MobileColors.MapleWarm,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(MobileColors.SurfaceDark)
                        .border(1.dp, MobileColors.BorderSubtle, RoundedCornerShape(20.dp))
                        .clickable { showTuningSheet = true }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = uiState.selectedTuning.name,
                        color = MobileColors.TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Select instrument and tuning",
                        tint = MobileColors.MapleWarm,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Quick 1-tap horizontal instrument switcher
            LazyRow(
                state = instrumentRowState,
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(TuningPresets.INSTRUMENTS, key = { it.id }) { instrument ->
                    val isSelected = instrument == uiState.selectedInstrument
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                if (isSelected) MobileColors.CandyAppleRed else MobileColors.SurfaceDark
                            )
                            .border(
                                width = 1.dp,
                                color = if (isSelected) MobileColors.CandyAppleRed else MobileColors.BorderSubtle,
                                shape = RoundedCornerShape(999.dp)
                            )
                            .clickable { onSelectInstrument(instrument) }
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = instrument.displayName,
                            color = if (isSelected) Color.White else MobileColors.TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Studio Arc Meter + Giant Note Readout (adapts gracefully on compact / older phone screens)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .height(if (isCompactHeight) 224.dp else 274.dp),
            contentAlignment = Alignment.Center
        ) {
            StudioArcGauge(
                cents = animatedCents,
                hasSignal = pitchMatch != null,
                accentColor = statusColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isCompactHeight) 210.dp else 258.dp)
            )

            Column(
                modifier = Modifier.padding(top = if (isCompactHeight) 40.dp else 58.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val cueText = when {
                    !hasMicPermission -> "Microphone required"
                    audioReading.error != null -> audioReading.error!!
                    pitchMatch == null -> "Pluck a string"
                    pitchMatch.isInTune -> "IN TUNE ✓"
                    pitchMatch.centsOff < 0 -> "▲ Tune up (${pitchMatch.centsOff.roundToInt()}¢)"
                    else -> "▼ Tune down (+${pitchMatch.centsOff.roundToInt()}¢)"
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(statusColor.copy(alpha = if (pitchMatch != null) 0.16f else 0.08f))
                        .padding(horizontal = 14.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = cueText,
                        color = statusColor,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (!hasMicPermission) {
                    Button(
                        onClick = { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                        colors = ButtonDefaults.buttonColors(containerColor = MobileColors.CandyAppleRed),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Allow Microphone", fontWeight = FontWeight.SemiBold)
                    }
                } else {
                    val displayNote = pitchMatch?.targetNoteName
                        ?: uiState.lockedString?.noteName
                        ?: "--"
                    val displayOctave = pitchMatch?.targetOctave
                        ?: uiState.lockedString?.octave

                    Row(verticalAlignment = Alignment.Top) {
                        Text(
                            text = displayNote,
                            color = if (pitchMatch != null) statusColor else MobileColors.TextPrimary,
                            fontSize = 74.sp,
                            fontWeight = FontWeight.ExtraBold,
                            lineHeight = 76.sp
                        )
                        if (displayOctave != null) {
                            Text(
                                text = displayOctave.toString(),
                                color = MobileColors.TextSecondary,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(top = 10.dp, start = 4.dp)
                            )
                        }
                    }

                    val locked = uiState.lockedString
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val freqText = when {
                            pitchMatch != null -> String.format("%.1f Hz  (Target %.1f Hz)", pitchMatch.detectedHz, pitchMatch.targetHz)
                            locked != null -> String.format("Target: %.1f Hz", locked.frequencyHz)
                            else -> if (uiState.selectedTuning.isChromatic) {
                                "Chromatic · All 12 notes"
                            } else {
                                "Tap any string to hear reference tone"
                            }
                        }
                        Text(
                            text = freqText,
                            color = MobileColors.TextSecondary,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // String strip card (adapts cleanly from 4 up to 7 strings / courses)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            color = MobileColors.SurfaceDark,
            shape = RoundedCornerShape(24.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, MobileColors.BorderSubtle)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = null,
                            tint = MobileColors.CandyAppleRed,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (uiState.selectedTuning.isChromatic) {
                                "Chromatic Mode"
                            } else {
                                "${uiState.selectedInstrument.subtitle} · Tap for Tone"
                            },
                            color = MobileColors.TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!uiState.selectedTuning.isChromatic) {
                            val repeatActive = uiState.toneRepeatIntervalSeconds != null
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (repeatActive) MobileColors.CandyAppleRed else MobileColors.SurfaceElevated
                                    )
                                    .border(
                                        1.dp,
                                        if (repeatActive) MobileColors.CandyAppleRed else MobileColors.BorderSubtle,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable { onCycleToneRepeatInterval() }
                                    .padding(horizontal = 9.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = when (uiState.toneRepeatIntervalSeconds) {
                                        null -> "↻ Off"
                                        0 -> "↻ ∞"
                                        else -> "↻ ${uiState.toneRepeatIntervalSeconds}s"
                                    },
                                    color = if (repeatActive) Color.White else MobileColors.TextSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        if (uiState.lockedString != null) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MobileColors.SurfaceElevated)
                                    .border(1.dp, MobileColors.MapleWarm, RoundedCornerShape(12.dp))
                                    .clickable { onClearLockedString() }
                                    .padding(horizontal = 10.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = "Auto ×",
                                    color = MobileColors.MapleWarm,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                val strings = uiState.selectedTuning.strings
                if (!uiState.selectedTuning.isChromatic && strings.isNotEmpty()) {
                    val circleSize = if (strings.size >= 7) 38.dp else 44.dp
                    val noteFontSize = if (strings.size >= 7) 14.sp else 16.sp

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        strings.forEach { str ->
                            val isDetected = pitchMatch?.matchedString?.number == str.number
                            val isLocked = uiState.lockedString?.number == str.number
                            val isInTune = isDetected && (pitchMatch?.isInTune == true)

                            val bgColor = when {
                                isInTune -> MobileColors.TuneGreen
                                isDetected -> MobileColors.CandyAppleRed
                                isLocked -> MobileColors.SurfaceElevated
                                else -> MobileColors.Background
                            }
                            val borderColor = when {
                                isLocked -> MobileColors.MapleWarm
                                isDetected -> Color.White.copy(alpha = 0.85f)
                                else -> MobileColors.BorderSubtle
                            }
                            val txtColor = when {
                                isInTune -> Color.Black
                                isDetected -> Color.White
                                else -> MobileColors.TextPrimary
                            }

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        onPlayReferenceString(str)
                                        onToggleLockString(str)
                                    }
                                    .padding(vertical = 4.dp, horizontal = 2.dp)
                            ) {
                                Text(
                                    text = "${str.number}",
                                    color = MobileColors.TextSecondary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .size(circleSize)
                                        .clip(CircleShape)
                                        .background(bgColor)
                                        .border(1.5.dp, borderColor, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = str.shortLabel,
                                        color = txtColor,
                                        fontSize = if (str.shortLabel.length > 1) 12.sp else noteFontSize,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                val hzLabel = if (str.frequencyHz < 100.0) {
                                    String.format("%.1fHz", str.frequencyHz)
                                } else {
                                    "${str.frequencyHz.roundToInt()}Hz"
                                }
                                Text(
                                    text = hzLabel,
                                    color = MobileColors.TextSecondary,
                                    fontSize = 9.sp
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = "Detects any pitch from 28 Hz to 1600 Hz automatically.",
                        color = MobileColors.TextSecondary,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                val sensPercent = (uiState.micSensitivity * 100f).roundToInt()
                val sensLabel = when {
                    sensPercent < 35 -> "Noisy"
                    sensPercent > 75 -> "Quiet"
                    else -> "Balanced"
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Mic Sensitivity",
                        color = MobileColors.TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = "$sensLabel ($sensPercent%)",
                        color = MobileColors.MapleWarm,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                androidx.compose.material3.Slider(
                    value = uiState.micSensitivity,
                    onValueChange = { onSensitivityChange(it) },
                    valueRange = 0f..1f,
                    colors = androidx.compose.material3.SliderDefaults.colors(
                        thumbColor = MobileColors.CandyAppleRed,
                        activeTrackColor = MobileColors.CandyAppleRed,
                        inactiveTrackColor = MobileColors.BorderSubtle
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(28.dp)
                )
            }
        }
    }

    if (showTuningSheet) {
        var sheetInstrument by remember(uiState.selectedInstrument) {
            mutableStateOf(uiState.selectedInstrument)
        }
        val sheetInstrumentRowState = rememberLazyListState()
        LaunchedEffect(showTuningSheet) {
            val idx = TuningPresets.INSTRUMENTS.indexOf(sheetInstrument)
            if (idx >= 0) {
                sheetInstrumentRowState.scrollToItem((idx - 1).coerceAtLeast(0))
            }
        }

        ModalBottomSheet(
            onDismissRequest = { showTuningSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MobileColors.SurfaceDark,
            contentColor = MobileColors.TextPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 28.dp)
            ) {
                Text(
                    text = "Instrument & Tuning",
                    color = MobileColors.MapleWarm,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                )
                Text(
                    text = "${TuningPresets.INSTRUMENTS.size - 1} string instruments + Chromatic (${TuningPresets.ALL.size} tunings)",
                    color = MobileColors.TextSecondary,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp)
                )

                Spacer(modifier = Modifier.height(10.dp))

                LazyRow(
                    state = sheetInstrumentRowState,
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(TuningPresets.INSTRUMENTS, key = { it.id }) { instrument ->
                        val isActiveTab = instrument == sheetInstrument
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    if (isActiveTab) MobileColors.CandyAppleRed else MobileColors.Background
                                )
                                .border(
                                    1.dp,
                                    if (isActiveTab) MobileColors.CandyAppleRed else MobileColors.BorderSubtle,
                                    RoundedCornerShape(999.dp)
                                )
                                .clickable { sheetInstrument = instrument }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = instrument.displayName,
                                color = if (isActiveTab) Color.White else MobileColors.TextSecondary,
                                fontSize = 13.sp,
                                fontWeight = if (isActiveTab) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                val tuningsForInstrument = TuningPresets.forInstrument(sheetInstrument)
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(tuningsForInstrument, key = { it.id }) { tuning ->
                        val isSelected = tuning.id == uiState.selectedTuning.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (isSelected) MobileColors.CandyAppleRed else MobileColors.Background
                                )
                                .border(
                                    1.dp,
                                    if (isSelected) MobileColors.CandyAppleRed else MobileColors.BorderSubtle,
                                    RoundedCornerShape(16.dp)
                                )
                                .clickable {
                                    onSelectTuning(tuning)
                                    showTuningSheet = false
                                }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tuning.name,
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = tuning.subtitle,
                                    color = if (isSelected) Color.White.copy(alpha = 0.85f) else MobileColors.TextSecondary,
                                    fontSize = 12.sp
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioArcGauge(
    cents: Float,
    hasSignal: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val diameter = minOf(size.width * 0.92f, size.height * 1.45f)
        val strokePx = 11.dp.toPx()
        val left = (size.width - diameter) / 2f
        val top = 16.dp.toPx()
        val arcSize = Size(diameter, diameter)
        val topLeft = Offset(left, top)

        val startAngle = 200f
        val sweepAngle = 140f

        // Track
        drawArc(
            color = Color(0xFF23232E),
            startAngle = startAngle,
            sweepAngle = sweepAngle,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokePx, cap = StrokeCap.Round)
        )

        // Green center sweet-spot band (±5 cents)
        drawArc(
            color = MobileColors.TuneGreen.copy(alpha = 0.35f),
            startAngle = 270f - 7.5f,
            sweepAngle = 15f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokePx + 3.dp.toPx(), cap = StrokeCap.Round)
        )

        val cx = left + diameter / 2f
        val cy = top + diameter / 2f
        val radius = diameter / 2f

        // Tick marks (-50, -25, 0, +25, +50)
        val ticks = floatArrayOf(200f, 235f, 270f, 305f, 340f)
        ticks.forEachIndexed { idx, deg ->
            val rad = deg * PI / 180.0
            val isCenter = idx == 2
            val innerR = radius - if (isCenter) 14.dp.toPx() else 9.dp.toPx()
            val outerR = radius + if (isCenter) 7.dp.toPx() else 3.dp.toPx()
            drawLine(
                color = if (isCenter) MobileColors.TuneGreen else Color(0xFF5A5A6D),
                start = Offset((cx + cos(rad) * innerR).toFloat(), (cy + sin(rad) * innerR).toFloat()),
                end = Offset((cx + cos(rad) * outerR).toFloat(), (cy + sin(rad) * outerR).toFloat()),
                strokeWidth = if (isCenter) 3.dp.toPx() else 2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        if (hasSignal) {
            val normalized = (cents / 50f).coerceIn(-1f, 1f)
            val needleAngle = 270f + normalized * (sweepAngle / 2f)

            if (abs(normalized) > 0.02f) {
                val fillStart = if (normalized >= 0f) 270f else needleAngle
                val fillSweep = abs(needleAngle - 270f)
                drawArc(
                    color = accentColor.copy(alpha = 0.8f),
                    startAngle = fillStart,
                    sweepAngle = fillSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }

            val rad = needleAngle * PI / 180.0
            val dotCenter = Offset(
                (cx + cos(rad) * radius).toFloat(),
                (cy + sin(rad) * radius).toFloat()
            )
            drawCircle(color = accentColor.copy(alpha = 0.3f), radius = 14.dp.toPx(), center = dotCenter)
            drawCircle(color = accentColor, radius = 8.dp.toPx(), center = dotCenter)
            drawCircle(color = Color.White, radius = 3.dp.toPx(), center = dotCenter)
        }
    }
}
