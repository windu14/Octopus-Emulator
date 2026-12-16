package com.swordfish.touchinput.radial

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.DefaultShadowColor
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class PadButtonTone {
    DEFAULT,
    PRIMARY,
    SECONDARY,
    TERTIARY,
}

@Immutable
class LemuroidPadTheme(
    val primaryAccent: Color = Color(0xFF3BF2E6),
    val onPrimaryAccent: Color = Color(0xFF003734),
    val secondaryAccent: Color = Color(0xFFFF8C73),
    val onSecondaryAccent: Color = Color(0xFF561B0D),
    val tertiaryAccent: Color = Color(0xFF96B8FF),
    val onTertiaryAccent: Color = Color(0xFF0D2D66),
    val surfaceBase: Color = Color(0xFF0C172A),
    val onSurfaceBase: Color = Color(0xFFE1EDF5),
    val outlineBase: Color = Color(0xFF536B84),
) {
    val foregroundPadding: Dp = 7.dp
    val padding: Dp = 4.dp

    val level3Shadow: Color = DefaultShadowColor.copy(alpha = 0.14f)
    val level3ShadowWidth: Dp = 4.dp

    val level2Shadow: Color = DefaultShadowColor.copy(alpha = 0.10f)
    val level2ShadowWidth: Dp = 4.dp

    val level1Fill: Color = surfaceBase.copy(alpha = 0.42f)
    val level1Border: Color = outlineBase.copy(alpha = 0.36f)
    val level1Shadow: Color = DefaultShadowColor.copy(alpha = 0.16f)
    val level1ShadowWidth: Dp = 4.dp

    val level0CornerRadius: Dp = 20.dp
    val level0Fill: Color = surfaceBase.copy(alpha = 0.30f)
    val level0Border: Color = outlineBase.copy(alpha = 0.24f)
    val level0Shadow: Color = DefaultShadowColor.copy(alpha = 0.18f)
    val level0ShadowWidth: Dp = 3.dp

    fun accentColor(tone: PadButtonTone): Color {
        return when (tone) {
            PadButtonTone.PRIMARY -> primaryAccent
            PadButtonTone.SECONDARY -> secondaryAccent
            PadButtonTone.TERTIARY -> tertiaryAccent
            PadButtonTone.DEFAULT -> primaryAccent
        }
    }

    fun onAccentColor(tone: PadButtonTone): Color {
        return when (tone) {
            PadButtonTone.PRIMARY -> onPrimaryAccent
            PadButtonTone.SECONDARY -> onSecondaryAccent
            PadButtonTone.TERTIARY -> onTertiaryAccent
            PadButtonTone.DEFAULT -> onPrimaryAccent
        }
    }

    fun compositeFill(pressed: Boolean): Color {
        return if (pressed) {
            primaryAccent.copy(alpha = 0.34f)
        } else {
            surfaceBase.copy(alpha = 0.32f)
        }
    }

    fun compositeBorder(pressed: Boolean): Color {
        return if (pressed) {
            primaryAccent.copy(alpha = 0.72f)
        } else {
            outlineBase.copy(alpha = 0.28f)
        }
    }

    fun foregroundFill(
        pressed: Boolean,
        tone: PadButtonTone = PadButtonTone.DEFAULT,
    ): Color {
        val accent = accentColor(tone)
        return if (pressed) {
            accent.copy(alpha = 0.82f)
        } else {
            when (tone) {
                PadButtonTone.DEFAULT -> onSurfaceBase.copy(alpha = 0.22f)
                PadButtonTone.PRIMARY -> accent.copy(alpha = 0.22f)
                PadButtonTone.SECONDARY -> accent.copy(alpha = 0.22f)
                PadButtonTone.TERTIARY -> accent.copy(alpha = 0.22f)
            }
        }
    }

    fun foregroundBorder(
        pressed: Boolean,
        tone: PadButtonTone = PadButtonTone.DEFAULT,
    ): Color {
        val accent = accentColor(tone)
        return if (pressed) {
            accent.copy(alpha = 0.96f)
        } else {
            when (tone) {
                PadButtonTone.DEFAULT -> onSurfaceBase.copy(alpha = 0.32f)
                else -> accent.copy(alpha = 0.56f)
            }
        }
    }

    fun icons(
        pressed: Boolean,
        tone: PadButtonTone = PadButtonTone.DEFAULT,
    ): Color {
        return if (pressed) {
            onAccentColor(tone)
        } else {
            onSurfaceBase.copy(alpha = 0.90f)
        }
    }
}

val LocalLemuroidPadTheme =
    compositionLocalOf<LemuroidPadTheme> {
        error("LemuroidPadTheme is missing")
    }
