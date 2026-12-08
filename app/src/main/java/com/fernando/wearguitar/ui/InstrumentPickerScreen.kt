package com.fernando.wearguitar.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.rotary.onRotaryScrollEvent
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material.Chip
import androidx.wear.compose.material.ChipDefaults
import androidx.wear.compose.material.Icon
import androidx.wear.compose.material.ListHeader
import androidx.wear.compose.material.PositionIndicator
import androidx.wear.compose.material.Scaffold
import androidx.wear.compose.material.Text
import androidx.wear.compose.material.TimeText
import androidx.wear.compose.material.Vignette
import androidx.wear.compose.material.VignettePosition
import com.fernando.wearguitar.theme.WearGuitarColors
import com.fernando.wearguitar.tuner.Instrument
import com.fernando.wearguitar.tuner.TuningPresets
import kotlinx.coroutines.launch

@Composable
fun InstrumentPickerScreen(
    selectedInstrument: Instrument,
    onSelectInstrument: (Instrument) -> Unit
) {
    val listState = rememberScalingLazyListState()
    val focusRequester = remember { FocusRequester() }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Scaffold(
        timeText = { TimeText() },
        vignette = { Vignette(vignettePosition = VignettePosition.TopAndBottom) },
        positionIndicator = { PositionIndicator(scalingLazyListState = listState) }
    ) {
        ScalingLazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .background(WearGuitarColors.OledBlack)
                .onRotaryScrollEvent {
                    coroutineScope.launch {
                        listState.scrollBy(it.verticalScrollPixels)
                    }
                    true
                }
                .focusRequester(focusRequester)
                .focusable()
        ) {
            item {
                ListHeader {
                    Text(
                        text = "Instrument",
                        color = WearGuitarColors.MapleWarm,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            items(TuningPresets.INSTRUMENTS, key = { it.id }) { instrument ->
                val isSelected = instrument == selectedInstrument
                val tuningCount = TuningPresets.forInstrument(instrument).size
                val detail = if (tuningCount > 1) {
                    "${instrument.subtitle} · $tuningCount tunings"
                } else {
                    instrument.subtitle
                }

                Chip(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    onClick = { onSelectInstrument(instrument) },
                    label = {
                        Text(
                            text = instrument.displayName,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    secondaryLabel = {
                        Text(
                            text = detail,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    icon = if (isSelected) {
                        {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Selected",
                                tint = Color.White
                            )
                        }
                    } else null,
                    colors = if (isSelected) {
                        ChipDefaults.chipColors(
                            backgroundColor = WearGuitarColors.CandyAppleRed,
                            contentColor = Color.White,
                            secondaryContentColor = Color.White.copy(alpha = 0.85f)
                        )
                    } else {
                        ChipDefaults.chipColors(
                            backgroundColor = WearGuitarColors.SurfaceDark,
                            contentColor = WearGuitarColors.TextPrimary,
                            secondaryContentColor = WearGuitarColors.TextSecondary
                        )
                    }
                )
            }
        }
    }
}
