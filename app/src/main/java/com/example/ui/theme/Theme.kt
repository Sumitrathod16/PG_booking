package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val LightColorScheme = lightColorScheme(
    primary = DeepTeal,
    onPrimary = CrispWhiteCard,
    primaryContainer = SoftMint,
    onPrimaryContainer = DeepTeal,
    secondary = CharcoalNavy,
    onSecondary = CrispWhiteCard,
    secondaryContainer = SoftMint,
    onSecondaryContainer = CharcoalNavy,
    tertiary = MutedGold,
    onTertiary = CharcoalNavy,
    tertiaryContainer = MutedGoldContainer,
    onTertiaryContainer = MutedGoldText,
    background = WarmOffWhite,
    onBackground = CharcoalNavy,
    surface = CrispWhiteCard,
    onSurface = CharcoalNavy,
    surfaceVariant = SoftMint,
    onSurfaceVariant = MutedSlateText,
    surfaceContainerLowest = CrispWhiteCard,
    surfaceContainerLow = WarmOffWhite,
    surfaceContainer = CrispWhiteCard,
    surfaceContainerHigh = SoftMint,
    surfaceContainerHighest = SoftMintBorder,
    outline = WarmOutline,
    outlineVariant = SoftMintBorder,
    error = RoseAlert,
    onError = CrispWhiteCard,
    errorContainer = RoseContainer,
    onErrorContainer = RoseAlert
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkDeepTeal,
    onPrimary = DarkBackground,
    primaryContainer = DarkSoftMint,
    onPrimaryContainer = SoftMint,
    secondary = SoftMint,
    onSecondary = CharcoalNavy,
    secondaryContainer = DarkCard,
    onSecondaryContainer = WarmOffWhite,
    tertiary = MutedGold,
    onTertiary = CharcoalNavy,
    tertiaryContainer = DarkMutedGoldContainer,
    onTertiaryContainer = DarkMutedGoldText,
    background = DarkBackground,
    onBackground = WarmOffWhite,
    surface = DarkSurface,
    onSurface = WarmOffWhite,
    surfaceVariant = DarkCard,
    onSurfaceVariant = Color(0xFFB5C4C9),
    surfaceContainerLowest = DarkBackground,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = DarkCard,
    surfaceContainerHighest = DarkOutline,
    outline = DarkOutline,
    outlineVariant = DarkOutline,
    error = Color(0xFFE57373),
    onError = DarkBackground,
    errorContainer = Color(0xFF4A1E1E),
    onErrorContainer = RoseContainer
)

val PgShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun PgBookingTheme(
    themeMode: AppThemeMode = AppThemeMode.DEFAULT,
    currentHour: Int = ThemeSchedule.currentHourOfDay(),
    content: @Composable () -> Unit
) {
    val darkTheme = ThemeSchedule.resolveDarkTheme(themeMode, currentHour)
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !darkTheme
            insetsController.isAppearanceLightNavigationBars = !darkTheme
        }
    }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = PgShapes,
        content = content
    )
}
