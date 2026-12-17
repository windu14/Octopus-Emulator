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

// Modern Neutral Slate/Graphite — Dark Palette
private val NeutralDarkPrimary = Color(0xFFA8C0DC)
private val NeutralDarkOnPrimary = Color(0xFF142A40)
private val NeutralDarkPrimaryContainer = Color(0xFF2B4159)
private val NeutralDarkOnPrimaryContainer = Color(0xFFD6E4F5)

private val NeutralDarkSecondary = Color(0xFFB9C4D0)
private val NeutralDarkOnSecondary = Color(0xFF232D38)
private val NeutralDarkSecondaryContainer = Color(0xFF36414D)
private val NeutralDarkOnSecondaryContainer = Color(0xFFDCE4EE)

private val NeutralDarkTertiary = Color(0xFFC5BEDA)
private val NeutralDarkOnTertiary = Color(0xFF2E2940)
private val NeutralDarkTertiaryContainer = Color(0xFF453F57)
private val NeutralDarkOnTertiaryContainer = Color(0xFFE3DDF2)

private val NeutralDarkError = Color(0xFFF2B8B5)
private val NeutralDarkOnError = Color(0xFF601410)
private val NeutralDarkErrorContainer = Color(0xFF8C1D18)
private val NeutralDarkOnErrorContainer = Color(0xFFF9DEDC)

private val NeutralDarkBackground = Color(0xFF111317)
private val NeutralDarkOnBackground = Color(0xFFE4E6EB)
private val NeutralDarkSurface = Color(0xFF111317)
private val NeutralDarkOnSurface = Color(0xFFE4E6EB)
private val NeutralDarkSurfaceVariant = Color(0xFF262A31)
private val NeutralDarkOnSurfaceVariant = Color(0xFFB6BCC7)
private val NeutralDarkOutline = Color(0xFF6F7682)
private val NeutralDarkOutlineVariant = Color(0xFF333842)
private val NeutralDarkInverseSurface = Color(0xFFE4E6EB)
private val NeutralDarkInverseOnSurface = Color(0xFF1E2126)
private val NeutralDarkInversePrimary = Color(0xFF445D78)
private val NeutralDarkSurfaceContainerLowest = Color(0xFF0C0E12)
private val NeutralDarkSurfaceContainerLow = Color(0xFF171A20)
private val NeutralDarkSurfaceContainer = Color(0xFF1C2026)
private val NeutralDarkSurfaceContainerHigh = Color(0xFF232830)
private val NeutralDarkSurfaceContainerHighest = Color(0xFF2C313B)
private val NeutralDarkScrim = Color(0xFF000000)

// Modern Neutral Slate/Graphite — Light Palette
private val NeutralLightPrimary = Color(0xFF3E5670)
private val NeutralLightOnPrimary = Color(0xFFFFFFFF)
private val NeutralLightPrimaryContainer = Color(0xFFD5E3F3)
private val NeutralLightOnPrimaryContainer = Color(0xFF12263B)

private val NeutralLightSecondary = Color(0xFF53606E)
private val NeutralLightOnSecondary = Color(0xFFFFFFFF)
private val NeutralLightSecondaryContainer = Color(0xFFDCE4ED)
private val NeutralLightOnSecondaryContainer = Color(0xFF1A242F)

private val NeutralLightTertiary = Color(0xFF5F5873)
private val NeutralLightOnTertiary = Color(0xFFFFFFFF)
private val NeutralLightTertiaryContainer = Color(0xFFE5DEF4)
private val NeutralLightOnTertiaryContainer = Color(0xFF1D1730)

private val NeutralLightError = Color(0xFFB3261E)
private val NeutralLightOnError = Color(0xFFFFFFFF)
private val NeutralLightErrorContainer = Color(0xFFF9DEDC)
private val NeutralLightOnErrorContainer = Color(0xFF410E0B)

private val NeutralLightBackground = Color(0xFFF7F8FA)
private val NeutralLightOnBackground = Color(0xFF181B20)
private val NeutralLightSurface = Color(0xFFF7F8FA)
private val NeutralLightOnSurface = Color(0xFF181B20)
private val NeutralLightSurfaceVariant = Color(0xFFE2E5EC)
private val NeutralLightOnSurfaceVariant = Color(0xFF474E59)
private val NeutralLightOutline = Color(0xFF747C88)
private val NeutralLightOutlineVariant = Color(0xFFC7CDD6)
private val NeutralLightInverseSurface = Color(0xFF2A2E35)
private val NeutralLightInverseOnSurface = Color(0xFFF1F3F6)
private val NeutralLightInversePrimary = Color(0xFFA8C0DC)
private val NeutralLightSurfaceContainerLowest = Color(0xFFFFFFFF)
private val NeutralLightSurfaceContainerLow = Color(0xFFF1F3F6)
private val NeutralLightSurfaceContainer = Color(0xFFEBEEF3)
private val NeutralLightSurfaceContainerHigh = Color(0xFFE4E7EE)
private val NeutralLightSurfaceContainerHighest = Color(0xFFDCE0E8)
private val NeutralLightScrim = Color(0xFF000000)

