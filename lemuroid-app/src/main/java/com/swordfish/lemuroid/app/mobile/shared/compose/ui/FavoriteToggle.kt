package com.swordfish.lemuroid.app.mobile.shared.compose.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.octopus.emulator.R

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FavoriteToggle(
    isToggled: Boolean,
    onFavoriteToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tint by
        animateColorAsState(
            targetValue =
                if (isToggled) {
                    MaterialTheme.colorScheme.secondary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
            label = "favorite_tint",
        )

    IconToggleButton(
        checked = isToggled,
        onCheckedChange = onFavoriteToggle,
        modifier = modifier,
    ) {
        val image =
            if (isToggled) {
                Icons.Filled.Favorite
            } else {
                Icons.Outlined.FavoriteBorder
            }
        Icon(
            imageVector = image,
            contentDescription = stringResource(R.string.favorites),
            tint = tint,
            modifier = Modifier.size(24.dp),
        )
    }
}
