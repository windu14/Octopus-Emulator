package com.swordfish.lemuroid.app.shared.skins

import android.view.KeyEvent
import androidx.compose.ui.geometry.Rect
import kotlinx.serialization.Serializable

@Serializable
enum class GamepadControlStyle {
    DEFAULT,
    CUSTOM_SKIN,
}

@Serializable
enum class SkinScreenScaleMode {
    FIT,
    STRETCH,
}

@Serializable
enum class SkinButtonId(
    val shortLabel: String,
    val libretroKeyCode: Int,
) {
    DPAD("D-Pad", KeyEvent.KEYCODE_DPAD_CENTER),
    L("L", KeyEvent.KEYCODE_BUTTON_L1),
    R("R", KeyEvent.KEYCODE_BUTTON_R1),
    A("A", KeyEvent.KEYCODE_BUTTON_A),
    B("B", KeyEvent.KEYCODE_BUTTON_B),
    X("X", KeyEvent.KEYCODE_BUTTON_X),
    Y("Y", KeyEvent.KEYCODE_BUTTON_Y),
    SELECT("Sel", KeyEvent.KEYCODE_BUTTON_SELECT),
    START("Start", KeyEvent.KEYCODE_BUTTON_START),
    MENU("Menu", KeyEvent.KEYCODE_MENU),
}

@Serializable
data class NormalizedRect(
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
) {
    val right: Float get() = (x + width).coerceIn(0f, 1f)
    val bottom: Float get() = (y + height).coerceIn(0f, 1f)

    fun sanitized(): NormalizedRect {
        val safeW = width.coerceIn(MIN_SIZE, 1f)
        val safeH = height.coerceIn(MIN_SIZE, 1f)
        val safeX = x.coerceIn(0f, 1f - safeW)
        val safeY = y.coerceIn(0f, 1f - safeH)
        return NormalizedRect(safeX, safeY, safeW, safeH)
    }

    fun toScreenRect(imageRect: Rect): Rect {
        return Rect(
            left = imageRect.left + x * imageRect.width,
            top = imageRect.top + y * imageRect.height,
            right = imageRect.left + (x + width) * imageRect.width,
            bottom = imageRect.top + (y + height) * imageRect.height,
        )
    }

    companion object {
        const val MIN_SIZE = 0.08f
    }
}

@Serializable
data class SkinButtonLayout(
    val id: SkinButtonId,
    val centerX: Float,
    val centerY: Float,
    val width: Float,
    val height: Float,
) {
    fun sanitized(): SkinButtonLayout {
        val safeW = width.coerceIn(MIN_BUTTON_SIZE, MAX_BUTTON_SIZE)
        val safeH = height.coerceIn(MIN_BUTTON_SIZE, MAX_BUTTON_SIZE)
        val halfW = safeW / 2f
        val halfH = safeH / 2f
        return copy(
            centerX = centerX.coerceIn(halfW, 1f - halfW),
            centerY = centerY.coerceIn(halfH, 1f - halfH),
            width = safeW,
            height = safeH,
        )
    }

    fun toScreenRect(imageRect: Rect): Rect {
        val left = imageRect.left + (centerX - width / 2f) * imageRect.width
        val top = imageRect.top + (centerY - height / 2f) * imageRect.height
        val right = imageRect.left + (centerX + width / 2f) * imageRect.width
        val bottom = imageRect.top + (centerY + height / 2f) * imageRect.height
        return Rect(left, top, right, bottom)
    }

    companion object {
        const val MIN_BUTTON_SIZE = 0.06f
        const val MAX_BUTTON_SIZE = 0.42f
    }
}

/**
 * Isolated per-profile calibration state holding game viewport area, scale mode, and button hitboxes.
 */
@Serializable
data class ControllerCalibration(
    val screenBox: NormalizedRect,
    val screenScaleMode: SkinScreenScaleMode = SkinScreenScaleMode.FIT,
    val buttons: List<SkinButtonLayout>,
)

/**
 * Saved user-imported Controller Skin profile with its own local PNG asset and isolated calibration.
 */
@Serializable
data class ControllerSkinProfile(
    val id: String,
    val name: String,
    val imagePath: String,
    val imageWidth: Int,
    val imageHeight: Int,
    val topFillColorArgb: Long = GamepadSkinConfig.DEFAULT_FILL_COLOR_ARGB,
    val bottomFillColorArgb: Long = GamepadSkinConfig.DEFAULT_FILL_COLOR_ARGB,
    val isTransparentCutout: Boolean = false,
    val calibration: ControllerCalibration,
    val isCalibrated: Boolean = false,
) {
    val hasValidImage: Boolean
        get() = imagePath.isNotBlank() && imageWidth > 0 && imageHeight > 0
}

/**
 * Per-system multi-slot skin library. [activeControllerSkinId] == null means Controller Default.
 */
