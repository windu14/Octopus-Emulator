package com.swordfish.lemuroid.app.mobile.feature.settings.coreselection

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alorma.compose.settings.storage.memory.rememberMemoryIntSettingState
import com.octopus.emulator.R
import com.swordfish.lemuroid.app.mobile.shared.compose.ui.OctopusTheme
import com.swordfish.lemuroid.app.utils.android.settings.LemuroidCardSettingsGroup
import com.swordfish.lemuroid.app.utils.android.settings.LemuroidSettingsList
import com.swordfish.lemuroid.app.utils.android.settings.LemuroidSettingsPage
import com.swordfish.lemuroid.lib.core.CoresSelection
import com.swordfish.lemuroid.lib.library.GameSystem
import com.swordfish.lemuroid.lib.library.SystemCoreConfig

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CoresSelectionScreen(
    modifier: Modifier = Modifier,
    viewModel: CoresSelectionViewModel,
) {
    val applicationContext = LocalContext.current.applicationContext

    val cores by viewModel.getSelectedCores().collectAsStateWithLifecycle(emptyList())
    val indexingInProgress by viewModel.indexingInProgress.collectAsStateWithLifecycle(false)

    CoresSelectionContent(
        cores = cores,
        indexingInProgress = indexingInProgress,
        onSelectCore = { system, coreConfig ->
            viewModel.changeCore(system, coreConfig, applicationContext)
        },
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CoresSelectionContent(
    cores: List<CoresSelection.SelectedCore>,
    indexingInProgress: Boolean,
    onSelectCore: (GameSystem, SystemCoreConfig) -> Unit,
    modifier: Modifier = Modifier,
) {
    LemuroidSettingsPage(modifier = modifier.fillMaxWidth()) {
        ElevatedCard(
            shape = MaterialTheme.shapes.large,
            colors =
                CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("core_selection_nds_info_card"),
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                )
                Text(
                    text = stringResource(R.string.settings_core_selection_ds_info),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        LemuroidCardSettingsGroup {
            cores.forEach { (system, core) ->
                if (system.systemCoreConfigs.size > 1) {
                    val selectedIndex = system.systemCoreConfigs.indexOf(core).coerceAtLeast(0)
                    val state = rememberMemoryIntSettingState(selectedIndex)

                    LemuroidSettingsList(
                        state = state,
                        title = { Text(text = stringResource(system.titleResId)) },
                        items = system.systemCoreConfigs.map { it.coreID.coreDisplayName },
                        enabled = !indexingInProgress,
                        onItemSelected = { index, _ ->
                            onSelectCore(system, system.systemCoreConfigs[index])
                        },
                    )
                } else {
                    ActiveCoreRow(
                        systemTitle = stringResource(system.titleResId),
                        coreDisplayName = core.coreID.coreDisplayName,
                        modifier = Modifier.testTag("core_selection_item_${system.id.dbname}"),
                    )
                }
            }
        }
    }
}

@Composable
private fun ActiveCoreRow(
    systemTitle: String,
    coreDisplayName: String,
    modifier: Modifier = Modifier,
) {
    ListItem(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp),
        leadingContent = {
            Icon(
                imageVector = Icons.Rounded.Memory,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        },
        headlineContent = {
            Text(
                text = systemTitle,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
        },
        supportingContent = {
            Text(
                text = stringResource(R.string.settings_core_selection_active_subtitle, coreDisplayName),
                style = MaterialTheme.typography.bodySmall,
            )
        },
        trailingContent = {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ) {
                Text(
                    text = coreDisplayName,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        },
        colors =
            ListItemDefaults.colors(
                containerColor = Color.Transparent,
            ),
    )
}

@Preview(name = "Cores Selection - GBA & NDS", showBackground = true)
@Composable
private fun CoresSelectionPreview() {
    OctopusTheme(darkTheme = false, dynamicColor = false) {
        CoresSelectionContent(
            cores = GameSystem.all().map { CoresSelection.SelectedCore(it, it.systemCoreConfigs.first()) },
            indexingInProgress = false,
            onSelectCore = { _, _ -> },
        )
    }
}