val OctopusDarkColorScheme =
    darkColorScheme(
        primary = NeutralDarkPrimary,
        onPrimary = NeutralDarkOnPrimary,
        primaryContainer = NeutralDarkPrimaryContainer,
        onPrimaryContainer = NeutralDarkOnPrimaryContainer,
        secondary = NeutralDarkSecondary,
        onSecondary = NeutralDarkOnSecondary,
        secondaryContainer = NeutralDarkSecondaryContainer,
        onSecondaryContainer = NeutralDarkOnSecondaryContainer,
        tertiary = NeutralDarkTertiary,
        onTertiary = NeutralDarkOnTertiary,
        tertiaryContainer = NeutralDarkTertiaryContainer,
        onTertiaryContainer = NeutralDarkOnTertiaryContainer,
        error = NeutralDarkError,
        onError = NeutralDarkOnError,
        errorContainer = NeutralDarkErrorContainer,
        onErrorContainer = NeutralDarkOnErrorContainer,
        background = NeutralDarkBackground,
        onBackground = NeutralDarkOnBackground,
        surface = NeutralDarkSurface,
        onSurface = NeutralDarkOnSurface,
        surfaceVariant = NeutralDarkSurfaceVariant,
        onSurfaceVariant = NeutralDarkOnSurfaceVariant,
        outline = NeutralDarkOutline,
        outlineVariant = NeutralDarkOutlineVariant,
        inverseSurface = NeutralDarkInverseSurface,
        inverseOnSurface = NeutralDarkInverseOnSurface,
        inversePrimary = NeutralDarkInversePrimary,
        surfaceTint = NeutralDarkPrimary,
        surfaceContainerLowest = NeutralDarkSurfaceContainerLowest,
        surfaceContainerLow = NeutralDarkSurfaceContainerLow,
        surfaceContainer = NeutralDarkSurfaceContainer,
        surfaceContainerHigh = NeutralDarkSurfaceContainerHigh,
        surfaceContainerHighest = NeutralDarkSurfaceContainerHighest,
        scrim = NeutralDarkScrim,
    )

val OctopusLightColorScheme =
    lightColorScheme(
        primary = NeutralLightPrimary,
        onPrimary = NeutralLightOnPrimary,
        primaryContainer = NeutralLightPrimaryContainer,
        onPrimaryContainer = NeutralLightOnPrimaryContainer,
        secondary = NeutralLightSecondary,
        onSecondary = NeutralLightOnSecondary,
        secondaryContainer = NeutralLightSecondaryContainer,
        onSecondaryContainer = NeutralLightOnSecondaryContainer,
        tertiary = NeutralLightTertiary,
        onTertiary = NeutralLightOnTertiary,
        tertiaryContainer = NeutralLightTertiaryContainer,
        onTertiaryContainer = NeutralLightOnTertiaryContainer,
        error = NeutralLightError,
        onError = NeutralLightOnError,
        errorContainer = NeutralLightErrorContainer,
        onErrorContainer = NeutralLightOnErrorContainer,
        background = NeutralLightBackground,
        onBackground = NeutralLightOnBackground,
        surface = NeutralLightSurface,
        onSurface = NeutralLightOnSurface,
        surfaceVariant = NeutralLightSurfaceVariant,
        onSurfaceVariant = NeutralLightOnSurfaceVariant,
        outline = NeutralLightOutline,
        outlineVariant = NeutralLightOutlineVariant,
        inverseSurface = NeutralLightInverseSurface,
        inverseOnSurface = NeutralLightInverseOnSurface,
        inversePrimary = NeutralLightInversePrimary,
        surfaceTint = NeutralLightPrimary,
        surfaceContainerLowest = NeutralLightSurfaceContainerLowest,
        surfaceContainerLow = NeutralLightSurfaceContainerLow,
        surfaceContainer = NeutralLightSurfaceContainer,
        surfaceContainerHigh = NeutralLightSurfaceContainerHigh,
        surfaceContainerHighest = NeutralLightSurfaceContainerHighest,
        scrim = NeutralLightScrim,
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