@Serializable
data class SystemSkinLibrary(
    val systemId: String,
    val activeControllerSkinId: String? = null,
    val profiles: List<ControllerSkinProfile> = emptyList(),
    val touchGlowEnabled: Boolean = true,
    val highlightOpacity: Float = GamepadSkinConfig.DEFAULT_HIGHLIGHT_OPACITY,
) {
    val clampedHighlightOpacity: Float
        get() = highlightOpacity.coerceIn(0.05f, 0.70f)

    fun activeProfileOrNull(): ControllerSkinProfile? {
        val activeId = activeControllerSkinId ?: return null
        return profiles.firstOrNull { it.id == activeId }
    }

    fun toActiveGamepadSkinConfig(): GamepadSkinConfig {
        val active = activeProfileOrNull()
        return if (active != null && active.hasValidImage) {
            GamepadSkinConfig(
                systemId = systemId,
                controlStyle = GamepadControlStyle.CUSTOM_SKIN,
                imagePath = active.imagePath,
                imageWidth = active.imageWidth,
                imageHeight = active.imageHeight,
                topFillColorArgb = active.topFillColorArgb,
                bottomFillColorArgb = active.bottomFillColorArgb,
                isTransparentCutout = active.isTransparentCutout,
                touchGlowEnabled = touchGlowEnabled,
                highlightOpacity = highlightOpacity,
                screenBox = active.calibration.screenBox,
                screenScaleMode = active.calibration.screenScaleMode,
                buttons = active.calibration.buttons,
            )
        } else {
            GamepadSkinConfig(
                systemId = systemId,
                controlStyle = GamepadControlStyle.DEFAULT,
                touchGlowEnabled = touchGlowEnabled,
                highlightOpacity = highlightOpacity,
                screenBox = GamepadSkinPresets.defaultScreenBox(systemId),
                screenScaleMode = SkinScreenScaleMode.FIT,
                buttons = GamepadSkinPresets.defaultButtons(systemId),
            )
        }
    }

    fun toGamepadSkinConfigForProfile(profileId: String): GamepadSkinConfig? {
        val profile = profiles.firstOrNull { it.id == profileId } ?: return null
        if (!profile.hasValidImage) return null
        return GamepadSkinConfig(
            systemId = systemId,
            controlStyle = GamepadControlStyle.CUSTOM_SKIN,
            imagePath = profile.imagePath,
            imageWidth = profile.imageWidth,
            imageHeight = profile.imageHeight,
            topFillColorArgb = profile.topFillColorArgb,
            bottomFillColorArgb = profile.bottomFillColorArgb,
            isTransparentCutout = profile.isTransparentCutout,
            touchGlowEnabled = touchGlowEnabled,
            highlightOpacity = highlightOpacity,
            screenBox = profile.calibration.screenBox,
            screenScaleMode = profile.calibration.screenScaleMode,
            buttons = profile.calibration.buttons,
        )
    }
}

@Serializable
data class GamepadSkinConfig(
    val systemId: String,
    val controlStyle: GamepadControlStyle = GamepadControlStyle.DEFAULT,
    val imagePath: String? = null,
    val imageWidth: Int = 0,
    val imageHeight: Int = 0,
    val topFillColorArgb: Long = DEFAULT_FILL_COLOR_ARGB,
    val bottomFillColorArgb: Long = DEFAULT_FILL_COLOR_ARGB,
    val isTransparentCutout: Boolean = false,
    val touchGlowEnabled: Boolean = true,
    val highlightOpacity: Float = DEFAULT_HIGHLIGHT_OPACITY,
    val screenBox: NormalizedRect = GamepadSkinPresets.defaultScreenBox(systemId),
    val screenScaleMode: SkinScreenScaleMode = SkinScreenScaleMode.FIT,
    val buttons: List<SkinButtonLayout> = GamepadSkinPresets.defaultButtons(systemId),
) {
    val hasValidSkinImage: Boolean
        get() = !imagePath.isNullOrBlank() && imageWidth > 0 && imageHeight > 0

    val clampedHighlightOpacity: Float
        get() = highlightOpacity.coerceIn(0.05f, 0.70f)

    fun hasMenuButton(): Boolean = buttons.any { it.id == SkinButtonId.MENU }

    companion object {
        const val SYSTEM_GBA = "gba"
        const val SYSTEM_NDS = "nds"
        const val DEFAULT_FILL_COLOR_ARGB = 0xFF12151CL
        const val DEFAULT_HIGHLIGHT_OPACITY = 0.28f
    }
}

object GamepadSkinPresets {
    fun supportedSystems(): List<String> =
        listOf(
            GamepadSkinConfig.SYSTEM_GBA,
            GamepadSkinConfig.SYSTEM_NDS,
        )

    fun defaultScreenBox(systemId: String): NormalizedRect {
        return when (systemId.lowercase()) {
            GamepadSkinConfig.SYSTEM_NDS ->
                NormalizedRect(x = 0.08f, y = 0.06f, width = 0.84f, height = 0.46f)
            else ->
                NormalizedRect(x = 0.06f, y = 0.12f, width = 0.88f, height = 0.35f)
        }
    }

