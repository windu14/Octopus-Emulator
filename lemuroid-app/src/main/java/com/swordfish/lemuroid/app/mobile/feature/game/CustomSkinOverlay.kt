package com.swordfish.lemuroid.app.mobile.feature.game

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.octopus.emulator.R
import com.swordfish.lemuroid.app.mobile.shared.compose.ui.OctopusTheme
import com.swordfish.lemuroid.app.shared.settings.HapticFeedbackMode
import com.swordfish.lemuroid.app.shared.skins.GamepadSkinConfig
import com.swordfish.lemuroid.app.shared.skins.GamepadSkinPresets
import com.swordfish.lemuroid.app.shared.skins.SkinButtonId
import com.swordfish.lemuroid.app.shared.skins.SkinButtonLayout
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Pre-sliced transparent button sprites extracted once per imported skin & calibration.
 * Rendering each button independently prevents any static ghosting when buttons depress or tilt,
 * and avoids per-frame Bitmap allocations during gameplay.
 */
data class SkinRenderAssets(
    val buttonCrops: Map<SkinButtonId, ImageBitmap>,
)

private object SkinRenderAssetCache {
    private const val MAX_ENTRIES = 4
    private val cache = ConcurrentHashMap<String, SkinRenderAssets>()

    fun buildKey(
        imagePath: String,
        lastModified: Long,
        buttons: List<SkinButtonLayout>,
    ): String {
        val layoutSig =
            buttons.joinToString(";") { b ->
                "${b.id.name}:${b.centerX}:${b.centerY}:${b.width}:${b.height}"
            }
        return "$imagePath|$lastModified|$layoutSig"
    }

    fun get(key: String): SkinRenderAssets? = cache[key]

    fun put(
        key: String,
        assets: SkinRenderAssets,
    ) {
        if (cache.size >= MAX_ENTRIES) {
            cache.clear()
        }
        cache[key] = assets
    }
}

@Composable
fun rememberSkinRenderAssets(
    imagePath: String?,
    buttons: List<SkinButtonLayout>,
): SkinRenderAssets? {
    var assets by remember(imagePath, buttons) {
        val initial =
            if (!imagePath.isNullOrBlank()) {
                val file = File(imagePath)
                if (file.exists()) {
                    SkinRenderAssetCache.get(
                        SkinRenderAssetCache.buildKey(imagePath, file.lastModified(), buttons),
                    )
                } else {
                    null
                }
            } else {
                null
            }
        mutableStateOf(initial)
    }

    LaunchedEffect(imagePath, buttons) {
        if (imagePath.isNullOrBlank()) {
            assets = null
            return@LaunchedEffect
        }
        val decoded =
            withContext(Dispatchers.IO) {
                val file = File(imagePath)
                if (!file.exists()) return@withContext null
                val cacheKey = SkinRenderAssetCache.buildKey(imagePath, file.lastModified(), buttons)
                SkinRenderAssetCache.get(cacheKey)?.let { return@withContext it }

                runCatching {
                    val options =
                        BitmapFactory.Options().apply {
                            inPreferredConfig = Bitmap.Config.ARGB_8888
                        }
                    val rawBitmap = BitmapFactory.decodeFile(imagePath, options) ?: return@runCatching null
                    try {
                        val bmpW = rawBitmap.width
                        val bmpH = rawBitmap.height
                        if (bmpW <= 0 || bmpH <= 0) return@runCatching null

                        val crops = HashMap<SkinButtonId, ImageBitmap>(buttons.size)
                        for (button in buttons) {
                            val left = ((button.centerX - button.width / 2f) * bmpW).roundToInt().coerceIn(0, bmpW - 1)
                            val top = ((button.centerY - button.height / 2f) * bmpH).roundToInt().coerceIn(0, bmpH - 1)
                            val right =
                                ((button.centerX + button.width / 2f) * bmpW).roundToInt().coerceIn(left + 1, bmpW)
                            val bottom =
                                ((button.centerY + button.height / 2f) * bmpH).roundToInt().coerceIn(top + 1, bmpH)
                            val cropW = (right - left).coerceAtLeast(1)
                            val cropH = (bottom - top).coerceAtLeast(1)
                            val cropped = Bitmap.createBitmap(rawBitmap, left, top, cropW, cropH)
                            crops[button.id] = cropped.asImageBitmap()
                        }

                        SkinRenderAssets(buttonCrops = crops).also {
                            SkinRenderAssetCache.put(cacheKey, it)
                        }
                    } finally {
                        rawBitmap.recycle()
                    }
                }.getOrNull()
            }
        assets = decoded
    }

    return assets
}

