package com.swordfish.touchinput.radial.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.swordfish.touchinput.radial.layouts.DesmumeLeft
import com.swordfish.touchinput.radial.layouts.DesmumeRight
import com.swordfish.touchinput.radial.layouts.GBALeft
import com.swordfish.touchinput.radial.layouts.GBARight
import com.swordfish.touchinput.radial.layouts.MelonDSLeft
import com.swordfish.touchinput.radial.layouts.MelonDSRight
import gg.padkit.PadKitScope

enum class TouchControllerID {
    GBA,
    DESMUME,
    MELONDS,
    ;

    class Config(
        val leftComposable: @Composable PadKitScope.(
            modifier: Modifier,
            settings: TouchControllerSettingsManager.Settings,
        ) -> Unit,
        val rightComposable: @Composable PadKitScope.(
            modifier: Modifier,
            settings: TouchControllerSettingsManager.Settings,
        ) -> Unit,
    )

    companion object {
        fun getConfig(id: TouchControllerID): Config {
            return when (id) {
                GBA ->
                    Config(
                        { modifier, settings -> GBALeft(modifier, settings) },
                        { modifier, settings -> GBARight(modifier, settings) },
                    )

                DESMUME ->
                    Config(
                        { modifier, settings -> DesmumeLeft(modifier, settings) },
                        { modifier, settings -> DesmumeRight(modifier, settings) },
                    )

                MELONDS ->
                    Config(
                        { modifier, settings -> MelonDSLeft(modifier, settings) },
                        { modifier, settings -> MelonDSRight(modifier, settings) },
                    )
            }
        }
    }
}
