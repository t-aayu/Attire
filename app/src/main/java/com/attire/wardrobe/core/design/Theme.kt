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

/**
 * Approved brand palette anchors from Midnight Teal Lapel and Tie.png.
 */
object AttireBrandColors {
    val MidnightTeal = Color(0xFF0D4248)
    val FrostedMint = Color(0xFFB9DCD1)
    val Ivory = Color(0xFFE6F3EB)
    val ChampagneGold = Color(0xFFDCC18A)
    val ChampagneGoldDark = Color(0xFF9C7B38)
}

private val LightColorScheme = lightColorScheme(
    primary = AttireBrandColors.MidnightTeal,
    onPrimary = Color.White,
    primaryContainer = AttireBrandColors.FrostedMint,
    onPrimaryContainer = Color(0xFF07262A),
    secondary = Color(0xFF3E5E61),
    onSecondary = Color.White,
    secondaryContainer = AttireBrandColors.Ivory,
    onSecondaryContainer = Color(0xFF132A2D),
    tertiary = AttireBrandColors.ChampagneGoldDark,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF6E8C8),
    onTertiaryContainer = Color(0xFF2D2106),
    background = Color(0xFFF6FAF8),
    onBackground = Color(0xFF151D1E),
    surface = Color(0xFFF6FAF8),
    onSurface = Color(0xFF151D1E),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF0F6F3),
    surfaceContainer = Color(0xFFEAF1EE),
    surfaceContainerHigh = Color(0xFFE2EBE7),
    surfaceVariant = Color(0xFFDCE6E2),
    onSurfaceVariant = Color(0xFF3F4B4C),
    outline = Color(0xFF6F7D7E)
)

private val DarkColorScheme = darkColorScheme(
    primary = AttireBrandColors.FrostedMint,
    onPrimary = Color(0xFF052B30),
    primaryContainer = AttireBrandColors.MidnightTeal,
    onPrimaryContainer = AttireBrandColors.Ivory,
    secondary = Color(0xFFA7C8C2),
    onSecondary = Color(0xFF142D2F),
    secondaryContainer = Color(0xFF244346),
    onSecondaryContainer = AttireBrandColors.Ivory,
    tertiary = AttireBrandColors.ChampagneGold,
    onTertiary = Color(0xFF2E2207),
    tertiaryContainer = Color(0xFF4D3B14),
    onTertiaryContainer = Color(0xFFF9EBD0),
    background = Color(0xFF0E1415),
    onBackground = Color(0xFFE2EAE8),
    surface = Color(0xFF0E1415),
    onSurface = Color(0xFFE2EAE8),
    surfaceContainerLowest = Color(0xFF090E0F),
    surfaceContainerLow = Color(0xFF141C1D),
    surfaceContainer = Color(0xFF192223),
    surfaceContainerHigh = Color(0xFF212B2D),
    surfaceVariant = Color(0xFF2A3537),
    onSurfaceVariant = Color(0xFFBBC7C5),
    outline = Color(0xFF83918F)
)

private val AmoledColorScheme = DarkColorScheme.copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF090D0E),
    surfaceContainer = Color(0xFF101617),
    surfaceContainerHigh = Color(0xFF171F20),
    surfaceContainerHighest = Color(0xFF1F282A)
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
                    surfaceContainerLow = Color(0xFF090D0E),
                    surfaceContainer = Color(0xFF101617)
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
