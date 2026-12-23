package com.makerazoooz.autoclicker.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.view.WindowCompat
import com.makerazoooz.autoclicker.data.model.ThemeMode

private val DarkColorScheme = darkColorScheme(
    primary = CyanPrimary,
    onPrimary = Color(0xFF02202B),
    primaryContainer = Color(0xFF06445C),
    onPrimaryContainer = SkyTint,
    secondary = ElectricBlue,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFF153466),
    onSecondaryContainer = Color(0xFFDAE6FF),
    tertiary = CyanBright,
    onTertiary = Color(0xFF04222D),
    tertiaryContainer = Color(0xFF0B3E54),
    onTertiaryContainer = Color(0xFFCFFAFE),
    background = Navy950,
    onBackground = TextDarkPrimary,
    surface = Navy900,
    onSurface = TextDarkPrimary,
    surfaceVariant = Navy800,
    onSurfaceVariant = TextDarkSecondary,
    surfaceContainerLowest = Navy950,
    surfaceContainerLow = Navy900,
    surfaceContainer = Navy850,
    surfaceContainerHigh = Navy800,
    surfaceContainerHighest = Navy750,
    outline = NavyOutline,
    outlineVariant = NavyOutlineVariant,
    error = StatusError,
    onError = Color(0xFFFFFFFF),
    errorContainer = StatusErrorContainerDark,
    onErrorContainer = Color(0xFFFECACA),
)

private val LightColorScheme = lightColorScheme(
    primary = CyanDeep,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFCFFAFE),
    onPrimaryContainer = Color(0xFF043240),
    secondary = RoyalBlue,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDBEAFE),
    onSecondaryContainer = Color(0xFF0D285E),
    tertiary = CyanDark,
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE0F2FE),
    onTertiaryContainer = Color(0xFF07324A),
    background = FrostBg,
    onBackground = TextLightPrimary,
    surface = FrostSurface,
    onSurface = TextLightPrimary,
    surfaceVariant = FrostContainer,
    onSurfaceVariant = TextLightSecondary,
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = FrostContainerLow,
    surfaceContainer = FrostContainer,
    surfaceContainerHigh = FrostContainerHigh,
    surfaceContainerHighest = Color(0xFFCEDFEE),
    outline = FrostOutline,
    outlineVariant = FrostOutlineVariant,
    error = Color(0xFFDC2626),
    onError = Color(0xFFFFFFFF),
    errorContainer = StatusErrorContainerLight,
    onErrorContainer = Color(0xFF7F1D1D),
)

@Composable
fun MakerAzooozTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    // Enforce full Arabic RTL layout across all screens and dialogs
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MakerAzooozTypography,
            shapes = MakerAzooozShapes,
            content = content,
        )
    }
}
