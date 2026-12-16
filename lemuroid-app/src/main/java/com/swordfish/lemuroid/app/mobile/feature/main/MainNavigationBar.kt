package com.swordfish.lemuroid.app.mobile.feature.main

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.BottomAppBarDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FlexibleBottomAppBar
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import com.swordfish.lemuroid.app.mobile.shared.compose.ui.OctopusTheme

@Composable
fun MainNavigationBar(
    currentRoute: MainRoute?,
    navController: NavHostController,
) {
    AnimatedVisibility(
        visible = currentRoute?.showBottomNavigation != false,
        enter = expandVertically(),
        exit = shrinkVertically(),
    ) {
        OctopusFlexibleBottomBar(
            currentRoute = currentRoute,
            onNavigate = { destination ->
                navigateToTopLevelDestination(navController, destination)
            },
        )
    }
}

@OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
)
@Composable
fun OctopusFlexibleBottomBar(
    currentRoute: MainRoute?,
    onNavigate: (MainNavigationRoutes) -> Unit,
    modifier: Modifier = Modifier,
) {
    FlexibleBottomAppBar(
        modifier = modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        windowInsets = WindowInsets.navigationBars,
        horizontalArrangement = BottomAppBarDefaults.FlexibleHorizontalArrangement,
    ) {
        MainNavigationRoutes.entries.forEach { destination ->
            val isSelected = currentRoute?.root == destination.route
            val iconDrawable =
                if (isSelected) destination.selectedIcon else destination.unselectedIcon
            val containerColor by
                animateColorAsState(
                    targetValue =
                        if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            Color.Transparent
                        },
                    animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                    label = "nav_item_bg_${destination.name}",
                )
            val contentColor by
                animateColorAsState(
                    targetValue =
                        if (isSelected) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                    label = "nav_item_fg_${destination.name}",
                )

            Surface(
                onClick = { onNavigate(destination) },
                shape = CircleShape,
                color = containerColor,
                contentColor = contentColor,
                modifier =
                    Modifier
                        .defaultMinSize(minWidth = 84.dp, minHeight = 48.dp)
                        .testTag("bottom_nav_${destination.name.lowercase()}"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = iconDrawable,
                        contentDescription = stringResource(destination.titleId),
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = stringResource(destination.titleId),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun OctopusNavigationRail(
    currentRoute: MainRoute?,
    navController: NavHostController,
    modifier: Modifier = Modifier,
) {
    if (currentRoute?.showBottomNavigation == false) {
        return
    }

    NavigationRail(
        modifier = modifier.fillMaxHeight(),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        windowInsets = WindowInsets.safeDrawing,
    ) {
        Spacer(modifier = Modifier.weight(1f))
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            MainNavigationRoutes.entries.forEach { destination ->
                val isSelected = currentRoute?.root == destination.route
                val iconDrawable =
                    if (isSelected) destination.selectedIcon else destination.unselectedIcon

                NavigationRailItem(
                    modifier = Modifier.testTag("rail_nav_${destination.name.lowercase()}"),
                    selected = isSelected,
                    onClick = { navigateToTopLevelDestination(navController, destination) },
                    icon = {
                        Icon(
                            imageVector = iconDrawable,
                            contentDescription = stringResource(destination.titleId),
                        )
                    },
                    label = {
                        Text(
                            text = stringResource(destination.titleId),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                        )
                    },
                    colors =
                        NavigationRailItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                )
            }
        }
        Spacer(modifier = Modifier.weight(1f))
    }
}

private fun navigateToTopLevelDestination(
    navController: NavHostController,
    destination: MainNavigationRoutes,
) {
    navController.navigate(destination.route.route) {
        popUpTo(navController.graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}

@Preview(showBackground = true)
@Composable
private fun OctopusFlexibleBottomBarPreview() {
    OctopusTheme(darkTheme = true, dynamicColor = false) {
        OctopusFlexibleBottomBar(
            currentRoute = MainRoute.COLLECTION,
            onNavigate = {},
        )
    }
}
