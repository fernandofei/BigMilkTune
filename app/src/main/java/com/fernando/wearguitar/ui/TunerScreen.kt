package com.fernando.wearguitar.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.wear.compose.material.Button
import androidx.wear.compose.material.ButtonDefaults
import androidx.wear.compose.material.Icon
import androidx.wear.compose.material.Text
import com.fernando.wearguitar.TunerUiState
import com.fernando.wearguitar.theme.WearGuitarColors
import com.fernando.wearguitar.tuner.GuitarString
import com.fernando.wearguitar.tuner.PitchMatch
import com.fernando.wearguitar.tuner.TunerAudioReading
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun TunerScreen(
    uiState: TunerUiState,
    audioReading: TunerAudioReading,
    pitchMatch: PitchMatch?,
    onStartListening: () -> Unit,
    onStopListening: () -> Unit,
    onPlayReferenceString: (GuitarString) -> Unit,
    onToggleLockString: (GuitarString) -> Unit,
    onClearLockedString: () -> Unit,
    onOpenTuningPicker: () -> Unit,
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

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        if (granted) onStartListening()
    }

    LaunchedEffect(hasMicPermission) {
        if (hasMicPermission) {
            onStartListening()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            onStopListening()
        }
    }

    // Gentle haptic click when guitar string locks in tune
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
        label = "tuner_needle"
    )

    val statusColor by animateColorAsState(
        targetValue = when {
            pitchMatch == null -> WearGuitarColors.TextSecondary
            pitchMatch.isInTune -> WearGuitarColors.TuneGreen
            abs(pitchMatch.centsOff) <= 18.0 -> WearGuitarColors.TuneAmber
            else -> WearGuitarColors.TuneRed
        },
        label = "tuner_status_color"
    )

    val configuration = LocalConfiguration.current
    val screenWidthDp = configuration.screenWidthDp
    val isCompactWatch = screenWidthDp < 205
    val isRoundWatch = configuration.isScreenRound

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(WearGuitarColors.OledBlack)
    ) {
        // Curved arc gauge hugging the circular bezel
        TunerArcGauge(
            cents = animatedCents,
            hasSignal = pitchMatch != null,
            accentColor = statusColor,
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    top = if (isCompactWatch) 20.dp else 24.dp,
                    bottom = if (isCompactWatch) 20.dp else 25.dp,
                    start = if (isCompactWatch) 8.dp else 10.dp,
                    end = if (isCompactWatch) 8.dp else 10.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top micro label: cents or flat/sharp cue
            val audioError = audioReading.error
            val directionText = when {
                !hasMicPermission -> "No microphone"
                audioError != null -> audioError
                pitchMatch == null -> "Pluck a string"
                pitchMatch.isInTune -> "IN TUNE ✓"
                pitchMatch.centsOff < 0 -> "▲ Tune up (${pitchMatch.centsOff.roundToInt()}¢)"
                else -> "▼ Tune down (+${pitchMatch.centsOff.roundToInt()}¢)"
            }

            Text(
                text = directionText,
                color = statusColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            // Center note + frequency OR mic permission prompt
            if (!hasMicPermission) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Button(
                        onClick = { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                        colors = ButtonDefaults.buttonColors(
                            backgroundColor = WearGuitarColors.CandyAppleRed
                        ),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = "Allow microphone",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Allow Microphone",
                        color = WearGuitarColors.TextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        val displayNote = pitchMatch?.targetNoteName
                            ?: uiState.lockedString?.noteName
                            ?: "--"
                        val displayOctave = pitchMatch?.targetOctave
                            ?: uiState.lockedString?.octave

                        Text(
                            text = displayNote,
                            color = if (pitchMatch != null) statusColor else WearGuitarColors.TextPrimary,
                            fontSize = if (isCompactWatch) 36.sp else 40.sp,
                            fontWeight = FontWeight.ExtraBold,
                            lineHeight = if (isCompactWatch) 38.sp else 42.sp
                        )
                        if (displayOctave != null) {
                            Text(
                                text = displayOctave.toString(),
                                color = WearGuitarColors.TextSecondary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(top = 6.dp, start = 2.dp)
                            )
                        }
                    }

                    val locked = uiState.lockedString
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val freqLabel = when {
                            pitchMatch != null -> String.format("%.1f Hz", pitchMatch.detectedHz)
                            locked != null -> String.format(
                                "Target: %.1f Hz",
                                locked.frequencyHz
                            )
                            else -> if (uiState.selectedTuning.isChromatic) "Chromatic mode" else "Pluck or tap a string"
                        }
                        Text(
                            text = freqLabel,
                            color = WearGuitarColors.TextSecondary,
                            fontSize = 10.sp,
                            maxLines = 1
                        )
                        if (uiState.lockedString != null) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(WearGuitarColors.SurfaceElevated)
                                    .border(1.dp, WearGuitarColors.MapleWarm, RoundedCornerShape(10.dp))
                                    .clickable { onClearLockedString() }
                                    .padding(horizontal = 6.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = "Auto ×",
                                    color = WearGuitarColors.MapleWarm,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            // String selector row (adapts cleanly for 4, 5, 6, or 7 strings)
            val strings = uiState.selectedTuning.strings
            if (!uiState.selectedTuning.isChromatic && strings.isNotEmpty()) {
                val buttonSize = when {
                    strings.size >= 7 && isCompactWatch -> 20.dp
                    strings.size >= 7 -> 22.dp
                    isCompactWatch -> 23.dp
                    else -> 26.dp
                }
                val buttonSpacing = if (strings.size >= 7 || isCompactWatch) 2.dp else 4.dp
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(buttonSpacing, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    strings.forEach { str ->
                        val isDetected = pitchMatch?.matchedString?.number == str.number
                        val isLocked = uiState.lockedString?.number == str.number
                        val isInTune = isDetected && (pitchMatch?.isInTune == true)

                        val bgColor = when {
                            isInTune -> WearGuitarColors.TuneGreen
                            isDetected -> WearGuitarColors.CandyAppleRed
                            isLocked -> WearGuitarColors.SurfaceElevated
                            else -> WearGuitarColors.SurfaceDark
                        }
                        val borderColor = when {
                            isLocked -> WearGuitarColors.MapleWarm
                            isDetected -> Color.White.copy(alpha = 0.8f)
                            else -> WearGuitarColors.DividerSubtle
                        }
                        val txtColor = when {
                            isInTune -> Color.Black
                            isDetected -> Color.White
                            else -> WearGuitarColors.TextPrimary
                        }

                        Box(
                            modifier = Modifier
                                .size(buttonSize)
                                .clip(CircleShape)
                                .background(bgColor)
                                .border(1.2.dp, borderColor, CircleShape)
                                .clickable {
                                    onPlayReferenceString(str)
                                    onToggleLockString(str)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = str.shortLabel,
                                color = txtColor,
                                fontSize = when {
                                    str.shortLabel.length > 1 -> 8.5.sp
                                    strings.size >= 7 -> 10.sp
                                    else -> 11.sp
                                },
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(6.dp))
            }

            // Bottom Instrument & Tuning Picker capsule (sized strictly inside the circular bezel chord)
            val pillLabel = if (uiState.selectedTuning.isChromatic) {
                "Chromatic"
            } else {
                "${uiState.selectedInstrument.shortName} · ${uiState.selectedTuning.name}"
            }
            val maxPillWidth = if (isRoundWatch) (screenWidthDp * 0.67f).dp else (screenWidthDp * 0.85f).dp
            Row(
                modifier = Modifier
                    .widthIn(max = maxPillWidth)
                    .clip(RoundedCornerShape(50))
                    .background(WearGuitarColors.SurfaceDark)
                    .border(1.dp, WearGuitarColors.DividerSubtle, RoundedCornerShape(50))
                    .clickable(onClick = onOpenTuningPicker)
                    .padding(horizontal = 9.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = null,
                    tint = WearGuitarColors.CandyAppleRed,
                    modifier = Modifier.size(11.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = pillLabel,
                    color = WearGuitarColors.TextPrimary,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Change instrument or tuning",
                    tint = WearGuitarColors.TextSecondary,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}

@Composable
private fun TunerArcGauge(
    cents: Float,
    hasSignal: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val strokePx = 7.dp.toPx()
        val inset = strokePx / 2f + 6.dp.toPx()
        val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
        val topLeft = Offset(inset, inset)

        // Sweep from 205 deg (left, -50c) to 335 deg (right, +50c), center at 270 deg (top)
        val startAngle = 205f
        val sweepAngle = 130f

        // Background track
        drawArc(
            color = Color(0xFF262630),
            startAngle = startAngle,
            sweepAngle = sweepAngle,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokePx, cap = StrokeCap.Round)
        )

        // Center green sweet-spot zone (±5 cents -> ±6.5 deg around 270 deg)
        drawArc(
            color = WearGuitarColors.TuneGreen.copy(alpha = 0.38f),
            startAngle = 270f - 7f,
            sweepAngle = 14f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokePx + 2.dp.toPx(), cap = StrokeCap.Round)
        )

        // Center notch mark at 12 o'clock
        val cx = size.width / 2f
        val cy = size.height / 2f
        val radius = arcSize.width / 2f
        val tickAngles = floatArrayOf(205f, 237.5f, 270f, 302.5f, 335f)
        tickAngles.forEachIndexed { idx, deg ->
            val rad = deg * PI / 180.0
            val isCenter = idx == 2
            val innerR = radius - if (isCenter) 9.dp.toPx() else 5.dp.toPx()
            val outerR = radius + if (isCenter) 4.dp.toPx() else 2.dp.toPx()
            drawLine(
                color = if (isCenter) WearGuitarColors.TuneGreen else Color(0xFF565666),
                start = Offset((cx + cos(rad) * innerR).toFloat(), (cy + sin(rad) * innerR).toFloat()),
                end = Offset((cx + cos(rad) * outerR).toFloat(), (cy + sin(rad) * outerR).toFloat()),
                strokeWidth = if (isCenter) 2.5.dp.toPx() else 1.5.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // Active deviation fill + glowing indicator dot
        if (hasSignal) {
            val normalized = (cents / 50f).coerceIn(-1f, 1f)
            val needleAngle = 270f + normalized * (sweepAngle / 2f)

            if (abs(normalized) > 0.02f) {
                val fillStart = if (normalized >= 0f) 270f else needleAngle
                val fillSweep = abs(needleAngle - 270f)
                drawArc(
                    color = accentColor.copy(alpha = 0.75f),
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
                x = (cx + cos(rad) * radius).toFloat(),
                y = (cy + sin(rad) * radius).toFloat()
            )
            // Outer glow
            drawCircle(
                color = accentColor.copy(alpha = 0.35f),
                radius = 10.dp.toPx(),
                center = dotCenter
            )
            // Crisp needle dot
            drawCircle(
                color = accentColor,
                radius = 5.5.dp.toPx(),
                center = dotCenter
            )
            drawCircle(
                color = Color.White,
                radius = 2.dp.toPx(),
                center = dotCenter
            )
        }
    }
}
