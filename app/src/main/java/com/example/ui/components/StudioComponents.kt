package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.ChampagneShimmer
import com.example.ui.theme.CharcoalStage
import com.example.ui.theme.CrimsonDrama
import com.example.ui.theme.DeepBronze
import com.example.ui.theme.GoldHairline
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MidnightSlate
import com.example.ui.theme.MutedAsh
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SilverMist
import com.example.ui.theme.SmokedVelvet
import com.example.ui.theme.SoftHairline
import com.example.util.ArabicFormatters

@Composable
fun LtrContent(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        content()
    }
}

@Composable
fun FirebaseAiNoticeBanner(
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    onDismiss: (() -> Unit)? = null
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = CharcoalStage.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, GoldHairline)
    ) {
        Row(
            modifier = Modifier.padding(
                start = 14.dp,
                end = if (onDismiss != null) 4.dp else 14.dp,
                top = if (compact) 10.dp else 12.dp,
                bottom = if (compact) 10.dp else 12.dp
            ),
            verticalAlignment = if (compact) Alignment.CenterVertically else Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                tint = BurnishedGold,
                modifier = Modifier
                    .padding(top = if (compact) 0.dp else 2.dp)
                    .size(18.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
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
            if (onDismiss != null) {
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_dismiss),
                        tint = SilverMist,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun GoldenSpotlightCard(
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    contentPadding: Dp = 18.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val borderStroke = if (highlighted) {
        BorderStroke(
            width = 1.5.dp,
            brush = Brush.linearGradient(
                colors = listOf(BurnishedGold, ChampagneShimmer, BurnishedGold)
            )
        )
    } else {
        BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    GoldHairline,
                    SoftHairline,
                    GoldHairline.copy(alpha = 0.18f)
                )
            )
        )
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = SmokedVelvet,
        border = borderStroke,
        tonalElevation = if (highlighted) 4.dp else 2.dp
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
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
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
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
                color = textColor,
                maxLines = 1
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
    rmsLevel: Float = 0f,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "waveform")
    val barFactors = listOf(0.35f, 0.7f, 1.0f, 0.6f, 0.9f, 0.45f, 0.8f)
    val clampedRms = rmsLevel.coerceIn(0f, 1f)
    val animatedFactors = barFactors.mapIndexed { index, base ->
        transition.animateFloat(
            initialValue = 0.22f,
            targetValue = if (isActive) base else 0.22f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = 380 + (index * 65),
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
        animatedFactors.forEachIndexed { index, factorState ->
            val rmsBoost = if (isActive) (0.55f + 0.65f * clampedRms) else 0f
            val centerWeight = if (index in 2..4) 1.1f else 0.88f
            val targetHeight = if (isActive) {
                (8f + 28f * (factorState.value * rmsBoost * centerWeight).coerceIn(0.12f, 1f)).dp
            } else {
                8.dp
            }
            val smoothHeight by animateDpAsState(
                targetValue = targetHeight,
                animationSpec = tween(durationMillis = 120),
                label = "wave_h_$index"
            )
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(smoothHeight)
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
    modifier: Modifier = Modifier,
    isRecording: Boolean = false
) {
    val transition = rememberInfiniteTransition(label = "rec_dot")
    val dotAlpha by transition.animateFloat(
        initialValue = 1f,
        targetValue = if (isRecording) 0.25f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 550),
            repeatMode = RepeatMode.Reverse
        ),
        label = "rec_alpha"
    )

    Box(modifier = modifier.padding(14.dp)) {
        // Authentic L-shaped 4-corner cinema viewfinder brackets
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 1.6.dp.toPx()
            val len = 18.dp.toPx()
            val bracketColor = GoldHairline.copy(alpha = 0.65f)
            val w = size.width
            val h = size.height

            // Top-left
            drawLine(bracketColor, Offset(0f, 0f), Offset(len, 0f), strokePx, StrokeCap.Round)
            drawLine(bracketColor, Offset(0f, 0f), Offset(0f, len), strokePx, StrokeCap.Round)
            // Top-right
            drawLine(bracketColor, Offset(w, 0f), Offset(w - len, 0f), strokePx, StrokeCap.Round)
            drawLine(bracketColor, Offset(w, 0f), Offset(w, len), strokePx, StrokeCap.Round)
            // Bottom-left
            drawLine(bracketColor, Offset(0f, h), Offset(len, h), strokePx, StrokeCap.Round)
            drawLine(bracketColor, Offset(0f, h), Offset(0f, h - len), strokePx, StrokeCap.Round)
            // Bottom-right
            drawLine(bracketColor, Offset(w, h), Offset(w - len, h), strokePx, StrokeCap.Round)
            drawLine(bracketColor, Offset(w, h), Offset(w, h - len), strokePx, StrokeCap.Round)
        }

        // Top-end live cinema telemetry badge (LTR for technical specs)
        Surface(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 6.dp, end = 6.dp),
            shape = RoundedCornerShape(8.dp),
            color = ObsidianVoid.copy(alpha = 0.72f),
            border = BorderStroke(1.dp, if (isRecording) CrimsonDrama.copy(alpha = 0.7f) else GoldHairline)
        ) {
            LtrContent {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background((if (isRecording) CrimsonDrama else BurnishedGold).copy(alpha = dotAlpha))
                    )
                    Text(
                        text = if (isRecording) "REC • $aspectRatioLabel" else "24FPS • $aspectRatioLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = ChampagneShimmer
                    )
                }
            }
        }
    }
}

@Composable
fun ColorPaletteSwatches(
    paletteSummary: String,
    onColorClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val swatches = ArabicFormatters.extractHexColors(paletteSummary)
    if (swatches.isEmpty()) return

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            swatches.forEach { swatch ->
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onColorClick(swatch.hex) },
                    shape = RoundedCornerShape(12.dp),
                    color = MidnightSlate,
                    border = BorderStroke(1.dp, SoftHairline)
                ) {
                    Column(
                        modifier = Modifier.padding(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 62.dp, height = 34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(swatch.argb))
                                .border(1.dp, SoftHairline, RoundedCornerShape(8.dp))
                        )
                        LtrContent {
                            Text(
                                text = swatch.hex,
                                style = MaterialTheme.typography.labelSmall,
                                color = SilverMist
                            )
                        }
                    }
                }
            }
        }
        Text(
            text = stringResource(R.string.bible_color_palette_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MutedAsh
        )
    }
}