/**
 * Transparent per-button controller skin overlay with multitouch hitboxes.
 * Draws NO background color fill and NO static full-PNG behind the buttons:
 * every calibrated button is rendered independently from its pre-sliced ImageBitmap so
 * physical depression and 8-way D-Pad 3D tilt happen with zero ghosting.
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
    onMechButtonDown: (SkinButtonId) -> Unit = {},
    onMechButtonUp: (SkinButtonId) -> Unit = {},
    onMechDpadTick: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val hostView = LocalView.current
    val currentButtonCallback by rememberUpdatedState(onButtonStateChanged)
    val currentDpadCallback by rememberUpdatedState(onDpadDirectionChanged)
    val currentOpenMenuCallback by rememberUpdatedState(onOpenMenu)
    val currentMechDownCallback by rememberUpdatedState(onMechButtonDown)
    val currentMechUpCallback by rememberUpdatedState(onMechButtonUp)
    val currentMechDpadCallback by rememberUpdatedState(onMechDpadTick)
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

                            // Diff button state transitions (strictly edge-triggered)
                            val newlyPressed = nextPressed - lastPressed
                            val newlyReleased = lastPressed - nextPressed

                            newlyPressed.forEach { id ->
                                when (id) {
                                    SkinButtonId.DPAD -> Unit
                                    SkinButtonId.MENU -> {
                                        currentMechDownCallback(id)
                                        if (currentHapticMode != HapticFeedbackMode.NONE) {
                                            hostView.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                                        }
                                        currentOpenMenuCallback()
                                    }

                                    else -> {
                                        currentButtonCallback(id.libretroKeyCode, true)
                                        currentMechDownCallback(id)
                                        if (currentHapticMode != HapticFeedbackMode.NONE) {
                                            hostView.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                                        }
                                    }
                                }
                            }
                            newlyReleased.forEach { id ->
                                if (id != SkinButtonId.DPAD && id != SkinButtonId.MENU) {
                                    currentButtonCallback(id.libretroKeyCode, false)
                                    currentMechUpCallback(id)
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
                                if (enteredNewDirection) {
                                    currentMechDpadCallback()
                                    if (currentHapticMode != HapticFeedbackMode.NONE) {
                                        hostView.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                                    }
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
        val highlightScale =
            if (skinConfig.touchGlowEnabled) {
                (skinConfig.clampedHighlightOpacity / GamepadSkinConfig.DEFAULT_HIGHLIGHT_OPACITY)
                    .coerceIn(0.55f, 1.75f)
            } else {
                0f
            }

        // Independent per-button rendering (100% transparent backdrop, zero ghosting)
        skinConfig.buttons.forEach { button ->
            val rect = buttonRects[button.id] ?: return@forEach
            if (rect.width <= 1f || rect.height <= 1f) return@forEach
            val crop = skinAssets?.buttonCrops?.get(button.id) ?: return@forEach

            if (button.id == SkinButtonId.DPAD) {
                TransparentSkinDpadSprite(
                    rect = rect,
                    cropBitmap = crop,
                    dpadAxis = activeDpadAxis,
                    highlightScale = highlightScale,
                )
            } else {
                TransparentSkinButtonSprite(
                    buttonId = button.id,
                    rect = rect,
                    cropBitmap = crop,
                    isPressed = button.id in pressedButtons,
                    highlightScale = highlightScale,
                )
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
private fun TransparentSkinButtonSprite(
    buttonId: SkinButtonId,
    rect: Rect,
    cropBitmap: ImageBitmap,
    isPressed: Boolean,
    highlightScale: Float,
) {
    val pressProgress by animateFloatAsState(
        targetValue = if (isPressed) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "skin_button_depress_${buttonId.name}",
    )

    val density = LocalDensity.current
    val widthDp = with(density) { rect.width.toDp() }
    val heightDp = with(density) { rect.height.toDp() }
    val offset = IntOffset(rect.left.roundToInt(), rect.top.roundToInt())
    val pushDepthPx = with(density) { BUTTON_PUSH_DEPTH_DP.toPx() }
    val darkenAlpha = (0.20f * pressProgress * highlightScale.coerceAtLeast(0.65f)).coerceIn(0f, 0.34f)
    val pressFilter =
        if (darkenAlpha > 0.005f) {
            ColorFilter.tint(Color.Black.copy(alpha = darkenAlpha), BlendMode.SrcAtop)
        } else {
            null
        }
    val ringAlpha = (0.38f * pressProgress * highlightScale).coerceIn(0f, 0.65f)
    val accentColor = MaterialTheme.colorScheme.primary

    Box(
        modifier =
            Modifier
                .offset { offset }
                .size(width = widthDp, height = heightDp),
    ) {
        if (ringAlpha > 0.01f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val radius = (minOf(size.width, size.height) * 0.52f) * (0.86f + 0.14f * pressProgress)
                drawCircle(
                    brush =
                        Brush.radialGradient(
                            colors =
                                listOf(
                                    accentColor.copy(alpha = ringAlpha * 0.45f),
                                    Color.White.copy(alpha = ringAlpha * 0.18f),
                                    Color.Transparent,
                                ),
                            center = center,
                            radius = radius * 1.15f,
                        ),
                    radius = radius * 1.15f,
                    center = center,
                )
                drawCircle(
                    color = Color.White.copy(alpha = ringAlpha * 0.72f),
                    radius = radius,
                    center = center,
                    style = Stroke(width = 2.dp.toPx()),
                )
            }
        }

        Image(
            bitmap = cropBitmap,
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            colorFilter = pressFilter,
            modifier =
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val scale = 1f - (1f - BUTTON_PRESSED_SCALE) * pressProgress
                        scaleX = scale
                        scaleY = scale
                        translationY = pushDepthPx * pressProgress
                    },
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun TransparentSkinDpadSprite(
    rect: Rect,
    cropBitmap: ImageBitmap,
    dpadAxis: Offset,
    highlightScale: Float,
) {
    val spatialSpec = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    val animX by animateFloatAsState(
        targetValue = dpadAxis.x,
        animationSpec = spatialSpec,
        label = "skin_dpad_tilt_x",
    )
    val animY by animateFloatAsState(
        targetValue = dpadAxis.y,
        animationSpec = spatialSpec,
        label = "skin_dpad_tilt_y",
    )

    val magnitude = max(abs(animX), abs(animY)).coerceIn(0f, 1f)
    val density = LocalDensity.current
    val widthDp = with(density) { rect.width.toDp() }
    val heightDp = with(density) { rect.height.toDp() }
    val offset = IntOffset(rect.left.roundToInt(), rect.top.roundToInt())
    val shiftPx = with(density) { DPAD_PUSH_SHIFT_DP.toPx() }
    val darkenAlpha = (0.16f * magnitude * highlightScale.coerceAtLeast(0.65f)).coerceIn(0f, 0.28f)
    val pressFilter =
        if (darkenAlpha > 0.005f) {
            ColorFilter.tint(Color.Black.copy(alpha = darkenAlpha), BlendMode.SrcAtop)
        } else {
            null
        }
    val glowAlpha = (0.40f * magnitude * highlightScale).coerceIn(0f, 0.65f)
    val accentColor = MaterialTheme.colorScheme.primary

    Box(
        modifier =
            Modifier
                .offset { offset }
                .size(width = widthDp, height = heightDp),
    ) {
        if (glowAlpha > 0.01f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val spotCenter =
                    Offset(
                        x = center.x + animX * size.width * 0.26f,
                        y = center.y + animY * size.height * 0.26f,
                    )
                val spotRadius = minOf(size.width, size.height) * 0.34f
                drawCircle(
                    brush =
                        Brush.radialGradient(
                            colors =
                                listOf(
                                    accentColor.copy(alpha = glowAlpha * 0.55f),
                                    Color.White.copy(alpha = glowAlpha * 0.22f),
                                    Color.Transparent,
                                ),
                            center = spotCenter,
                            radius = spotRadius,
                        ),
                    radius = spotRadius,
                    center = spotCenter,
                )
            }
        }

        Image(
            bitmap = cropBitmap,
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            colorFilter = pressFilter,
            modifier =
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        cameraDistance = 12f * density.density
                        rotationX = -animY * DPAD_TILT_DEGREES
                        rotationY = animX * DPAD_TILT_DEGREES
                        translationX = animX * shiftPx
                        translationY = animY * shiftPx
                        val scale = 1f - 0.055f * magnitude
                        scaleX = scale
                        scaleY = scale
                    },
        )
    }
}

private const val DPAD_DEADZONE = 0.18f
private const val BUTTON_PRESSED_SCALE = 0.86f
private val BUTTON_PUSH_DEPTH_DP = 4.dp
private val DPAD_PUSH_SHIFT_DP = 2.5.dp
private const val DPAD_TILT_DEGREES = 11f

@Preview(showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun CustomSkinTouchLayerPreview() {
    OctopusTheme(darkTheme = true, dynamicColor = false) {
        CustomSkinTouchLayer(
            skinConfig =
                GamepadSkinConfig(
                    systemId = GamepadSkinConfig.SYSTEM_GBA,
                    buttons = GamepadSkinPresets.defaultButtons(GamepadSkinConfig.SYSTEM_GBA),
                ),
            skinAssets = null,
            imageRect = Rect(left = 0f, top = 0f, right = 1080f, bottom = 1920f),
            hapticFeedbackMode = HapticFeedbackMode.NONE,
            onButtonStateChanged = { _, _ -> },
            onDpadDirectionChanged = { _, _ -> },
            onOpenMenu = {},
            modifier = Modifier.fillMaxSize(),
        )
    }
}
