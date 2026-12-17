package com.swordfish.lemuroid.app.mobile.feature.main

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.FloatingToolbarScrollBehavior
import androidx.compose.material3.HorizontalFloatingToolbar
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import com.swordfish.lemuroid.app.mobile.shared.compose.ui.OctopusTheme

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MainNavigationBar(
    currentRoute: MainRoute?,
    navController: NavHostController,
    modifier: Modifier = Modifier,
    scrollBehavior: FloatingToolbarScrollBehavior? = null,
    onNavigateSound: () -> Unit = {},
) {
    val spatialSpec = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
    val effectsSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()

    AnimatedVisibility(
        visible = currentRoute?.showBottomNavigation != false,
        modifier = modifier,
        enter = slideInVertically(animationSpec = spatialSpec) { it } + fadeIn(animationSpec = effectsSpec),
        exit = slideOutVertically(animationSpec = spatialSpec) { it } + fadeOut(animationSpec = effectsSpec),
    ) {
        OctopusFloatingBottomBar(
            currentRoute = currentRoute,
            onNavigate = { destination ->
                if (currentRoute?.root != destination.route) {
                    onNavigateSound()
                }
                navigateToTopLevelDestination(navController, destination)
            },
            scrollBehavior = scrollBehavior,
        )
    }
}

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
)
@Composable
fun OctopusFloatingBottomBar(
    currentRoute: MainRoute?,
    onNavigate: (MainNavigationRoutes) -> Unit,
    modifier: Modifier = Modifier,
    scrollBehavior: FloatingToolbarScrollBehavior? = null,
) {
    HorizontalFloatingToolbar(
        expanded = true,
        scrollBehavior = scrollBehavior,
        shape = CircleShape,
        colors =
            FloatingToolbarDefaults.standardFloatingToolbarColors(
                toolbarContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                toolbarContentColor = MaterialTheme.colorScheme.onSurface,
            ),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
        expandedShadowElevation = 8.dp,
        modifier =
            modifier
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 12.dp)
                .testTag("floating_bottom_navigation"),
    ) {
        MainNavigationRoutes.entries.forEach { destination ->
            val isSelected = currentRoute?.root == destination.route
            val iconDrawable =
                if (isSelected) destination.selectedIcon else destination.unselectedIcon
            val labelText = stringResource(destination.titleId)

            val containerColor by
                animateColorAsState(
                    targetValue =
                        if (isSelected) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            Color.Transparent
                        },
                    animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                    label = "floating_nav_item_bg_${destination.name}",
                )
            val contentColor by
                animateColorAsState(
                    targetValue =
                        if (isSelected) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                    label = "floating_nav_item_fg_${destination.name}",
                )

            Surface(
                onClick = { onNavigate(destination) },
                shape = CircleShape,
                color = containerColor,
                contentColor = contentColor,
                modifier =
                    Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .animateContentSize(animationSpec = MaterialTheme.motionScheme.fastSpatialSpec())
                        .semantics {
                            role = Role.Tab
                            selected = isSelected
                            contentDescription = labelText
                        }
                        .testTag("bottom_nav_${destination.name.lowercase()}"),
            ) {
                Row(
                    modifier =
                        Modifier.padding(
                            horizontal = if (isSelected) 16.dp else 13.dp,
                            vertical = 11.dp,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = iconDrawable,
                        contentDescription = if (isSelected) null else labelText,
                        modifier = Modifier.size(22.dp),
                    )
                    AnimatedVisibility(
                        visible = isSelected,
                        enter =
                            fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()) +
                                expandHorizontally(MaterialTheme.motionScheme.fastSpatialSpec()),
                        exit =
                            fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) +
                                shrinkHorizontally(MaterialTheme.motionScheme.fastSpatialSpec()),
                    ) {
                        Text(
                            text = labelText,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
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
    onNavigateSound: () -> Unit = {},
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
                    onClick = {
                        if (!isSelected) {
                            onNavigateSound()
                        }
                        navigateToTopLevelDestination(navController, destination)
                    },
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
                            softWrap = false,
                        )
                    },
                    colors =
                        NavigationRailItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            selectedTextColor = MaterialTheme.colorScheme.onSurface,
                            indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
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

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Preview(showBackground = true)
@Composable
private fun OctopusFloatingBottomBarDarkPreview() {
    OctopusTheme(darkTheme = true, dynamicColor = false) {
        Surface {
            OctopusFloatingBottomBar(
                currentRoute = MainRoute.SETTINGS,
                onNavigate = {},
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Preview(showBackground = true)
@Composable
private fun OctopusFloatingBottomBarLightPreview() {
    OctopusTheme(darkTheme = false, dynamicColor = false) {
        Surface {
            OctopusFloatingBottomBar(
                currentRoute = MainRoute.HOME,
                onNavigate = {},
            )
        }
    }
}
