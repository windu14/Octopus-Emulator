/*
 * GameSystem.kt
 *
 * Copyright (C) 2017 Retrograde Project
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.swordfish.lemuroid.lib.library

import androidx.annotation.StringRes
import com.swordfish.lemuroid.lib.R
import com.swordfish.lemuroid.lib.core.CoreVariable
import java.util.Locale

data class GameSystem(
    val id: SystemID,
    val libretroFullName: String,
    @StringRes
    val titleResId: Int,
    @StringRes
    val shortTitleResId: Int,
    val systemCoreConfigs: List<SystemCoreConfig>,
    val uniqueExtensions: List<String>,
    val scanOptions: ScanOptions = ScanOptions(),
    val supportedExtensions: List<String> = uniqueExtensions,
    val hasMultiDiskSupport: Boolean = false,
    val fastForwardSupport: Boolean = true,
    val hasTouchScreen: Boolean = false,
) {
    companion object {
        private val SYSTEMS =
            listOf(
                GameSystem(
                    SystemID.GBA,
                    "Nintendo - Game Boy Advance",
                    R.string.game_system_title_gba,
                    R.string.game_system_abbr_gba,
                    listOf(
                        SystemCoreConfig(
                            CoreID.MGBA,
                            exposedSettings =
                                listOf(
                                    ExposedSetting(
                                        "mgba_solar_sensor_level",
                                        R.string.setting_mgba_solar_sensor_level,
                                    ),
                                    ExposedSetting(
                                        "mgba_interframe_blending",
                                        R.string.setting_mgba_interframe_blending,
                                        arrayListOf(
                                            ExposedSetting.Value(
                                                "OFF",
                                                R.string.value_mgba_interframe_blending_off,
                                            ),
                                            ExposedSetting.Value(
                                                "mix",
                                                R.string.value_mgba_interframe_blending_mix,
                                            ),
                                            ExposedSetting.Value(
                                                "lcd_ghosting",
                                                R.string.value_mgba_interframe_blending_lcd_ghosting,
                                            ),
                                            ExposedSetting.Value(
                                                "lcd_ghosting_fast",
                                                R.string.value_mgba_interframe_blending_lcd_ghosting_fast,
                                            ),
                                        ),
                                    ),
                                    ExposedSetting(
                                        "mgba_frameskip",
                                        R.string.setting_mgba_frameskip,
                                        arrayListOf(
                                            ExposedSetting.Value(
                                                "disabled",
                                                R.string.value_mgba_frameskip_disabled,
                                            ),
                                            ExposedSetting.Value("auto", R.string.value_mgba_frameskip_auto),
                                        ),
                                    ),
                                    ExposedSetting(
                                        "mgba_color_correction",
                                        R.string.setting_mgba_color_correction,
                                        arrayListOf(
                                            ExposedSetting.Value(
                                                "OFF",
                                                R.string.value_mgba_color_correction_off,
                                            ),
                                            ExposedSetting.Value(
                                                "GBA",
                                                R.string.value_mgba_color_correction_gba,
                                            ),
                                        ),
                                    ),
                                ),
                            rumbleSupported = true,
                            controllerConfigs =
                                hashMapOf(
                                    0 to arrayListOf(ControllerConfigs.GBA),
                                ),
                        ),
                    ),
                    uniqueExtensions = listOf("gba"),
                ),
                GameSystem(
                    SystemID.NDS,
                    "Nintendo - Nintendo DS",
                    R.string.game_system_title_nds,
                    R.string.game_system_abbr_nds,
                    listOf(
                        SystemCoreConfig(
                            CoreID.MELONDS_DS,
                            exposedSettings =
                                listOf(
                                    ExposedSetting(
                                        "melonds_screen_layout1",
                                        R.string.setting_melonds_screen_layout,
                                        arrayListOf(
                                            ExposedSetting.Value(
                                                "top-bottom",
                                                R.string.value_melonds_screen_layout_topbottom,
                                            ),
                                            ExposedSetting.Value(
                                                "bottom-top",
                                                R.string.value_melonds_screen_layout_bottomtop,
                                            ),
                                            ExposedSetting.Value(
                                                "left-right",
                                                R.string.value_melonds_screen_layout_leftright,
                                            ),
                                            ExposedSetting.Value(
                                                "right-left",
                                                R.string.value_melonds_screen_layout_rightleft,
                                            ),
                                            ExposedSetting.Value(
                                                "top",
                                                R.string.value_melonds_screen_layout_toponly,
                                            ),
                                            ExposedSetting.Value(
                                                "top-only",
                                                R.string.value_melonds_screen_layout_toponly,
                                            ),
                                            ExposedSetting.Value(
                                                "bottom",
                                                R.string.value_melonds_screen_layout_bottomonly,
                                            ),
                                            ExposedSetting.Value(
                                                "bottom-only",
                                                R.string.value_melonds_screen_layout_bottomonly,
                                            ),
                                            ExposedSetting.Value(
                                                "hybrid-top",
                                                R.string.value_melonds_screen_layout_hybridtop,
                                            ),
                                            ExposedSetting.Value(
                                                "hybrid-bottom",
                                                R.string.value_melonds_screen_layout_hybridbottom,
                                            ),
                                        ),
                                    ),
                                    ExposedSetting(
                                        "melonds_screen_layout",
                                        R.string.setting_melonds_screen_layout,
                                        arrayListOf(
                                            ExposedSetting.Value(
                                                "top-bottom",
                                                R.string.value_melonds_screen_layout_topbottom,
                                            ),
                                            ExposedSetting.Value(
                                                "bottom-top",
                                                R.string.value_melonds_screen_layout_bottomtop,
                                            ),
                                            ExposedSetting.Value(
                                                "left-right",
                                                R.string.value_melonds_screen_layout_leftright,
                                            ),
                                            ExposedSetting.Value(
                                                "right-left",
                                                R.string.value_melonds_screen_layout_rightleft,
                                            ),
                                            ExposedSetting.Value(
                                                "top",
                                                R.string.value_melonds_screen_layout_toponly,
                                            ),
                                            ExposedSetting.Value(
                                                "top-only",
                                                R.string.value_melonds_screen_layout_toponly,
                                            ),
                                            ExposedSetting.Value(
                                                "bottom",
                                                R.string.value_melonds_screen_layout_bottomonly,
                                            ),
                                            ExposedSetting.Value(
                                                "bottom-only",
                                                R.string.value_melonds_screen_layout_bottomonly,
                                            ),
                                            ExposedSetting.Value(
                                                "hybrid-top",
                                                R.string.value_melonds_screen_layout_hybridtop,
                                            ),
                                            ExposedSetting.Value(
                                                "hybrid-bottom",
                                                R.string.value_melonds_screen_layout_hybridbottom,
                                            ),
                                        ),
                                    ),
                                    ExposedSetting(
                                        "melonds_mic_input",
                                        R.string.setting_melonds_mic_input,
                                        arrayListOf(
                                            ExposedSetting.Value(
                                                "microphone",
                                                R.string.value_melonds_mic_input_microphone,
                                            ),
                                            ExposedSetting.Value(
                                                "blow",
                                                R.string.value_melonds_mic_input_blow,
                                            ),
                                            ExposedSetting.Value(
                                                "mute",
                                                R.string.value_melonds_mic_input_mute,
                                            ),
                                            ExposedSetting.Value(
                                                "none",
                                                R.string.value_melonds_mic_input_mute,
                                            ),
                                        ),
                                    ),
                                ),
                            exposedAdvancedSettings =
                                listOf(
                                    ExposedSetting(
                                        "melonds_jit_enable",
                                        R.string.setting_melonds_jit_enable,
                                    ),
                                    ExposedSetting(
                                        "melonds_jit_fast_memory",
                                        R.string.setting_melonds_jit_fast_memory,
                                    ),
                                    ExposedSetting(
                                        "melonds_threaded_renderer",
                                        R.string.setting_melonds_threaded_renderer,
                                    ),
                                ),
                            defaultSettings =
                                listOf(
                                    // Booting & System (FreeBIOS + Direct Boot out of the box)
                                    CoreVariable("melonds_console_mode", "ds"),
                                    CoreVariable("melonds_boot_mode", "direct"),
                                    // Performance & Android Renderer
                                    CoreVariable("melonds_render_mode", "software"),
                                    CoreVariable("melonds_threaded_renderer", "enabled"),
                                    CoreVariable("melonds_jit_enable", "enabled"),
                                    CoreVariable("melonds_jit_block_size", "32"),
                                    CoreVariable("melonds_jit_branch_optimisations", "enabled"),
                                    CoreVariable("melonds_jit_literal_optimisations", "enabled"),
                                    CoreVariable("melonds_jit_fast_memory", "enabled"),
                                    // Audio & Android Touch
                                    CoreVariable("melonds_audio_interpolation", "gaussian"),
                                    CoreVariable("melonds_audio_bitrate", "automatic"),
                                    CoreVariable("melonds_touch_mode", "touch"),
                                    CoreVariable("melonds_cursor_mode", "disabled"),
                                    CoreVariable("melonds_screen_gap", "0"),
                                    // Screen Layout defaults
                                    CoreVariable("melonds_number_of_screen_layouts", "1"),
                                    CoreVariable("melonds_screen_layout1", "top-bottom"),
                                    CoreVariable("melonds_screen_layout", "top-bottom"),
                                ),
                            controllerConfigs =
                                hashMapOf(
                                    0 to arrayListOf(ControllerConfigs.MELONDS),
                                ),
                            requiredBIOSFiles = listOf(),
                            statesVersion = 3,
                            supportedOnlyArchitectures = setOf("arm64-v8a", "x86_64"),
                            supportsMicrophone = true,
                        ),
                    ),
                    uniqueExtensions = listOf("nds"),
                    hasTouchScreen = true,
                ),
            )

        private val byIdCache by lazy { mapOf(*SYSTEMS.map { it.id.dbname to it }.toTypedArray()) }
        private val byExtensionCache by lazy {
            val mutableMap = mutableMapOf<String, GameSystem>()
            for (system in SYSTEMS) {
                for (extension in system.uniqueExtensions) {
                    mutableMap[extension.lowercase(Locale.US)] = system
                }
            }
            mutableMap.toMap()
        }

        fun findById(id: String): GameSystem = byIdCache.getValue(id)

        fun findByIdOrNull(id: String): GameSystem? = byIdCache[id]

        fun all() = SYSTEMS

        fun getSupportedExtensions(): List<String> {
            return SYSTEMS.flatMap { it.supportedExtensions }
        }

        fun findSystemForCore(coreID: CoreID): List<GameSystem> {
            return all().filter { system -> system.systemCoreConfigs.any { it.coreID == coreID } }
        }

        fun findByUniqueFileExtension(fileExtension: String): GameSystem? =
            byExtensionCache[fileExtension.lowercase(Locale.US)]

        data class ScanOptions(
            val scanByFilename: Boolean = true,
            val scanByUniqueExtension: Boolean = true,
            val scanByPathAndFilename: Boolean = false,
            val scanByPathAndSupportedExtensions: Boolean = true,
            val scanBySimilarSerial: Boolean = false,
        )
    }
}
