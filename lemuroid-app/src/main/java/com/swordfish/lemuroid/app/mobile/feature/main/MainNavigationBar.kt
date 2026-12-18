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
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import com.swordfish.lemuroid.app.mobile.shared.compose.ui.OctopusTheme
import com.swordfish.lemuroid.app.shared.settings.FloatingBarSkinPreset
import com.swordfish.lemuroid.app.shared.skins.FloatingBarSkinFrame
import com.swordfish.lemuroid.app.shared.skins.FloatingBarSkinLoader

/**
 * Extra bottom clearance needed by scrollable lists when a themed Floating Bar topper is active.
 */
val LocalFloatingBarExtraBottomPadding = compositionLocalOf { 0.dp }

private val WrappedCapsuleEstimatedHeight = 66.dp

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MainNavigationBar(
    currentRoute: MainRoute?,
    navController: NavHostController,
    modifier: Modifier = Modifier,
    floatingBarSkin: FloatingBarSkinPreset = FloatingBarSkinPreset.DEFAULT,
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
        val onNavigateDestination: (MainNavigationRoutes) -> Unit = { destination ->
            if (currentRoute?.root != destination.route) {
                onNavigateSound()
            }
            navigateToTopLevelDestination(navController, destination)
        }

        when (floatingBarSkin) {
            FloatingBarSkinPreset.DEFAULT -> {
                OctopusFloatingBottomBar(
                    currentRoute = currentRoute,
                    onNavigate = onNavigateDestination,
                    scrollBehavior = scrollBehavior,
                )
            }

            FloatingBarSkinPreset.CAT,
            FloatingBarSkinPreset.OCTOPUS,
            -> {
                WrappedFloatingBottomBar(
                    preset = floatingBarSkin,
                    currentRoute = currentRoute,
                    onNavigate = onNavigateDestination,
                    scrollBehavior = scrollBehavior,
                    fallback = {
                        OctopusFloatingBottomBar(
                            currentRoute = currentRoute,
                            onNavigate = onNavigateDestination,
                            scrollBehavior = scrollBehavior,
                        )
                    },
                )
            }
        }
    }
}

@Composable
private fun rememberFloatingBarSkinFrame(preset: FloatingBarSkinPreset): FloatingBarSkinFrame? {
    val context = LocalContext.current
    var frame by remember(preset) { mutableStateOf(FloatingBarSkinLoader.getCached(preset)) }
    LaunchedEffect(context, preset) {
        if (frame == null) {
            frame = FloatingBarSkinLoader.loadFrame(context, preset)
        }
    }
    return frame
}

/**
 * Wrapper-only themed Floating Navigation Bar.
 *
 * Keeps the Default Octopus Floating Bottom Bar (solid M3 Surface, default Material icons,
 * labels, active pill, spring motion, and touch targets) 100% intact underneath while overlaying
 * the selected mascot frame non-interactively around the outer rim.
 */
@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
)
@Composable
fun WrappedFloatingBottomBar(
    preset: FloatingBarSkinPreset,
    currentRoute: MainRoute?,
    onNavigate: (MainNavigationRoutes) -> Unit,
    modifier: Modifier = Modifier,
    scrollBehavior: FloatingToolbarScrollBehavior? = null,
    fallback: @Composable () -> Unit = {},
) {
    val frame = rememberFloatingBarSkinFrame(preset)
    if (frame == null) {
        fallback()
        return
    }

    val topperRatio = frame.topperRatio.coerceIn(0.20f, 0.42f)
    val topperHeight =
        (WrappedCapsuleEstimatedHeight * (topperRatio / (1f - topperRatio)))
            .coerceIn(26.dp, 38.dp)

    HorizontalFloatingToolbar(
        expanded = true,
        scrollBehavior = scrollBehavior,
        shape = RectangleShape,
        colors =
            FloatingToolbarDefaults.standardFloatingToolbarColors(
                toolbarContainerColor = Color.Transparent,
                toolbarContentColor = MaterialTheme.colorScheme.onSurface,
            ),
        contentPadding = PaddingValues(0.dp),
        expandedShadowElevation = 0.dp,
        collapsedShadowElevation = 0.dp,
        modifier =
            modifier
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 12.dp)
                .testTag("wrapped_floating_bottom_navigation_${preset.prefValue}"),
    ) {
        Box(
            contentAlignment = Alignment.BottomCenter,
            modifier = Modifier.graphicsLayer { clip = false },
        ) {
            // Layer 1 (Bottom): Intact solid Default Floating Bottom Bar tucked cleanly inside the rim
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
                shadowElevation = 8.dp,
                modifier =
                    Modifier
                        .padding(top = topperHeight + 3.dp, bottom = 3.dp, start = 4.dp, end = 4.dp)
                        .widthIn(min = 272.dp),
            ) {
                DefaultFloatingBarItemsRow(
                    currentRoute = currentRoute,
                    onNavigate = onNavigate,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                )
            }

            // Layer 2 (Top): Non-interactive decorative outer rim & mascot topper overlay
            Image(
                bitmap = frame.frameBitmap,
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.matchParentSize(),
            )
        }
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
        DefaultFloatingBarItemsRow(
            currentRoute = currentRoute,
            onNavigate = onNavigate,
            contentPadding = PaddingValues(0.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DefaultFloatingBarItemsRow(
    currentRoute: MainRoute?,
    onNavigate: (MainNavigationRoutes) -> Unit,
    contentPadding: PaddingValues,
) {
    Row(
        modifier = Modifier.padding(contentPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterHorizontally),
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
                        .heightIn(min = 48.dp)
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
                            horizontal = if (isSelected) 16.dp else 14.dp,
                            vertical = 12.dp,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = iconDrawable,
                        contentDescription = null,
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
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = labelText,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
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
        modifier = modifier.testTag("main_navigation_rail"),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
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