    fun defaultButtons(systemId: String): List<SkinButtonLayout> {
        return when (systemId.lowercase()) {
            GamepadSkinConfig.SYSTEM_NDS ->
                listOf(
                    SkinButtonLayout(SkinButtonId.L, centerX = 0.15f, centerY = 0.58f, width = 0.24f, height = 0.08f),
                    SkinButtonLayout(SkinButtonId.R, centerX = 0.85f, centerY = 0.58f, width = 0.24f, height = 0.08f),
                    SkinButtonLayout(
                        SkinButtonId.DPAD,
                        centerX = 0.22f,
                        centerY = 0.74f,
                        width = 0.30f,
                        height = 0.18f,
                    ),
                    SkinButtonLayout(SkinButtonId.X, centerX = 0.78f, centerY = 0.67f, width = 0.13f, height = 0.08f),
                    SkinButtonLayout(SkinButtonId.Y, centerX = 0.66f, centerY = 0.74f, width = 0.13f, height = 0.08f),
                    SkinButtonLayout(SkinButtonId.A, centerX = 0.90f, centerY = 0.74f, width = 0.13f, height = 0.08f),
                    SkinButtonLayout(SkinButtonId.B, centerX = 0.78f, centerY = 0.81f, width = 0.13f, height = 0.08f),
                    SkinButtonLayout(
                        SkinButtonId.SELECT,
                        centerX = 0.38f,
                        centerY = 0.91f,
                        width = 0.18f,
                        height = 0.065f,
                    ),
                    SkinButtonLayout(
                        SkinButtonId.START,
                        centerX = 0.62f,
                        centerY = 0.91f,
                        width = 0.18f,
                        height = 0.065f,
                    ),
                )
            else ->
                listOf(
                    SkinButtonLayout(SkinButtonId.L, centerX = 0.15f, centerY = 0.55f, width = 0.24f, height = 0.085f),
                    SkinButtonLayout(SkinButtonId.R, centerX = 0.85f, centerY = 0.55f, width = 0.24f, height = 0.085f),
                    SkinButtonLayout(
                        SkinButtonId.DPAD,
                        centerX = 0.23f,
                        centerY = 0.72f,
                        width = 0.32f,
                        height = 0.19f,
                    ),
                    SkinButtonLayout(SkinButtonId.B, centerX = 0.68f, centerY = 0.75f, width = 0.15f, height = 0.095f),
                    SkinButtonLayout(SkinButtonId.A, centerX = 0.86f, centerY = 0.69f, width = 0.15f, height = 0.095f),
                    SkinButtonLayout(
                        SkinButtonId.SELECT,
                        centerX = 0.38f,
                        centerY = 0.90f,
                        width = 0.18f,
                        height = 0.065f,
                    ),
                    SkinButtonLayout(
                        SkinButtonId.START,
                        centerX = 0.62f,
                        centerY = 0.90f,
                        width = 0.18f,
                        height = 0.065f,
                    ),
                )
        }
    }

    fun defaultMenuButton(systemId: String): SkinButtonLayout {
        return when (systemId.lowercase()) {
            GamepadSkinConfig.SYSTEM_NDS ->
                SkinButtonLayout(
                    id = SkinButtonId.MENU,
                    centerX = 0.50f,
                    centerY = 0.84f,
                    width = 0.14f,
                    height = 0.065f,
                )
            else ->
                SkinButtonLayout(
                    id = SkinButtonId.MENU,
                    centerX = 0.50f,
                    centerY = 0.82f,
                    width = 0.14f,
                    height = 0.065f,
                )
        }
    }

    /**
     * Computes the exact rendered rectangle for an image laid out with ContentScale.Fit
     * inside a container (centered horizontally, anchored toward bottom for comfortable reach).
     */
    fun computeFitImageRect(
        containerWidth: Float,
        containerHeight: Float,
        imageWidth: Int,
        imageHeight: Int,
        alignBottom: Boolean = true,
    ): Rect {
        if (containerWidth <= 0f || containerHeight <= 0f) return Rect.Zero
        if (imageWidth <= 0 || imageHeight <= 0) {
            return Rect(0f, 0f, containerWidth, containerHeight)
        }
        val imageAspect = imageWidth.toFloat() / imageHeight.toFloat()
        val containerAspect = containerWidth / containerHeight
        val fittedWidth: Float
        val fittedHeight: Float
        if (imageAspect > containerAspect) {
            fittedWidth = containerWidth
            fittedHeight = containerWidth / imageAspect
        } else {
            fittedHeight = containerHeight
            fittedWidth = containerHeight * imageAspect
        }
        val left = (containerWidth - fittedWidth) / 2f
        val top =
            if (alignBottom) {
                (containerHeight - fittedHeight).coerceAtLeast(0f)
            } else {
                (containerHeight - fittedHeight) / 2f
            }
        return Rect(
            left = left,
            top = top,
            right = left + fittedWidth,
            bottom = top + fittedHeight,
        )
    }
}
