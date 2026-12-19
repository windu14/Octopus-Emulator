package com.swordfish.lemuroid.app.shared.game

import android.content.Context
import com.swordfish.lemuroid.app.shared.settings.HDModeQuality
import com.swordfish.lemuroid.app.shared.shaders.CustomShaderLoadResult
import com.swordfish.lemuroid.app.shared.shaders.CustomShaderManager
import com.swordfish.lemuroid.app.shared.status.ShaderExecutionState
import com.swordfish.lemuroid.app.utils.android.getGLSLVersion
import com.swordfish.lemuroid.lib.library.GameSystem
import com.swordfish.lemuroid.lib.library.SystemID
import com.swordfish.lemuroid.lib.preferences.SharedPreferencesHelper
import com.swordfish.libretrodroid.ShaderConfig
import timber.log.Timber

enum class ShaderApplyStatus {
    APPLIED_SUCCESS,
    COMPILE_ERROR,
    FILE_NOT_FOUND,
    DEFAULT_RESTORED,
}

data class ShaderApplyResult(
    val status: ShaderApplyStatus,
    val shaderName: String,
    val detail: String = "",
    val isCustom: Boolean = false,
)

data class ResolvedShader(
    val config: ShaderConfig,
    val displayName: String,
    val isCustom: Boolean,
    val state: ShaderExecutionState,
    val message: String,
    val preApplyFailureStatus: ShaderApplyStatus? = null,
    val preApplyFailureDetail: String = "",
)

object ShaderChooser {
    fun getShaderForSystem(
        context: Context,
        hdMode: Boolean,
        requestedHdModeQuality: HDModeQuality,
        screenFilter: String,
        system: GameSystem,
    ): ShaderConfig {
        return resolveShaderForSystem(
            context = context,
            hdMode = hdMode,
            requestedHdModeQuality = requestedHdModeQuality,
            screenFilter = screenFilter,
            system = system,
        ).config
    }

    fun resolveShaderForSystem(
        context: Context,
        hdMode: Boolean,
        requestedHdModeQuality: HDModeQuality,
        screenFilter: String,
        system: GameSystem,
    ): ResolvedShader {
        Timber.i(
            "Choosing shader for this config: screenFilter= $screenFilter hdMode=$hdMode hdModeQuality=$requestedHdModeQuality",
        )
        val hdModeQuality =
            if (context.getGLSLVersion() >= 3) {
                requestedHdModeQuality
            } else {
                HDModeQuality.LOW
            }
        return when {
            hdMode ->
                ResolvedShader(
                    config = getHDShaderForSystem(system, hdModeQuality),
                    displayName = "HD ${hdModeQuality.name}",
                    isCustom = false,
                    state = ShaderExecutionState.ACTIVE,
                    message = "Filter upscaling HD (${hdModeQuality.name}) aktif.",
                )
            CustomShaderManager.isCustomShaderValue(screenFilter) ->
                resolveCustomShaderSafely(context, screenFilter, system)
            else ->
                when (screenFilter) {
                    "crt" ->
                        ResolvedShader(
                            config = ShaderConfig.CRT,
                            displayName = "CRT",
                            isCustom = false,
                            state = ShaderExecutionState.ACTIVE,
                            message = "Shader bawaan CRT aktif.",
                        )
                    "lcd" ->
                        ResolvedShader(
                            config = ShaderConfig.LCD,
                            displayName = "LCD",
                            isCustom = false,
                            state = ShaderExecutionState.ACTIVE,
                            message = "Shader bawaan LCD aktif.",
                        )
                    "smooth" ->
                        ResolvedShader(
                            config = ShaderConfig.Default,
                            displayName = "Smooth",
                            isCustom = false,
                            state = ShaderExecutionState.ACTIVE,
                            message = "Shader bawaan Smooth aktif.",
                        )
                    "sharp" ->
                        ResolvedShader(
                            config = ShaderConfig.Sharp,
                            displayName = "Sharp",
                            isCustom = false,
                            state = ShaderExecutionState.ACTIVE,
                            message = "Shader bawaan Sharp aktif.",
                        )
                    else ->
                        ResolvedShader(
                            config = getDefaultShaderForSystem(system),
                            displayName = "LCD (Auto)",
                            isCustom = false,
                            state = ShaderExecutionState.ACTIVE,
                            message = "Shader bawaan otomatis (LCD) aktif untuk ${system.id.name}.",
                        )
                }
        }
    }

