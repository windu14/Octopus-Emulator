package com.swordfish.touchinput.radial.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.swordfish.lemuroid.common.compose.textUnit
import com.swordfish.touchinput.radial.LocalLemuroidPadTheme
import com.swordfish.touchinput.radial.PadButtonTone

@Composable
fun LemuroidButtonForeground(
    modifier: Modifier = Modifier,
    pressed: State<Boolean>,
    tone: PadButtonTone = PadButtonTone.DEFAULT,
    label: (@Composable BoxWithConstraintsScope.() -> Unit),
    icon: (@Composable BoxWithConstraintsScope.() -> Unit),
) {
    val theme = LocalLemuroidPadTheme.current
    val isPressed = pressed.value
    val pressProgress by
        animateFloatAsState(
            targetValue = if (isPressed) 1f else 0f,
            animationSpec =
                spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessHigh,
                ),
            label = "button_press_progress",
        )
    val pressScale = 1f - 0.13f * pressProgress

    GlassSurface(
        modifier =
            modifier
                .fillMaxSize()
                .padding(theme.foregroundPadding)
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                    translationY = (2f * density) * pressProgress
                },
        fillColor = theme.foregroundFill(isPressed, tone),
        borderColor = theme.foregroundBorder(isPressed, tone),
        shadowColor = if (isPressed) theme.accentColor(tone).copy(alpha = 0.50f) else theme.level3Shadow,
        shadowWidth = theme.level3ShadowWidth,
        content = {
            icon()
            label()
        },
    )
}

@Composable
fun LemuroidButtonForeground(
    modifier: Modifier = Modifier,
    pressed: State<Boolean>,
    label: String? = null,
    icon: Int? = null,
    iconScale: Float = 0.5f,
    labelScale: Float = 1.0f,
    tone: PadButtonTone = PadButtonTone.DEFAULT,
) {
    LemuroidButtonForeground(
        modifier = modifier,
        pressed = pressed,
        tone = tone,
        label = { LemuroidButtonForegroundLabel(label, labelScale, pressed, tone) },
        icon = { LemuroidButtonForegroundIcon(icon, iconScale, pressed, tone) },
    )
}

@Composable
private fun BoxWithConstraintsScope.LemuroidButtonForegroundIcon(
    icon: Int?,
    scale: Float,
    pressedState: State<Boolean>,
    tone: PadButtonTone,
) {
    if (icon == null) return

    Icon(
        modifier = Modifier.size(maxWidth * scale, maxHeight * scale),
        painter = painterResource(icon),
        contentDescription = "",
        tint = LocalLemuroidPadTheme.current.icons(pressedState.value, tone),
    )
}

@Composable
private fun BoxWithConstraintsScope.LemuroidButtonForegroundLabel(
    label: String?,
    scale: Float,
    pressedState: State<Boolean>,
    tone: PadButtonTone,
) {
    if (label == null) return
    val fontSize = minOf(maxHeight * 0.5f * scale, maxWidth / label.length * scale)
    Text(
        modifier = Modifier.wrapContentSize(),
        textAlign = TextAlign.Center,
        fontWeight = FontWeight.Bold,
        text = label,
        color = LocalLemuroidPadTheme.current.icons(pressedState.value, tone),
        fontSize = fontSize.textUnit(),
    )
}
