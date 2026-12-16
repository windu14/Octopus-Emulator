package com.swordfish.lemuroid.app.mobile.shared.compose.ui

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.octopus.emulator.R

// Bioluminescent Deep Ocean — Dark Palette
private val OctopusDarkPrimary = Color(0xFF3BF2E6)
private val OctopusDarkOnPrimary = Color(0xFF003734)
private val OctopusDarkPrimaryContainer = Color(0xFF00504C)
private val OctopusDarkOnPrimaryContainer = Color(0xFF8CFFF5)

private val OctopusDarkSecondary = Color(0xFFFF8C73)
private val OctopusDarkOnSecondary = Color(0xFF561B0D)
private val OctopusDarkSecondaryContainer = Color(0xFF752F1E)
private val OctopusDarkOnSecondaryContainer = Color(0xFFFFDAD2)

private val OctopusDarkTertiary = Color(0xFF96B8FF)
private val OctopusDarkOnTertiary = Color(0xFF0D2D66)
private val OctopusDarkTertiaryContainer = Color(0xFF224480)
private val OctopusDarkOnTertiaryContainer = Color(0xFFDCE7FF)

private val OctopusDarkError = Color(0xFFFFB4AB)
private val OctopusDarkOnError = Color(0xFF690005)
private val OctopusDarkErrorContainer = Color(0xFF93000A)
private val OctopusDarkOnErrorContainer = Color(0xFFFFDAD6)

private val OctopusDarkBackground = Color(0xFF07101E)
private val OctopusDarkOnBackground = Color(0xFFE1EDF5)
private val OctopusDarkSurface = Color(0xFF07101E)
private val OctopusDarkOnSurface = Color(0xFFE1EDF5)
private val OctopusDarkSurfaceVariant = Color(0xFF1A2940)
private val OctopusDarkOnSurfaceVariant = Color(0xFFAAC0D4)
private val OctopusDarkOutline = Color(0xFF536B84)
private val OctopusDarkOutlineVariant = Color(0xFF263852)
private val OctopusDarkInverseSurface = Color(0xFFE1EDF5)
private val OctopusDarkInverseOnSurface = Color(0xFF132238)
private val OctopusDarkInversePrimary = Color(0xFF006B65)
private val OctopusDarkSurfaceContainerLowest = Color(0xFF040B16)
private val OctopusDarkSurfaceContainerLow = Color(0xFF0C172A)
private val OctopusDarkSurfaceContainer = Color(0xFF111E33)
private val OctopusDarkSurfaceContainerHigh = Color(0xFF182842)
private val OctopusDarkSurfaceContainerHighest = Color(0xFF213452)
private val OctopusDarkScrim = Color(0xFF000000)

// Bioluminescent Deep Ocean — Light Palette
private val OctopusLightPrimary = Color(0xFF006B65)
private val OctopusLightOnPrimary = Color(0xFFFFFFFF)
private val OctopusLightPrimaryContainer = Color(0xFFA7F7F0)
private val OctopusLightOnPrimaryContainer = Color(0xFF00201E)

private val OctopusLightSecondary = Color(0xFFB4442A)
private val OctopusLightOnSecondary = Color(0xFFFFFFFF)
private val OctopusLightSecondaryContainer = Color(0xFFFFDBD2)
private val OctopusLightOnSecondaryContainer = Color(0xFF3E0E03)

private val OctopusLightTertiary = Color(0xFF35589A)
private val OctopusLightOnTertiary = Color(0xFFFFFFFF)
private val OctopusLightTertiaryContainer = Color(0xFFDCE7FF)
private val OctopusLightOnTertiaryContainer = Color(0xFF051D4B)

private val OctopusLightError = Color(0xFFBA1A1A)
private val OctopusLightOnError = Color(0xFFFFFFFF)
private val OctopusLightErrorContainer = Color(0xFFFFDAD6)
private val OctopusLightOnErrorContainer = Color(0xFF410002)

