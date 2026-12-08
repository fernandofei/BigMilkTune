package com.fernando.wearguitar.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.rotary.onRotaryScrollEvent
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material.Button
import androidx.wear.compose.material.ButtonDefaults
import androidx.wear.compose.material.Icon
import androidx.wear.compose.material.Text
import com.fernando.wearguitar.metronome.MetronomeBeatState
import com.fernando.wearguitar.metronome.MetronomeConfig
import com.fernando.wearguitar.theme.WearGuitarColors
import kotlinx.coroutines.delay

@Composable
fun MetronomeScreen(
    config: MetronomeConfig,
    beatState: MetronomeBeatState,
    onTogglePlay: () -> Unit,
    onAdjustBpm: (Int) -> Unit,
    onTapTempo: () -> Unit,
    onOpenOptions: () -> Unit
) {
    val focusRequester = remember { FocusRequester() }
    var rotaryAccumulator by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    // Brief visual pulse flash on every beat
    var flashTarget by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(beatState.pulseCounter) {
        if (beatState.isPlaying && beatState.pulseCounter > 0) {
            flashTarget = if (beatState.currentSubBeat == 0) 1f else 0.45f
            delay(85)
            flashTarget = 0f
        } else {
            flashTarget = 0f
        }
    }

    val flashAlpha by animateFloatAsState(
        targetValue = flashTarget,
        animationSpec = tween(durationMillis = 90),
        label = "beat_flash"
    )

    val isAccentBeat = beatState.isPlaying &&
        beatState.currentBeat == 1 &&
        config.accentFirstBeat &&
        config.timeSignature.beatsPerMeasure > 1

    val ringColor = if (isAccentBeat) WearGuitarColors.CandyAppleRed else WearGuitarColors.TuneAmber

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(WearGuitarColors.OledBlack)
            .onRotaryScrollEvent { event ->
                // Pixel Watch crown adjusts BPM smoothly
                rotaryAccumulator += event.verticalScrollPixels
                val threshold = 32f
                while (rotaryAccumulator >= threshold) {
                    onAdjustBpm(1)
                    rotaryAccumulator -= threshold
                }
                while (rotaryAccumulator <= -threshold) {
                    onAdjustBpm(-1)
                    rotaryAccumulator += threshold
                }
                true
            }
            .focusRequester(focusRequester)
            .focusable()
    ) {
        // Outer circular beat ring flash
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 4.5.dp.toPx()
            val inset = stroke / 2f + 2.dp.toPx()
            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
            drawArc(
                color = Color(0xFF1F1F27),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke)
            )
            if (flashAlpha > 0.01f) {
                drawArc(
                    color = ringColor.copy(alpha = flashAlpha),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke + 2.dp.toPx())
                )
            }
        }

        val configuration = LocalConfiguration.current
        val maxBottomPillWidth = if (configuration.isScreenRound) {
            (configuration.screenWidthDp * 0.60f).dp
        } else {
            (configuration.screenWidthDp * 0.85f).dp
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 22.dp, bottom = 24.dp, start = 12.dp, end = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Beat indicator dots
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val totalBeats = config.timeSignature.beatsPerMeasure
                for (beat in 1..totalBeats) {
                    val active = beatState.isPlaying && beatState.currentBeat == beat
                    val isFirst = beat == 1 && config.accentFirstBeat && totalBeats > 1
                    val dotColor = when {
                        active && isFirst -> WearGuitarColors.CandyAppleRed
                        active -> WearGuitarColors.TuneAmber
                        isFirst -> WearGuitarColors.CandyAppleRed.copy(alpha = 0.35f)
                        else -> Color(0xFF333340)
                    }
                    val dotSize = if (active) 10.dp else 7.dp
                    Box(
                        modifier = Modifier
                            .size(dotSize)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                }
            }

            // BPM display with - / + controls
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(WearGuitarColors.SurfaceDark)
                        .border(1.dp, WearGuitarColors.DividerSubtle, CircleShape)
                        .clickable { onAdjustBpm(-1) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = "Decrease BPM",
                        tint = WearGuitarColors.TextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = config.bpm.toString(),
                        color = WearGuitarColors.TextPrimary,
                        fontSize = 38.sp,
                        fontWeight = FontWeight.ExtraBold,
                        lineHeight = 40.sp
                    )
                    Text(
                        text = "BPM",
                        color = WearGuitarColors.MapleWarm,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }

                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(WearGuitarColors.SurfaceDark)
                        .border(1.dp, WearGuitarColors.DividerSubtle, CircleShape)
                        .clickable { onAdjustBpm(1) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Increase BPM",
                        tint = WearGuitarColors.TextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Action controls: TAP | PLAY/STOP | OPTIONS
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(WearGuitarColors.SurfaceDark)
                        .border(1.dp, WearGuitarColors.DividerSubtle, CircleShape)
                        .clickable(onClick = onTapTempo),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "TAP",
                        color = WearGuitarColors.MapleWarm,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Button(
                    onClick = onTogglePlay,
                    modifier = Modifier.size(48.dp),
                    colors = ButtonDefaults.buttonColors(
                        backgroundColor = if (beatState.isPlaying) {
                            WearGuitarColors.SurfaceElevated
                        } else {
                            WearGuitarColors.CandyAppleRed
                        }
                    )
                ) {
                    Icon(
                        imageVector = if (beatState.isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        contentDescription = if (beatState.isPlaying) "Stop" else "Start",
                        tint = if (beatState.isPlaying) WearGuitarColors.CrimsonHighlight else Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(WearGuitarColors.SurfaceDark)
                        .border(1.dp, WearGuitarColors.DividerSubtle, CircleShape)
                        .clickable(onClick = onOpenOptions),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = "Metronome options",
                        tint = WearGuitarColors.TextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Bottom summary capsule (sized safely inside circular bezel)
            Row(
                modifier = Modifier
                    .widthIn(max = maxBottomPillWidth)
                    .clip(RoundedCornerShape(50))
                    .background(WearGuitarColors.SurfaceDark)
                    .border(1.dp, WearGuitarColors.DividerSubtle, RoundedCornerShape(50))
                    .clickable(onClick = onOpenOptions)
                    .padding(horizontal = 9.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${config.timeSignature.label} · ${config.subdivision.shortLabel} · ${config.sound.label}",
                    color = WearGuitarColors.TextSecondary,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (config.vibrateOnBeat) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Rounded.Vibration,
                        contentDescription = "Haptic active",
                        tint = WearGuitarColors.TuneAmber,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
        }
    }
}
