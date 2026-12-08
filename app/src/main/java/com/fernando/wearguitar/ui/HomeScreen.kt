package com.fernando.wearguitar.ui

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material.Icon
import androidx.wear.compose.material.Text
import androidx.wear.compose.material.TimeText
import com.fernando.wearguitar.R
import com.fernando.wearguitar.theme.WearGuitarColors

@Composable
fun HomeScreen(
    currentTuningName: String,
    currentBpm: Int,
    currentTimeSignature: String,
    isMetronomePlaying: Boolean,
    onOpenTuner: () -> Unit,
    onOpenMetronome: () -> Unit,
    onOpenAbout: () -> Unit
) {
    val isCompactWatch = LocalConfiguration.current.screenWidthDp < 205

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF280B12),
                        WearGuitarColors.OledBlack
                    )
                )
            )
    ) {
        TimeText()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    top = if (isCompactWatch) 20.dp else 24.dp,
                    bottom = if (isCompactWatch) 16.dp else 20.dp,
                    start = if (isCompactWatch) 12.dp else 18.dp,
                    end = if (isCompactWatch) 12.dp else 18.dp
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_guitar_badge),
                    contentDescription = "BigMilkTune",
                    modifier = Modifier
                        .size(if (isCompactWatch) 22.dp else 26.dp)
                        .clip(CircleShape)
                        .border(1.dp, WearGuitarColors.CandyAppleRed, CircleShape)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "BigMilkTune",
                    color = WearGuitarColors.TextPrimary,
                    fontSize = if (isCompactWatch) 13.sp else 14.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.3.sp
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                HomeFeatureCard(
                    title = "Tuner",
                    subtitle = currentTuningName,
                    icon = Icons.Rounded.GraphicEq,
                    accentColor = WearGuitarColors.CandyAppleRed,
                    onClick = onOpenTuner
                )

                HomeFeatureCard(
                    title = "Metronome",
                    subtitle = if (isMetronomePlaying) {
                        "$currentBpm BPM · Playing"
                    } else {
                        "$currentBpm BPM · $currentTimeSignature"
                    },
                    icon = Icons.Rounded.Timer,
                    accentColor = WearGuitarColors.TuneAmber,
                    isHighlighted = isMetronomePlaying,
                    onClick = onOpenMetronome
                )
            }

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(WearGuitarColors.SurfaceDark)
                    .border(1.dp, WearGuitarColors.DividerSubtle, RoundedCornerShape(50))
                    .clickable(onClick = onOpenAbout)
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = "About",
                    tint = WearGuitarColors.MapleWarm,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "About",
                    color = WearGuitarColors.TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun HomeFeatureCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    isHighlighted: Boolean = false,
    onClick: () -> Unit
) {
    val borderColor = if (isHighlighted) accentColor else WearGuitarColors.DividerSubtle

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(WearGuitarColors.SurfaceDark)
            .border(1.dp, borderColor, RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(accentColor.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accentColor,
                modifier = Modifier.size(19.dp)
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = WearGuitarColors.TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                color = WearGuitarColors.TextSecondary,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