private val OctopusLightBackground = Color(0xFFF3F8FC)
private val OctopusLightOnBackground = Color(0xFF0E1D2D)
private val OctopusLightSurface = Color(0xFFF3F8FC)
private val OctopusLightOnSurface = Color(0xFF0E1D2D)
private val OctopusLightSurfaceVariant = Color(0xFFD8E6F0)
private val OctopusLightOnSurfaceVariant = Color(0xFF3F5164)
private val OctopusLightOutline = Color(0xFF6E8296)
private val OctopusLightOutlineVariant = Color(0xFFBCCDD9)
private val OctopusLightInverseSurface = Color(0xFF1E2F42)
private val OctopusLightInverseOnSurface = Color(0xFFEAF3FA)
private val OctopusLightInversePrimary = Color(0xFF3BF2E6)
private val OctopusLightSurfaceContainerLowest = Color(0xFFFFFFFF)
private val OctopusLightSurfaceContainerLow = Color(0xFFECF4FA)
private val OctopusLightSurfaceContainer = Color(0xFFE4EFF7)
private val OctopusLightSurfaceContainerHigh = Color(0xFFDCE8F2)
private val OctopusLightSurfaceContainerHighest = Color(0xFFD2E1EE)
private val OctopusLightScrim = Color(0xFF000000)

val OctopusDarkColorScheme =
    darkColorScheme(
        primary = OctopusDarkPrimary,
        onPrimary = OctopusDarkOnPrimary,
        primaryContainer = OctopusDarkPrimaryContainer,
        onPrimaryContainer = OctopusDarkOnPrimaryContainer,
        secondary = OctopusDarkSecondary,
        onSecondary = OctopusDarkOnSecondary,
        secondaryContainer = OctopusDarkSecondaryContainer,
        onSecondaryContainer = OctopusDarkOnSecondaryContainer,
        tertiary = OctopusDarkTertiary,
        onTertiary = OctopusDarkOnTertiary,
        tertiaryContainer = OctopusDarkTertiaryContainer,
        onTertiaryContainer = OctopusDarkOnTertiaryContainer,
        error = OctopusDarkError,
        onError = OctopusDarkOnError,
        errorContainer = OctopusDarkErrorContainer,
        onErrorContainer = OctopusDarkOnErrorContainer,
        background = OctopusDarkBackground,
        onBackground = OctopusDarkOnBackground,
        surface = OctopusDarkSurface,
        onSurface = OctopusDarkOnSurface,
        surfaceVariant = OctopusDarkSurfaceVariant,
        onSurfaceVariant = OctopusDarkOnSurfaceVariant,
        outline = OctopusDarkOutline,
        outlineVariant = OctopusDarkOutlineVariant,
        inverseSurface = OctopusDarkInverseSurface,
        inverseOnSurface = OctopusDarkInverseOnSurface,
        inversePrimary = OctopusDarkInversePrimary,
        surfaceTint = OctopusDarkPrimary,
        surfaceContainerLowest = OctopusDarkSurfaceContainerLowest,
        surfaceContainerLow = OctopusDarkSurfaceContainerLow,
        surfaceContainer = OctopusDarkSurfaceContainer,
        surfaceContainerHigh = OctopusDarkSurfaceContainerHigh,
        surfaceContainerHighest = OctopusDarkSurfaceContainerHighest,
        scrim = OctopusDarkScrim,
    )

val OctopusLightColorScheme =
    lightColorScheme(
        primary = OctopusLightPrimary,
        onPrimary = OctopusLightOnPrimary,
        primaryContainer = OctopusLightPrimaryContainer,
        onPrimaryContainer = OctopusLightOnPrimaryContainer,
        secondary = OctopusLightSecondary,
        onSecondary = OctopusLightOnSecondary,
        secondaryContainer = OctopusLightSecondaryContainer,
        onSecondaryContainer = OctopusLightOnSecondaryContainer,
        tertiary = OctopusLightTertiary,
        onTertiary = OctopusLightOnTertiary,
        tertiaryContainer = OctopusLightTertiaryContainer,
        onTertiaryContainer = OctopusLightOnTertiaryContainer,
        error = OctopusLightError,
        onError = OctopusLightOnError,
        errorContainer = OctopusLightErrorContainer,
        onErrorContainer = OctopusLightOnErrorContainer,
        background = OctopusLightBackground,
        onBackground = OctopusLightOnBackground,
        surface = OctopusLightSurface,
        onSurface = OctopusLightOnSurface,
        surfaceVariant = OctopusLightSurfaceVariant,
        onSurfaceVariant = OctopusLightOnSurfaceVariant,
        outline = OctopusLightOutline,
        outlineVariant = OctopusLightOutlineVariant,
        inverseSurface = OctopusLightInverseSurface,
        inverseOnSurface = OctopusLightInverseOnSurface,
        inversePrimary = OctopusLightInversePrimary,
        surfaceTint = OctopusLightPrimary,
        surfaceContainerLowest = OctopusLightSurfaceContainerLowest,
        surfaceContainerLow = OctopusLightSurfaceContainerLow,
        surfaceContainer = OctopusLightSurfaceContainer,
        surfaceContainerHigh = OctopusLightSurfaceContainerHigh,
        surfaceContainerHighest = OctopusLightSurfaceContainerHighest,
        scrim = OctopusLightScrim,
    )

