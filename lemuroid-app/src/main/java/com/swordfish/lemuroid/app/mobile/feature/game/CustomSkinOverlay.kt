package com.swordfish.lemuroid.app.mobile.feature.game

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.octopus.emulator.R
import com.swordfish.lemuroid.app.shared.settings.HapticFeedbackMode
import com.swordfish.lemuroid.app.shared.skins.GamepadSkinConfig
import com.swordfish.lemuroid.app.shared.skins.SkinButtonId
import java.io.File
import kotlin.math.abs

@Composable
fun rememberSkinImageBitmap(imagePath: String?): ImageBitmap? {
    return remember(imagePath) {
        if (imagePath.isNullOrBlank() || !File(imagePath).exists()) {
            null
        } else {
            runCatching { BitmapFactory.decodeFile(imagePath)?.asImageBitmap() }.getOrNull()
        }
    }
}

/**
 * Renders the sampled top/bottom background fill and opaque skin image behind the game viewport.
 */
@Composable
fun CustomSkinOpaqueBackground(
    skinConfig: GamepadSkinConfig,
    skinBitmap: ImageBitmap?,
    modifier: Modifier = Modifier,
) {
    val topColor = Color(skinConfig.topFillColorArgb.toInt())
    val bottomColor = Color(skinConfig.bottomFillColorArgb.toInt())

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(topColor, bottomColor)))
                .testTag("custom_skin_opaque_background"),
    ) {
        if (skinBitmap != null) {
            Image(
                bitmap = skinBitmap,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                alignment = Alignment.BottomCenter,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/**
 * Renders the top/bottom sampled filler bands strictly outside [imageRect] and overlays
 * a PNG skin with a transparent screen cutout ON TOP of GLRetroView without blocking touches.
 */
@Composable
fun CustomSkinTransparentOverlay(
    skinConfig: GamepadSkinConfig,
    skinBitmap: ImageBitmap?,
    imageRect: Rect,
    modifier: Modifier = Modifier,
) {
    val topColor = Color(skinConfig.topFillColorArgb.toInt())
    val bottomColor = Color(skinConfig.bottomFillColorArgb.toInt())

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .testTag("custom_skin_transparent_overlay"),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (imageRect.top > 0f) {
                drawRect(
                    color = topColor,
                    topLeft = Offset.Zero,
                    size = Size(size.width, imageRect.top + 1f),
                )
            }
            if (imageRect.bottom < size.height) {
                drawRect(
                    color = bottomColor,
                    topLeft = Offset(0f, imageRect.bottom - 1f),
                    size = Size(size.width, (size.height - imageRect.bottom).coerceAtLeast(0f) + 1f),
                )
            }
            if (imageRect.left > 0f) {
                drawRect(
                    brush = Brush.verticalGradient(listOf(topColor, bottomColor)),
                    topLeft = Offset(0f, imageRect.top),
                    size = Size(imageRect.left + 1f, imageRect.height),
                )
            }
            if (imageRect.right < size.width) {
                drawRect(
                    brush = Brush.verticalGradient(listOf(topColor, bottomColor)),
                    topLeft = Offset(imageRect.right - 1f, imageRect.top),
                    size = Size((size.width - imageRect.right).coerceAtLeast(0f) + 1f, imageRect.height),
                )
            }
        }
        if (skinBitmap != null) {
            Image(
                bitmap = skinBitmap,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                alignment = Alignment.BottomCenter,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/**
 * Multitouch calibrated hitbox layer for Custom Gamepad Skins.
 * Tracks all active pointers simultaneously (D-Pad + A/B/X/Y + L/R + Start/Select),
 * renders subtle white-neutral touch glow on pressed buttons, and exposes a subtle
 * quick-menu button in the top-end corner.
 */
@Composable
fun CustomSkinTouchLayer(
    skinConfig: GamepadSkinConfig,
    imageRect: Rect,
    hapticFeedbackMode: HapticFeedbackMode,
    onButtonStateChanged: (Int, Boolean) -> Unit,
    onDpadDirectionChanged: (Float, Float) -> Unit,
    onOpenMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val currentButtonCallback by rememberUpdatedState(onButtonStateChanged)
    val currentDpadCallback by rememberUpdatedState(onDpadDirectionChanged)
    val currentHapticMode by rememberUpdatedState(hapticFeedbackMode)

    var pressedButtons by remember(skinConfig.systemId) { mutableStateOf<Set<SkinButtonId>>(emptySet()) }
    var activeDpadAxis by remember(skinConfig.systemId) { mutableStateOf(Offset.Zero) }

    // Ensure all held keys are released if skin mode is toggled off or disposed
    DisposableEffect(skinConfig.systemId) {
        onDispose {
            pressedButtons.forEach { id ->
                if (id != SkinButtonId.DPAD) {
                    currentButtonCallback(id.libretroKeyCode, false)
                }
            }
            if (activeDpadAxis != Offset.Zero) {
                currentDpadCallback(0f, 0f)
            }
        }
    }

    val buttonRects =
        remember(skinConfig.buttons, imageRect) {
            skinConfig.buttons.associate { btn ->
                btn.id to btn.toScreenRect(imageRect)
            }
        }

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .pointerInput(buttonRects) {
                    var lastPressed = emptySet<SkinButtonId>()
                    var lastDpad = Offset.Zero

                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            val activePositions =
                                event.changes
                                    .filter { it.pressed }
                                    .map { it.position }

                            val nextPressed = mutableSetOf<SkinButtonId>()
                            var dpadX = 0f
                            var dpadY = 0f
                            var consumedAny = false

                            for (pos in activePositions) {
                                var hitThisPointer = false
                                for ((id, rect) in buttonRects) {
                                    val padX = rect.width * if (id == SkinButtonId.DPAD) 0.16f else 0.12f
                                    val padY = rect.height * if (id == SkinButtonId.DPAD) 0.16f else 0.12f
                                    val expanded =
                                        Rect(
                                            left = rect.left - padX,
                                            top = rect.top - padY,
                                            right = rect.right + padX,
                                            bottom = rect.bottom + padY,
                                        )
                                    if (expanded.contains(pos)) {
                                        hitThisPointer = true
                                        nextPressed.add(id)
                                        if (id == SkinButtonId.DPAD && rect.width > 0f && rect.height > 0f) {
                                            val nx = ((pos.x - rect.center.x) / (rect.width * 0.5f)).coerceIn(-1f, 1f)
                                            val ny = ((pos.y - rect.center.y) / (rect.height * 0.5f)).coerceIn(-1f, 1f)
                                            if (abs(nx) >= DPAD_DEADZONE) {
                                                dpadX = if (nx > 0f) 1f else -1f
                                            }
                                            if (abs(ny) >= DPAD_DEADZONE) {
                                                dpadY = if (ny > 0f) 1f else -1f
                                            }
                                        }
                                    }
                                }
                                if (hitThisPointer) {
                                    consumedAny = true
                                }
                            }

                            if (consumedAny || lastPressed.isNotEmpty()) {
                                event.changes.forEach { change ->
                                    if (consumedAny || !change.pressed) {
                                        change.consume()
                                    }
                                }
                            }

                            // Diff non-D-Pad button transitions
                            val newlyPressed = nextPressed - lastPressed
                            val newlyReleased = lastPressed - nextPressed

                            newlyPressed.forEach { id ->
                                if (id != SkinButtonId.DPAD) {
                                    currentButtonCallback(id.libretroKeyCode, true)
                                }
                                if (currentHapticMode != HapticFeedbackMode.NONE) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }
                            newlyReleased.forEach { id ->
                                if (id != SkinButtonId.DPAD) {
                                    currentButtonCallback(id.libretroKeyCode, false)
                                }
                                if (currentHapticMode == HapticFeedbackMode.PRESS_RELEASE) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }

                            val nextDpad = Offset(dpadX, dpadY)
                            if (nextDpad != lastDpad) {
                                currentDpadCallback(nextDpad.x, nextDpad.y)
                                if (nextDpad != Offset.Zero &&
                                    lastDpad == Offset.Zero &&
                                    currentHapticMode != HapticFeedbackMode.NONE
                                ) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }

                            lastPressed = nextPressed
                            lastDpad = nextDpad
                            pressedButtons = nextPressed
                            activeDpadAxis = nextDpad
                        }
                    }
                }
                .testTag("custom_skin_touch_layer"),
    ) {
        // Soft translucent white-neutral press glow feedback
        if (skinConfig.touchGlowEnabled && (pressedButtons.isNotEmpty() || activeDpadAxis != Offset.Zero)) {
            val opacity = skinConfig.clampedHighlightOpacity
            Canvas(modifier = Modifier.fillMaxSize()) {
                pressedButtons.forEach { id ->
                    val rect = buttonRects[id] ?: return@forEach
                    when (id) {
                        SkinButtonId.DPAD -> {
                            val dirOffset =
                                Offset(
                                    x = rect.center.x + activeDpadAxis.x * rect.width * 0.28f,
                                    y = rect.center.y + activeDpadAxis.y * rect.height * 0.28f,
                                )
                            val radius = (minOf(rect.width, rect.height) * 0.36f).coerceAtLeast(18f)
                            drawCircle(
                                brush =
                                    Brush.radialGradient(
                                        colors =
                                            listOf(
                                                Color.White.copy(alpha = (opacity * 1.15f).coerceAtMost(0.85f)),
                                                Color.White.copy(alpha = opacity * 0.35f),
                                                Color.Transparent,
                                            ),
                                        center = dirOffset,
                                        radius = radius,
                                    ),
                                radius = radius,
                                center = dirOffset,
                            )
                        }

                        SkinButtonId.A, SkinButtonId.B, SkinButtonId.X, SkinButtonId.Y -> {
                            val radius = (maxOf(rect.width, rect.height) * 0.56f).coerceAtLeast(18f)
                            drawCircle(
                                brush =
                                    Brush.radialGradient(
                                        colors =
                                            listOf(
                                                Color.White.copy(alpha = (opacity * 1.2f).coerceAtMost(0.85f)),
                                                Color.White.copy(alpha = opacity * 0.45f),
                                                Color.Transparent,
                                            ),
                                        center = rect.center,
                                        radius = radius,
                                    ),
                                radius = radius,
                                center = rect.center,
                            )
                        }

                        else -> {
                            val corner = minOf(rect.width, rect.height) * 0.45f
                            drawRoundRect(
                                color = Color.White.copy(alpha = opacity),
                                topLeft = Offset(rect.left, rect.top),
                                size = Size(rect.width, rect.height),
                                cornerRadius = CornerRadius(corner, corner),
                            )
                        }
                    }
                }
            }
        }

        // Compact, unobtrusive 48dp Quick Menu button so user can always reach GameMenu in custom skin mode
        Surface(
            shape = CircleShape,
            color = Color.Black.copy(alpha = 0.42f),
            contentColor = Color.White.copy(alpha = 0.88f),
            modifier =
                Modifier
                    .align(Alignment.TopEnd)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.End))
                    .padding(top = 8.dp, end = 8.dp),
        ) {
            IconButton(
                onClick = onOpenMenu,
                modifier = Modifier.testTag("custom_skin_quick_menu_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = stringResource(R.string.game_menu_settings),
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

private const val DPAD_DEADZONE = 0.18f
