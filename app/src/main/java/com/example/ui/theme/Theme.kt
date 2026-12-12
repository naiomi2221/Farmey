package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class FarmVisualColors(
    val soilDry: Color,
    val soilWet: Color,
    val soilRim: Color,
    val grassPatch: Color,
    val grassLocked: Color,
    val dewBlue: Color,
    val ripeShimmer: Color,
    val woodFrame: Color,
    val coinGold: Color,
    val barnRed: Color
)

private val LightFarmVisualColors = FarmVisualColors(
    soilDry = SoilDryLight,
    soilWet = SoilWetLight,
    soilRim = SoilRimLight,
    grassPatch = GrassPatchLight,
    grassLocked = GrassLockedLight,
    dewBlue = DewBlueLight,
    ripeShimmer = RipeShimmerLight,
    woodFrame = WoodFrameLight,
    coinGold = HoneyGold,
    barnRed = BarnTerracotta
)

private val DarkFarmVisualColors = FarmVisualColors(
    soilDry = SoilDryDark,
    soilWet = SoilWetDark,
    soilRim = SoilRimDark,
    grassPatch = GrassPatchDark,
    grassLocked = GrassLockedDark,
    dewBlue = DewBlueDark,
    ripeShimmer = RipeShimmerDark,
    woodFrame = WoodFrameDark,
    coinGold = LanternAmber,
    barnRed = SunsetCoral
)

val LocalFarmColors = staticCompositionLocalOf { LightFarmVisualColors }

private val LightColorScheme = lightColorScheme(
    primary = MeadowForest,
    onPrimary = Color.White,
    primaryContainer = MeadowMist,
    onPrimaryContainer = MeadowDeepInk,
    secondary = BarnTerracotta,
    onSecondary = Color.White,
    secondaryContainer = BarnClaySoft,
    onSecondaryContainer = BarnDarkInk,
    tertiary = HoneyGold,
    onTertiary = HoneyInk,
    tertiaryContainer = HoneyGlow,
    onTertiaryContainer = HoneyInk,
    background = ParchmentCream,
    onBackground = EspressoText,
    surface = LinenCard,
    onSurface = EspressoText,
    surfaceVariant = WarmOat,
    onSurfaceVariant = MutedEarthText,
    outline = BarkOutline,
    outlineVariant = BarkOutlineVariant
)

private val DarkColorScheme = darkColorScheme(
    primary = SageGlow,
    onPrimary = MeadowDeepInk,
    primaryContainer = MeadowForest,
    onPrimaryContainer = MeadowMist,
    secondary = SunsetCoral,
    onSecondary = BarnDarkInk,
    secondaryContainer = Color(0xFF5D2717),
    onSecondaryContainer = BarnClaySoft,
    tertiary = LanternAmber,
    onTertiary = HoneyInk,
    tertiaryContainer = Color(0xFF5B3F09),
    onTertiaryContainer = HoneyGlow,
    background = TwilightSurface,
    onBackground = MoonlightText,
    surface = TwilightCard,
    onSurface = MoonlightText,
    surfaceVariant = TwilightElevated,
    onSurfaceVariant = DuskMutedText,
    outline = DuskOutline,
    outlineVariant = Color(0xFF3A4338)
)

val SunmeadowShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun SunmeadowTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val farmColors = if (darkTheme) DarkFarmVisualColors else LightFarmVisualColors

    CompositionLocalProvider(LocalFarmColors provides farmColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SunmeadowTypography,
            shapes = SunmeadowShapes,
            content = content
        )
    }
}