    private fun resolveCustomShaderSafely(
        context: Context,
        screenFilter: String,
        system: GameSystem,
    ): ResolvedShader {
        val shaderManager =
            CustomShaderManager(
                context = context.applicationContext,
                sharedPreferences = SharedPreferencesHelper.getSharedPreferences(context.applicationContext),
            )
        val requestedName =
            shaderManager.extractDisplayNameFromFilterValue(screenFilter).ifBlank { "Custom .glsl" }

        return when (val loadResult = shaderManager.loadSinglePassGlsl(screenFilter)) {
            is CustomShaderLoadResult.FileNotFound -> {
                Timber.w(
                    "Custom GLSL shader file missing (%s) for %s; falling back to Default shader",
                    screenFilter,
                    system.id,
                )
                ResolvedShader(
                    config = ShaderConfig.Default,
                    displayName = requestedName,
                    isCustom = true,
                    state = ShaderExecutionState.FALLBACK_DEFAULT,
                    message = "File $requestedName tidak ditemukan; fallback ke Default.",
                    preApplyFailureStatus = ShaderApplyStatus.FILE_NOT_FOUND,
                    preApplyFailureDetail = loadResult.reason,
                )
            }

            is CustomShaderLoadResult.InvalidFormat -> {
                Timber.w(
                    "Custom GLSL shader %s could not be parsed for %s (%s); falling back to Default shader",
                    screenFilter,
                    system.id,
                    loadResult.reason,
                )
                ResolvedShader(
                    config = ShaderConfig.Default,
                    displayName = requestedName,
                    isCustom = true,
                    state = ShaderExecutionState.FALLBACK_DEFAULT,
                    message = "File $requestedName gagal diparsing (${loadResult.reason}); fallback ke Default.",
                    preApplyFailureStatus = ShaderApplyStatus.COMPILE_ERROR,
                    preApplyFailureDetail = loadResult.reason,
                )
            }

            is CustomShaderLoadResult.Loaded -> {
                val parsed = loadResult.shader
                Timber.i(
                    "Applying custom GLSL shader via native bridge (%d vertex chars, %d fragment chars)",
                    parsed.vertexSource.length,
                    parsed.fragmentSource.length,
                )
                ResolvedShader(
                    config =
                        ShaderConfig.Custom(
                            vertexSource = parsed.vertexSource,
                            fragmentSource = parsed.fragmentSource,
                        ),
                    displayName = requestedName,
                    isCustom = true,
                    state = ShaderExecutionState.ACTIVE,
                    message = "Custom GLSL $requestedName dikirim ke OpenGL ES untuk verifikasi kompilasi.",
                )
            }
        }
    }

    private fun getDefaultShaderForSystem(system: GameSystem): ShaderConfig {
        return when (system.id) {
            SystemID.GBA -> ShaderConfig.LCD
            SystemID.NDS -> ShaderConfig.LCD
        }
    }

    private fun getHDShaderForSystem(
        system: GameSystem,
        hdModeQuality: HDModeQuality,
    ): ShaderConfig {
        return when (hdModeQuality) {
            HDModeQuality.LOW -> getLowQualityHdMode(system)
            HDModeQuality.MEDIUM -> getMediumQualityHdMode(system)
            HDModeQuality.HIGH -> getHighQualityHdMode(system)
        }
    }

    private fun getLowQualityHdMode(system: GameSystem): ShaderConfig {
        val upscale16BitsMobile =
            ShaderConfig.CUT(
                blendMinContrastEdge = 0.10f,
                blendMaxContrastEdge = 0.60f,
                blendMaxSharpness = 0.85f,
            )

        val upscale32Bits =
            ShaderConfig.CUT(
                blendMinContrastEdge = 0.25f,
                blendMaxContrastEdge = 0.75f,
                blendMaxSharpness = 0.75f,
            )

        return getConfigForSystem(
            system,
            upscale16BitsMobile,
            upscale32Bits,
        )
    }

    private fun getMediumQualityHdMode(system: GameSystem): ShaderConfig {
        val upscale16BitsMobile =
            ShaderConfig.CUT2(
                blendMinContrastEdge = 0.10f,
                blendMaxContrastEdge = 0.50f,
                blendMaxSharpness = 0.75f,
                hardEdgesSearchMaxError = 0.75f,
            )

        val upscale32Bits =
            ShaderConfig.CUT2(
                blendMinContrastEdge = 0.10f,
                blendMaxContrastEdge = 0.50f,
                blendMaxSharpness = 0.75f,
                hardEdgesSearchMaxError = 0.25f,
            )

        return getConfigForSystem(
            system,
            upscale16BitsMobile,
            upscale32Bits,
        )
    }

    private fun getHighQualityHdMode(system: GameSystem): ShaderConfig {
        val upscale16BitsMobile =
            ShaderConfig.CUT3(
                blendMinContrastEdge = 0.10f,
                blendMaxContrastEdge = 0.50f,
                blendMaxSharpness = 0.75f,
                hardEdgesSearchMaxError = 0.25f,
            )

        val upscale32Bits =
            ShaderConfig.CUT3(
                blendMinContrastEdge = 0.10f,
                blendMaxContrastEdge = 0.50f,
                blendMaxSharpness = 0.75f,
                hardEdgesSearchMaxError = 0.25f,
            )

        return getConfigForSystem(
            system,
            upscale16BitsMobile,
            upscale32Bits,
        )
    }

    private fun getConfigForSystem(
        system: GameSystem,
        upscale16BitsMobile: ShaderConfig,
        upscale32Bits: ShaderConfig,
    ): ShaderConfig {
        return when (system.id) {
            SystemID.GBA -> upscale16BitsMobile
            SystemID.NDS -> upscale32Bits
        }
    }
}
