package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val AetherDarkColorScheme = darkColorScheme(
    primary = BurnishedGold,
    onPrimary = ObsidianVoid,
    primaryContainer = DeepBronze,
    onPrimaryContainer = ChampagneShimmer,
    secondary = CopperAccent,
    onSecondary = ObsidianVoid,
    secondaryContainer = CharcoalStage,
    onSecondaryContainer = ChampagneShimmer,
    tertiary = EmeraldStage,
    onTertiary = ObsidianVoid,
    background = ObsidianVoid,
    onBackground = IvoryText,
    surface = SmokedVelvet,
    onSurface = IvoryText,
    surfaceVariant = MidnightSlate,
    onSurfaceVariant = SilverMist,
    outline = GoldHairline,
    outlineVariant = SoftHairline,
    error = CrimsonDrama,
    onError = IvoryText,
    errorContainer = DeepCrimson,
    onErrorContainer = IvoryText
)

val AetherShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AetherCinemaTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = AetherDarkColorScheme,
        typography = AetherTypography,
        shapes = AetherShapes,
        content = content
    )
}
