package com.swordfish.lemuroid.app.mobile.feature.main

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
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
import com.swordfish.lemuroid.app.shared.settings.FloatingBarSkin
import com.swordfish.lemuroid.app.shared.skins.CatFloatingBarSlices
import com.swordfish.lemuroid.app.shared.skins.FloatingBarSkinSlicer

/**
 * Extra bottom clearance needed by scrollable lists when the Cat Floating Bar topper is active.
 */
val LocalFloatingBarExtraBottomPadding = compositionLocalOf { 0.dp }

private val CatBackdropLight = Color(0xF2FFF7EC)
private val CatBackdropDark = Color(0xF22A221E)
private val CatLabelLight = Color(0xFF4E3424)
private val CatLabelDark = Color(0xFFFFE7CE)
private val CatCapsuleHeight = 60.dp
private val CatBarWidth = 264.dp

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MainNavigationBar(
    currentRoute: MainRoute?,
    navController: NavHostController,
    modifier: Modifier = Modifier,
    floatingBarSkin: FloatingBarSkin = FloatingBarSkin.DEFAULT,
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
            FloatingBarSkin.CAT -> {
                CatFloatingNavigationBar(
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

            FloatingBarSkin.DEFAULT -> {
                OctopusFloatingBottomBar(
                    currentRoute = currentRoute,
                    onNavigate = onNavigateDestination,
                    scrollBehavior = scrollBehavior,
                )
            }
        }
    }
}

@Composable
private fun rememberCatFloatingBarSlices(): CatFloatingBarSlices? {
    val context = LocalContext.current
    var slices by remember { mutableStateOf(FloatingBarSkinSlicer.getCached()) }
    LaunchedEffect(context) {
        if (slices == null) {
            slices = FloatingBarSkinSlicer.loadCatSkinSlices(context)
        }
    }
    return slices
}

/**
 * Cat-themed floating navigation bar aligned in compact size (60dp capsule),
 * scroll hide/reveal physics (HorizontalFloatingToolbar + scrollBehavior), and
 * expressive tab-switch animation (expandHorizontally label + spring pill) with OctopusFloatingBottomBar.
 */
@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
)
@Composable
fun CatFloatingNavigationBar(
    currentRoute: MainRoute?,
    onNavigate: (MainNavigationRoutes) -> Unit,
    modifier: Modifier = Modifier,
    scrollBehavior: FloatingToolbarScrollBehavior? = null,
    fallback: @Composable () -> Unit = {},
) {
    val slices = rememberCatFloatingBarSlices()
    if (slices == null) {
        fallback()
        return
    }

    val isDarkSurface = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val backdropColor = if (isDarkSurface) CatBackdropDark else CatBackdropLight
    val activeLabelColor = if (isDarkSurface) CatLabelDark else CatLabelLight

    val topperRatio = slices.topperRatio.coerceIn(0.20f, 0.42f)
    val topperHeight = (CatCapsuleHeight * (topperRatio / (1f - topperRatio))).coerceIn(22.dp, 32.dp)
    val totalHeight = CatCapsuleHeight + topperHeight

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
                .testTag("cat_floating_bottom_navigation"),
    ) {
        Box(
            modifier =
                Modifier
                    .widthIn(min = 248.dp, max = CatBarWidth)
                    .width(CatBarWidth)
                    .height(totalHeight)
                    .graphicsLayer { clip = false },
        ) {
            // Layer 1: Inner cozy backdrop pill tucked cleanly inside the peach-cream rim
            Surface(
                shape = CircleShape,
                color = backdropColor,
                shadowElevation = 8.dp,
                modifier =
                    Modifier
                        .offset(x = 4.dp, y = topperHeight + 3.dp)
                        .width(CatBarWidth - 8.dp)
                        .height(CatCapsuleHeight - 6.dp),
            ) {}

            // Layer 2: Interactive tab items with identical M3 Expressive switching motion as Default
            Row(
                modifier =
                    Modifier
                        .offset(x = 0.dp, y = topperHeight)
                        .width(CatBarWidth)
                        .height(CatCapsuleHeight)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
            ) {
                MainNavigationRoutes.entries.forEach { destination ->
                    val isSelected = currentRoute?.root == destination.route
                    val iconBitmap =
                        when (destination) {
                            MainNavigationRoutes.HOME -> slices.homeIconBitmap
                            MainNavigationRoutes.COLLECTION -> slices.libraryIconBitmap
                            MainNavigationRoutes.SETTINGS -> slices.settingsIconBitmap
                        }
                    CatFloatingTabItem(
                        destination = destination,
                        iconBitmap = iconBitmap,
                        activeIndicatorBitmap = slices.activeIndicatorBitmap,
                        isSelected = isSelected,
                        activeLabelColor = activeLabelColor,
                        onClick = { onNavigate(destination) },
                    )
                }
            }

            // Layer 3: Outer peach-cream capsule frame with sleeping cat resting on top rim
            Image(
                bitmap = slices.barFrameWithTopperBitmap,
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CatFloatingTabItem(
    destination: MainNavigationRoutes,
    iconBitmap: ImageBitmap,
    activeIndicatorBitmap: ImageBitmap,
    isSelected: Boolean,
    activeLabelColor: Color,
    onClick: () -> Unit,
) {
    val labelText = stringResource(destination.titleId)
    val indicatorAlpha by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "cat_nav_pill_alpha_${destination.name}",
    )
    val iconScale by animateFloatAsState(
        targetValue = if (isSelected) 1.06f else 0.92f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "cat_nav_icon_scale_${destination.name}",
    )
    val iconAlpha by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0.72f,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "cat_nav_icon_alpha_${destination.name}",
    )

    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = Color.Transparent,
        contentColor = activeLabelColor,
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
        Box(
            modifier = Modifier.heightIn(min = 48.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (indicatorAlpha > 0.01f) {
                Image(
                    bitmap = activeIndicatorBitmap,
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    modifier =
                        Modifier
                            .matchParentSize()
                            .padding(vertical = 2.dp)
                            .graphicsLayer { alpha = indicatorAlpha },
                )
            }

            Row(
                modifier =
                    Modifier.padding(
                        horizontal = if (isSelected) 14.dp else 11.dp,
                        vertical = 10.dp,
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Image(
                    bitmap = iconBitmap,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier =
                        Modifier
                            .size(24.dp)
                            .graphicsLayer {
                                scaleX = iconScale
                                scaleY = iconScale
                                alpha = iconAlpha
                            },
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
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = labelText,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = activeLabelColor,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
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