private val OctopusDisplayFontFamily =
    FontFamily(
        Font(R.font.space_grotesk, FontWeight.Normal),
        Font(R.font.space_grotesk, FontWeight.Medium),
        Font(R.font.space_grotesk, FontWeight.SemiBold),
        Font(R.font.space_grotesk, FontWeight.Bold),
    )

private val OctopusBodyFontFamily =
    FontFamily(
        Font(R.font.plus_jakarta_sans, FontWeight.Normal),
        Font(R.font.plus_jakarta_sans, FontWeight.Medium),
        Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
        Font(R.font.plus_jakarta_sans, FontWeight.Bold),
    )

val OctopusTypography =
    Typography(
        displayLarge =
            TextStyle(
                fontFamily = OctopusDisplayFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 54.sp,
                lineHeight = 60.sp,
                letterSpacing = (-0.5).sp,
            ),
        displayMedium =
            TextStyle(
                fontFamily = OctopusDisplayFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 42.sp,
                lineHeight = 48.sp,
                letterSpacing = (-0.25).sp,
            ),
        displaySmall =
            TextStyle(
                fontFamily = OctopusDisplayFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 34.sp,
                lineHeight = 40.sp,
            ),
        headlineLarge =
            TextStyle(
                fontFamily = OctopusDisplayFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 30.sp,
                lineHeight = 36.sp,
                letterSpacing = (-0.25).sp,
            ),
        headlineMedium =
            TextStyle(
                fontFamily = OctopusDisplayFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 26.sp,
                lineHeight = 32.sp,
                letterSpacing = (-0.2).sp,
            ),
        headlineSmall =
            TextStyle(
                fontFamily = OctopusDisplayFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 22.sp,
                lineHeight = 28.sp,
            ),
        titleLarge =
            TextStyle(
                fontFamily = OctopusDisplayFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                lineHeight = 26.sp,
            ),
        titleMedium =
            TextStyle(
                fontFamily = OctopusDisplayFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
                lineHeight = 22.sp,
                letterSpacing = 0.1.sp,
            ),
        titleSmall =
            TextStyle(
                fontFamily = OctopusDisplayFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                letterSpacing = 0.1.sp,
            ),
        bodyLarge =
            TextStyle(
                fontFamily = OctopusBodyFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 16.sp,
                lineHeight = 24.sp,
                letterSpacing = 0.15.sp,
            ),
        bodyMedium =
            TextStyle(
                fontFamily = OctopusBodyFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                letterSpacing = 0.2.sp,
            ),
        bodySmall =
            TextStyle(
                fontFamily = OctopusBodyFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                letterSpacing = 0.3.sp,
            ),
        labelLarge =
            TextStyle(
                fontFamily = OctopusBodyFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                letterSpacing = 0.15.sp,
            ),
        labelMedium =
            TextStyle(
                fontFamily = OctopusBodyFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                letterSpacing = 0.4.sp,
            ),
        labelSmall =
            TextStyle(
                fontFamily = OctopusBodyFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                lineHeight = 14.sp,
                letterSpacing = 0.4.sp,
            ),
    )

val OctopusShapes =
    Shapes(
        extraSmall = RoundedCornerShape(10.dp),
        small = RoundedCornerShape(14.dp),
        medium = RoundedCornerShape(20.dp),
        large = RoundedCornerShape(28.dp),
        extraLarge = RoundedCornerShape(36.dp),
    )

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun OctopusTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val colorScheme =
        when {
            dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            }
            darkTheme -> OctopusDarkColorScheme
            else -> OctopusLightColorScheme
        }

    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        motionScheme = MotionScheme.expressive(),
        shapes = OctopusShapes,
        typography = OctopusTypography,
        content = content,
    )
}
