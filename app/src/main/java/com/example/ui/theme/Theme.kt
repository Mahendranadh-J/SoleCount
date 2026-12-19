package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

data class FloorStatusColors(
    val lowStock: Color,
    val lowStockContainer: Color,
    val outOfStock: Color,
    val outOfStockContainer: Color,
    val healthy: Color,
    val healthyContainer: Color,
    val displayGold: Color,
    val headerSlate: Color,
    val onHeaderSlate: Color,
    val accentAmber: Color,
    val onAccentAmber: Color
)

private val LightFloorColors = FloorStatusColors(
    lowStock = LowStockAmber,
    lowStockContainer = LowStockBgLight,
    outOfStock = OutOfStockCrimson,
    outOfStockContainer = OutOfStockBgLight,
    healthy = HealthySage,
    healthyContainer = HealthySageBgLight,
    displayGold = DisplayGold,
    headerSlate = DeepWarmSlate,
    onHeaderSlate = WarmIvoryText,
    accentAmber = BurnishedAmber,
    onAccentAmber = Color.White
)

private val DarkFloorColors = FloorStatusColors(
    lowStock = WarmAmberDark,
    lowStockContainer = LowStockBgDark,
    outOfStock = Color(0xFFEF7468),
    outOfStockContainer = OutOfStockBgDark,
    healthy = Color(0xFF56C491),
    healthyContainer = HealthySageBgDark,
    displayGold = DisplayGoldDark,
    headerSlate = Color(0xFF1B2026),
    onHeaderSlate = WarmIvoryText,
    accentAmber = WarmAmberDark,
    onAccentAmber = Color(0xFF231604)
)

val LocalFloorColors = staticCompositionLocalOf { LightFloorColors }

private val LightColorScheme = lightColorScheme(
    primary = DeepWarmSlate,
    onPrimary = Color.White,
    primaryContainer = SoftStoneContainer,
    onPrimaryContainer = DeepWarmSlate,
    secondary = BurnishedAmber,
    onSecondary = Color.White,
    secondaryContainer = AmberContainerLight,
    onSecondaryContainer = AmberOnContainerLight,
    tertiary = HealthySage,
    onTertiary = Color.White,
    tertiaryContainer = HealthySageBgLight,
    onTertiaryContainer = Color(0xFF103826),
    background = WarmLimestoneBg,
    onBackground = DeepWarmSlate,
    surface = CrispIvorySurface,
    onSurface = DeepWarmSlate,
    surfaceVariant = SoftStoneContainer,
    onSurfaceVariant = SlateSecondaryText,
    surfaceContainerLow = Color(0xFFFAF7F2),
    surfaceContainer = SoftStoneContainer,
    surfaceContainerHigh = Color(0xFFE5DFD4),
    outline = WarmStoneBorder,
    outlineVariant = Color(0xFFE6DFD4),
    error = OutOfStockCrimson,
    onError = Color.White,
    errorContainer = OutOfStockBgLight,
    onErrorContainer = Color(0xFF6B1812)
)

private val DarkColorScheme = darkColorScheme(
    primary = WarmAmberDark,
    onPrimary = Color(0xFF231604),
    primaryContainer = DarkSlateContainer,
    onPrimaryContainer = WarmIvoryText,
    secondary = WarmAmberDark,
    onSecondary = Color(0xFF231604),
    secondaryContainer = AmberContainerDark,
    onSecondaryContainer = AmberOnContainerDark,
    tertiary = Color(0xFF56C491),
    onTertiary = Color(0xFF0A291B),
    tertiaryContainer = HealthySageBgDark,
    onTertiaryContainer = Color(0xFFA9E9C9),
    background = DarkObsidianBg,
    onBackground = WarmIvoryText,
    surface = DarkSlateSurface,
    onSurface = WarmIvoryText,
    surfaceVariant = DarkSlateContainer,
    onSurfaceVariant = DarkSecondaryText,
    surfaceContainerLow = Color(0xFF1A1E23),
    surfaceContainer = DarkSlateContainer,
    surfaceContainerHigh = Color(0xFF313842),
    outline = DarkSlateBorder,
    outlineVariant = Color(0xFF2D333C),
    error = Color(0xFFEF7468),
    onError = Color(0xFF3D0C08),
    errorContainer = OutOfStockBgDark,
    onErrorContainer = Color(0xFFFFC9C3)
)

val SoleCountShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp)
)

@Composable
fun SoleCountTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val floorColors = if (darkTheme) DarkFloorColors else LightFloorColors

    CompositionLocalProvider(LocalFloorColors provides floorColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SoleCountTypography,
            shapes = SoleCountShapes,
            content = content
        )
    }
}
