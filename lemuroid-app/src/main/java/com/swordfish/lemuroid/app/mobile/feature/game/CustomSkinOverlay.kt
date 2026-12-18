package com.swordfish.lemuroid.app.mobile.feature.game

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.octopus.emulator.R
import com.swordfish.lemuroid.app.shared.settings.HapticFeedbackMode
import com.swordfish.lemuroid.app.shared.skins.GamepadSkinConfig
import com.swordfish.lemuroid.app.shared.skins.SkinButtonId
import com.swordfish.lemuroid.app.shared.skins.SkinButtonLayout
import java.io.File
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Pre-decoded skin artwork and per-button cropped textures cached once per calibration change
 * so physical press animations never allocate Bitmaps during gameplay frames.
 */
data class SkinRenderAssets(
    val fullBitmap: ImageBitmap,
    val buttonCrops: Map<SkinButtonId, ImageBitmap>,
)

@Composable
fun rememberSkinRenderAssets(
    imagePath: String?,
    buttons: List<SkinButtonLayout>,
): SkinRenderAssets? {
    return remember(imagePath, buttons) {
        if (imagePath.isNullOrBlank() || !File(imagePath).exists()) {
            return@remember null
        }
        runCatching {
            val rawBitmap = BitmapFactory.decodeFile(imagePath) ?: return@runCatching null
            val bmpW = rawBitmap.width
            val bmpH = rawBitmap.height
            if (bmpW <= 0 || bmpH <= 0) {
                rawBitmap.recycle()
                return@runCatching null
            }

            val crops = HashMap<SkinButtonId, ImageBitmap>(buttons.size)
            for (button in buttons) {
                val left = ((button.centerX - button.width / 2f) * bmpW).roundToInt().coerceIn(0, bmpW - 1)
                val top = ((button.centerY - button.height / 2f) * bmpH).roundToInt().coerceIn(0, bmpH - 1)
                val right = ((button.centerX + button.width / 2f) * bmpW).roundToInt().coerceIn(left + 1, bmpW)
                val bottom = ((button.centerY + button.height / 2f) * bmpH).roundToInt().coerceIn(top + 1, bmpH)
                val cropW = (right - left).coerceAtLeast(1)
                val cropH = (bottom - top).coerceAtLeast(1)
                val cropped = Bitmap.createBitmap(rawBitmap, left, top, cropW, cropH)
                crops[button.id] = cropped.asImageBitmap()
            }

            SkinRenderAssets(
                fullBitmap = rawBitmap.asImageBitmap(),
                buttonCrops = crops,
            )
        }.getOrNull()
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
 * Multitouch calibrated hitbox layer for 1-PNG Custom Gamepad Skins.
 * Tracks all active pointers simultaneously (D-Pad + A/B/X/Y + L/R + Start/Select + optional Menu),
 * renders zero-allocation "Auto-Crop Push" physical button animations and 8-way directional D-Pad
 * tilt using Material 3 Expressive spring motion, and triggers edge-only virtual key haptics.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CustomSkinTouchLayer(
    skinConfig: GamepadSkinConfig,
    skinAssets: SkinRenderAssets?,
    imageRect: Rect,
    hapticFeedbackMode: HapticFeedbackMode,
    onButtonStateChanged: (Int, Boolean) -> Unit,
    onDpadDirectionChanged: (Float, Float) -> Unit,
    onOpenMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hostView = LocalView.current
    val currentButtonCallback by rememberUpdatedState(onButtonStateChanged)
    val currentDpadCallback by rememberUpdatedState(onDpadDirectionChanged)
    val currentOpenMenuCallback by rememberUpdatedState(onOpenMenu)
    val currentHapticMode by rememberUpdatedState(hapticFeedbackMode)

    var pressedButtons by remember(skinConfig.systemId) { mutableStateOf<Set<SkinButtonId>>(emptySet()) }
    var activeDpadAxis by remember(skinConfig.systemId) { mutableStateOf(Offset.Zero) }

    // Ensure all held keys are released cleanly if skin mode is toggled off or disposed
    DisposableEffect(skinConfig.systemId) {
        onDispose {
            pressedButtons.forEach { id ->
                if (id != SkinButtonId.DPAD && id != SkinButtonId.MENU) {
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

                            // Diff button state transitions (edge-triggered)
                            val newlyPressed = nextPressed - lastPressed
                            val newlyReleased = lastPressed - nextPressed

                            newlyPressed.forEach { id ->
                                when (id) {
                                    SkinButtonId.DPAD -> Unit
                                    SkinButtonId.MENU -> {
                                        if (currentHapticMode != HapticFeedbackMode.NONE) {
                                            hostView.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                                        }
                                        currentOpenMenuCallback()
                                    }

                                    else -> {
                                        currentButtonCallback(id.libretroKeyCode, true)
                                        if (currentHapticMode != HapticFeedbackMode.NONE) {
                                            hostView.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                                        }
                                    }
                                }
                            }
                            newlyReleased.forEach { id ->
                                if (id != SkinButtonId.DPAD && id != SkinButtonId.MENU) {
                                    currentButtonCallback(id.libretroKeyCode, false)
                                    if (currentHapticMode == HapticFeedbackMode.PRESS_RELEASE) {
                                        hostView.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                                    }
                                }
                            }

                            val nextDpad = Offset(dpadX, dpadY)
                            if (nextDpad != lastDpad) {
                                currentDpadCallback(nextDpad.x, nextDpad.y)
                                val enteredNewDirection =
                                    (nextDpad.x != 0f && nextDpad.x != lastDpad.x) ||
                                        (nextDpad.y != 0f && nextDpad.y != lastDpad.y)
                                if (enteredNewDirection && currentHapticMode != HapticFeedbackMode.NONE) {
                                    hostView.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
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
        // Non-interactive visual push overlay (zero touch interference, zero Bitmap allocations)
        if (skinConfig.touchGlowEnabled) {
            val highlightScale = (skinConfig.clampedHighlightOpacity / GamepadSkinConfig.DEFAULT_HIGHLIGHT_OPACITY)
                .coerceIn(0.45f, 1.8f)

            skinConfig.buttons.forEach { button ->
                val rect = buttonRects[button.id] ?: return@forEach
                if (rect.width <= 1f || rect.height <= 1f) return@forEach
                val crop = skinAssets?.buttonCrops?.get(button.id)

                if (button.id == SkinButtonId.DPAD) {
                    SkinDpadPushVisual(
                        rect = rect,
                        cropBitmap = crop,
                        dpadAxis = activeDpadAxis,
                        highlightScale = highlightScale,
                    )
                } else {
                    SkinButtonPushVisual(
                        buttonId = button.id,
                        rect = rect,
                        cropBitmap = crop,
                        isPressed = button.id in pressedButtons,
                        highlightScale = highlightScale,
                    )
                }
            }
        }

        // Show subtle 48dp quick-menu shortcut only when no on-skin MENU hitbox is calibrated
        if (!skinConfig.hasMenuButton()) {
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.42f),
                contentColor = Color.White.copy(alpha = 0.88f),
                modifier =
                    Modifier
                        .align(Alignment.TopEnd)
                        .windowInsetsPadding(
                            WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.End),
                        )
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
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SkinButtonPushVisual(
    buttonId: SkinButtonId,
    rect: Rect,
    cropBitmap: ImageBitmap?,
    isPressed: Boolean,
    highlightScale: Float,
) {
    val pressProgress by animateFloatAsState(
        targetValue = if (isPressed) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "skin_button_push_${buttonId.name}",
    )

    if (pressProgress <= 0.01f) return

    val density = LocalDensity.current
    val widthDp = with(density) { rect.width.toDp() }
    val heightDp = with(density) { rect.height.toDp() }
    val offset = IntOffset(rect.left.roundToInt(), rect.top.roundToInt())
    val pushDepthPx = with(density) { BUTTON_PUSH_DEPTH_DP.toPx() }
    val buttonShape: Shape =
        when (buttonId) {
            SkinButtonId.L, SkinButtonId.R -> RoundedCornerShape(percent = 36)
            else -> CircleShape
        }
    val pitAlpha = (0.35f * pressProgress * highlightScale).coerceIn(0f, 0.52f)
    val darkenAlpha = (0.12f * pressProgress * highlightScale).coerceIn(0f, 0.28f)

    // Base recessed dark pit at the original button position
    Box(
        modifier =
            Modifier
                .offset { offset }
                .size(width = widthDp, height = heightDp)
                .clip(buttonShape)
                .background(Color.Black.copy(alpha = pitAlpha)),
    )

    // Cropped button cap sinking physically into the pit with spring motion
    Box(
        modifier =
            Modifier
                .offset { offset }
                .size(width = widthDp, height = heightDp)
                .graphicsLayer {
                    val scale = 1f - (1f - BUTTON_PRESSED_SCALE) * pressProgress
                    scaleX = scale
                    scaleY = scale
                    translationY = pushDepthPx * pressProgress
                    shape = buttonShape
                    clip = true
                },
    ) {
        if (cropBitmap != null) {
            Image(
                bitmap = cropBitmap,
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = darkenAlpha)),
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SkinDpadPushVisual(
    rect: Rect,
    cropBitmap: ImageBitmap?,
    dpadAxis: Offset,
    highlightScale: Float,
) {
    val spatialSpec = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    val animX by animateFloatAsState(
        targetValue = dpadAxis.x,
        animationSpec = spatialSpec,
        label = "skin_dpad_push_x",
    )
    val animY by animateFloatAsState(
        targetValue = dpadAxis.y,
        animationSpec = spatialSpec,
        label = "skin_dpad_push_y",
    )

    val magnitude = max(abs(animX), abs(animY)).coerceIn(0f, 1f)
    if (magnitude <= 0.01f) return

    val density = LocalDensity.current
    val widthDp = with(density) { rect.width.toDp() }
    val heightDp = with(density) { rect.height.toDp() }
    val offset = IntOffset(rect.left.roundToInt(), rect.top.roundToInt())
    val shiftPx = with(density) { DPAD_PUSH_SHIFT_DP.toPx() }
    val dpadShape = RoundedCornerShape(16.dp)
    val pitAlpha = (0.28f * magnitude * highlightScale).coerceIn(0f, 0.44f)
    val armShadeAlpha = (0.22f * magnitude * highlightScale).coerceIn(0f, 0.36f)

    // Subtle recessed pit underneath tilted D-Pad
    Box(
        modifier =
            Modifier
                .offset { offset }
                .size(width = widthDp, height = heightDp)
                .clip(dpadShape)
                .background(Color.Black.copy(alpha = pitAlpha)),
    )

    // Pre-cropped D-Pad tilting realistically toward the pressed direction (8-way)
    Box(
        modifier =
            Modifier
                .offset { offset }
                .size(width = widthDp, height = heightDp)
                .graphicsLayer {
                    cameraDistance = 12f * density.density
                    rotationX = -animY * DPAD_TILT_DEGREES
                    rotationY = animX * DPAD_TILT_DEGREES
                    translationX = animX * shiftPx
                    translationY = animY * shiftPx
                    val scale = 1f - 0.025f * magnitude
                    scaleX = scale
                    scaleY = scale
                    shape = dpadShape
                    clip = true
                },
    ) {
        if (cropBitmap != null) {
            Image(
                bitmap = cropBitmap,
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize(),
            )
        }
        // Subtle directional shadow gradient over the depressed D-Pad arm
        Canvas(modifier = Modifier.fillMaxSize()) {
            val focus =
                Offset(
                    x = size.width * (0.5f + animX * 0.32f),
                    y = size.height * (0.5f + animY * 0.32f),
                )
            val radius = max(size.width, size.height) * 0.52f
            drawRect(
                brush =
                    Brush.radialGradient(
                        colors =
                            listOf(
                                Color.Black.copy(alpha = armShadeAlpha),
                                Color.Black.copy(alpha = armShadeAlpha * 0.35f),
                                Color.Transparent,
                            ),
                        center = focus,
                        radius = radius,
                    ),
            )
        }
    }
}

private const val DPAD_DEADZONE = 0.18f
private const val BUTTON_PRESSED_SCALE = 0.94f
private val BUTTON_PUSH_DEPTH_DP = 2.5.dp
private val DPAD_PUSH_SHIFT_DP = 1.5.dp
private const val DPAD_TILT_DEGREES = 6f
