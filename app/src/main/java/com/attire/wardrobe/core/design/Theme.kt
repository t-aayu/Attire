package com.attire.wardrobe.core.design

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.attire.wardrobe.core.preferences.ThemeMode

private val DeepTealPrimary = Color(0xFF1E5B5E)
private val DeepTealOnPrimary = Color(0xFFFFFFFF)
private val DeepTealContainer = Color(0xFFCFE8E9)
private val DeepTealOnContainer = Color(0xFF0A2E30)

private val SlateSecondary = Color(0xFF4A5C60)
private val SlateOnSecondary = Color(0xFFFFFFFF)
private val SlateSecondaryContainer = Color(0xFFD9E4E7)
private val SlateOnSecondaryContainer = Color(0xFF182427)

private val LightColorScheme = lightColorScheme(
    primary = DeepTealPrimary,
    onPrimary = DeepTealOnPrimary,
    primaryContainer = DeepTealContainer,
    onPrimaryContainer = DeepTealOnContainer,
    secondary = SlateSecondary,
    onSecondary = SlateOnSecondary,
    secondaryContainer = SlateSecondaryContainer,
    onSecondaryContainer = SlateOnSecondaryContainer,
    background = Color(0xFFF7F9F9),
    onBackground = Color(0xFF181C1D),
    surface = Color(0xFFF7F9F9),
    onSurface = Color(0xFF181C1D),
    surfaceVariant = Color(0xFFE3E9EA),
    onSurfaceVariant = Color(0xFF41484A)
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF88CFD2),
    onPrimary = Color(0xFF003739),
    primaryContainer = Color(0xFF0B4E51),
    onPrimaryContainer = Color(0xFFCFE8E9),
    secondary = Color(0xFFB3C7CC),
    onSecondary = Color(0xFF1E2F33),
    secondaryContainer = Color(0xFF34464A),
    onSecondaryContainer = Color(0xFFD9E4E7),
    background = Color(0xFF111415),
    onBackground = Color(0xFFE1E6E7),
    surface = Color(0xFF111415),
    onSurface = Color(0xFFE1E6E7),
    surfaceVariant = Color(0xFF282F31),
    onSurfaceVariant = Color(0xFFBFC8CA)
)

private val AmoledColorScheme = DarkColorScheme.copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF0A0C0D),
    surfaceContainer = Color(0xFF101415),
    surfaceContainerHigh = Color(0xFF171C1E),
    surfaceContainerHighest = Color(0xFF1F2527)
)

private val AttireTypography = Typography(
    headlineSmall = TextStyle(
        fontSize = 24.sp,
        lineHeight = 32.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.SemiBold
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium
    )
)

@Composable
fun AttireTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    useDynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.AMOLED -> true
    }

    val colorScheme = when {
        useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val dynamic = if (darkTheme) {
                dynamicDarkColorScheme(context)
            } else {
                dynamicLightColorScheme(context)
            }
            if (themeMode == ThemeMode.AMOLED) {
                dynamic.copy(
                    background = Color.Black,
                    surface = Color.Black,
                    surfaceContainerLowest = Color.Black,
                    surfaceContainerLow = Color(0xFF0A0C0D),
                    surfaceContainer = Color(0xFF101415)
                )
            } else {
                dynamic
            }
        }
        themeMode == ThemeMode.AMOLED -> AmoledColorScheme
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AttireTypography,
        content = content
    )
}
