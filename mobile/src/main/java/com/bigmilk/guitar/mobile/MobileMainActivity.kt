package com.bigmilk.guitar.mobile

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.bigmilk.guitar.mobile.theme.BigMilkMobileTheme
import com.bigmilk.guitar.mobile.theme.MobileColors
import com.bigmilk.guitar.mobile.ui.MobileAboutScreen
import com.bigmilk.guitar.mobile.ui.MobileMetronomeScreen
import com.bigmilk.guitar.mobile.ui.MobileTunerScreen
import com.fernando.wearguitar.WearGuitarViewModel

class MobileMainActivity : ComponentActivity() {
    private val viewModel: WearGuitarViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        setContent {
            BigMilkMobileTheme {
                BigMilkMobileApp(
                    viewModel = viewModel,
                    onKeepScreenOnChanged = { keepOn ->
                        if (keepOn) {
                            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                        } else {
                            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                        }
                    }
                )
            }
        }
    }

    override fun onStop() {
        super.onStop()
        viewModel.stopTuner()
        viewModel.stopMetronome()
    }
}

@Composable
private fun BigMilkMobileApp(
    viewModel: WearGuitarViewModel,
    onKeepScreenOnChanged: (Boolean) -> Unit
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    val tunerUiState by viewModel.tunerUiState.collectAsState()
    val tunerAudioReading by viewModel.tunerAudioReading.collectAsState()
    val metronomeConfig by viewModel.metronomeConfig.collectAsState()
    val metronomeBeatState by viewModel.metronomeBeatState.collectAsState()

    val shouldKeepAwake = tunerAudioReading.isListening || metronomeBeatState.isPlaying
    LaunchedEffect(shouldKeepAwake) {
        onKeepScreenOnChanged(shouldKeepAwake)
    }

    Scaffold(
        containerColor = MobileColors.Background,
        bottomBar = {
            NavigationBar(
                containerColor = MobileColors.SurfaceDark,
                contentColor = MobileColors.TextPrimary
            ) {
                val navItemColors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Color.White,
                    selectedTextColor = MobileColors.TextPrimary,
                    indicatorColor = MobileColors.CandyAppleRed,
                    unselectedIconColor = MobileColors.TextSecondary,
                    unselectedTextColor = MobileColors.TextSecondary
                )

                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Rounded.GraphicEq, contentDescription = "Tuner") },
                    label = { Text("Tuner") },
                    colors = navItemColors
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Rounded.Timer, contentDescription = "Metronome") },
                    label = { Text("Metronome") },
                    colors = navItemColors
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Rounded.Info, contentDescription = "About") },
                    label = { Text("About") },
                    colors = navItemColors
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                0 -> {
                    val pitchMatch = viewModel.matchPitch(tunerAudioReading, tunerUiState)
                    MobileTunerScreen(
                        uiState = tunerUiState,
                        audioReading = tunerAudioReading,
                        pitchMatch = pitchMatch,
                        onStartListening = { viewModel.startTuner() },
                        onStopListening = { viewModel.stopTuner() },
                        onSelectInstrument = { viewModel.selectInstrument(it) },
                        onSelectTuning = { viewModel.selectTuning(it) },
                        onPlayReferenceString = { viewModel.playReferenceString(it) },
                        onToggleLockString = { viewModel.toggleLockString(it) },
                        onClearLockedString = { viewModel.clearLockedString() },
                        onCycleToneRepeatInterval = { viewModel.cycleToneRepeatInterval() },
                        onSensitivityChange = { viewModel.setMicSensitivity(it) },
                        onInTuneHaptic = { viewModel.triggerInTuneHaptic() }
                    )
                }

                1 -> {
                    MobileMetronomeScreen(
                        config = metronomeConfig,
                        beatState = metronomeBeatState,
                        onTogglePlay = { viewModel.toggleMetronome() },
                        onAdjustBpm = { viewModel.adjustBpm(it) },
                        onSetBpm = { viewModel.setBpm(it) },
                        onTapTempo = { viewModel.onTapTempo() },
                        onSelectTimeSignature = { viewModel.setTimeSignature(it) },
                        onSelectSubdivision = { viewModel.setSubdivision(it) },
                        onSelectSound = { viewModel.setSound(it) },
                        onToggleAccent = { viewModel.toggleAccentFirstBeat() },
                        onToggleVibrate = { viewModel.toggleVibrateOnBeat() }
                    )
                }

                else -> MobileAboutScreen()
            }
        }
    }
}
