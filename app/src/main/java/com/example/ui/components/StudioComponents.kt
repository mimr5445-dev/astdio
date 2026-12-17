package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.ChampagneShimmer
import com.example.ui.theme.CharcoalStage
import com.example.ui.theme.DeepBronze
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MidnightSlate
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SilverMist
import com.example.ui.theme.SmokedVelvet
import com.example.ui.theme.SoftHairline

@Composable
fun FirebaseAiNoticeBanner(
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = CharcoalStage.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, GoldHairline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = if (compact) 10.dp else 12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                tint = BurnishedGold,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(18.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.firebase_ai_notice_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = ChampagneShimmer
                )
                if (!compact) {
                    Text(
                        text = stringResource(R.string.firebase_ai_notice_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = SilverMist
                    )
                }
            }
        }
    }
}

@Composable
fun GoldenSpotlightCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = SmokedVelvet,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    GoldHairline,
                    SoftHairline,
                    GoldHairline.copy(alpha = 0.18f)
                )
            )
        ),
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            content = content
        )
    }
}

@Composable
fun CinematicFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) BurnishedGold.copy(alpha = 0.18f) else MidnightSlate,
        label = "chip_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) BurnishedGold else SoftHairline,
        label = "chip_border"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) ChampagneShimmer else SilverMist,
        label = "chip_text"
    )

    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = textColor,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                ),
                color = textColor
            )
        }
    }
}

@Composable
fun AcousticWhisperButton(
    isListening: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "whisper_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isListening) 1.18f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 750, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    val labelText = if (isListening) {
        stringResource(R.string.studio_whisper_stop)
    } else {
        stringResource(R.string.studio_whisper_start)
    }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                brush = if (isListening) {
                    Brush.horizontalGradient(listOf(DeepBronze, BurnishedGold))
                } else {
                    Brush.horizontalGradient(listOf(MidnightSlate, CharcoalStage))
                }
            )
            .border(
                width = 1.dp,
                color = if (isListening) ChampagneShimmer else GoldHairline,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .semantics { contentDescription = labelText }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (isListening) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .scale(pulseScale)
                            .background(ObsidianVoid.copy(alpha = 0.25f), CircleShape)
                    )
                }
                Icon(
                    imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                    contentDescription = null,
                    tint = if (isListening) ObsidianVoid else BurnishedGold,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = labelText,
                style = MaterialTheme.typography.labelLarge,
                color = if (isListening) ObsidianVoid else IvoryText
            )
            if (isListening) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = ObsidianVoid,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun GoldPrimaryButton(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Rounded.AutoAwesome
) {
    val containerBrush = if (enabled) {
        Brush.horizontalGradient(listOf(BurnishedGold, ChampagneShimmer))
    } else {
        Brush.horizontalGradient(listOf(CharcoalStage, CharcoalStage))
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(containerBrush)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) ObsidianVoid else SilverMist,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium,
                color = if (enabled) ObsidianVoid else SilverMist
            )
        }
    }
}

@Composable
fun AcousticWaveformBars(
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "waveform")
    val barFactors = listOf(0.35f, 0.7f, 1.0f, 0.6f, 0.9f, 0.45f, 0.8f)
    val animatedHeights = barFactors.mapIndexed { index, base ->
        transition.animateFloat(
            initialValue = 0.2f,
            targetValue = if (isActive) base else 0.2f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = 420 + (index * 70),
                    easing = FastOutSlowInEasing
                ),
                repeatMode = RepeatMode.Reverse
            ),
            label = "wave_$index"
        )
    }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        animatedHeights.forEach { factorState ->
            val h = if (isActive) (10f + 26f * factorState.value).dp else 8.dp
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .heightIn(min = 6.dp, max = 38.dp)
                    .size(width = 4.dp, height = h)
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(ChampagneShimmer, BurnishedGold)
                        )
                    )
            )
        }
    }
}

@Composable
fun DirectorViewfinderOverlay(
    aspectRatioLabel: String,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.padding(14.dp)) {
        // Top-start bracket
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .size(18.dp)
                .border(
                    width = 1.5.dp,
                    color = GoldHairline
                )
        )
        // Top-end live cinema telemetry badge
        Surface(
            modifier = Modifier.align(Alignment.TopEnd),
            shape = RoundedCornerShape(8.dp),
            color = ObsidianVoid.copy(alpha = 0.65f),
            border = BorderStroke(1.dp, GoldHairline)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(BurnishedGold)
                )
                Text(
                    text = "24FPS • $aspectRatioLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = ChampagneShimmer
                )
            }
        }
    }
}

