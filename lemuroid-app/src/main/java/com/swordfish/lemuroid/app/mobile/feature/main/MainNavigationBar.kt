package com.swordfish.lemuroid.app.mobile.feature.main

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import com.swordfish.lemuroid.app.mobile.shared.compose.ui.OctopusTheme
import com.swordfish.lemuroid.app.shared.settings.FloatingBarSkin
import com.swordfish.lemuroid.app.shared.skins.CatFloatingBarSlices
import com.swordfish.lemuroid.app.shared.skins.FloatingBarSkinSlicer

/**
 * Extra bottom clearance needed by scrollable lists when the tall Cat Floating Bar topper is active.
 */
val LocalFloatingBarExtraBottomPadding = compositionLocalOf { 0.dp }

private val CatBackdropLight = Color(0xF0FFF7EC)
private val CatBackdropDark = Color(0xF02A221E)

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

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CatFloatingNavigationBar(
    currentRoute: MainRoute?,
    onNavigate: (MainNavigationRoutes) -> Unit,
    modifier: Modifier = Modifier,
    fallback: @Composable () -> Unit = {},
) {
    val slices = rememberCatFloatingBarSlices()
    if (slices == null) {
        fallback()
        return
    }

    val destinations = MainNavigationRoutes.entries
    val selectedIndex =
        destinations.indexOfFirst { it.route == currentRoute?.root }.coerceAtLeast(0)

    Box(
        modifier =
            modifier
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 12.dp)
                .graphicsLayer { clip = false }
                .testTag("cat_floating_bottom_navigation"),
        contentAlignment = Alignment.BottomCenter,
    ) {
        CatFloatingBarVisual(
            slices = slices,
            selectedIndex = selectedIndex,
            tabLabels = destinations.map { stringResource(it.titleId) },
            tabTags = destinations.map { "bottom_nav_${it.name.lowercase()}" },
            onSelectTab = { idx ->
                destinations.getOrNull(idx)?.let(onNavigate)
            },
            maxWidth = 328.dp,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CatFloatingBarMiniPreview(
    modifier: Modifier = Modifier,
    onInteractSound: () -> Unit = {},
) {
    val slices = rememberCatFloatingBarSlices() ?: return
    var previewSelectedIndex by remember { mutableIntStateOf(0) }
    val destinations = MainNavigationRoutes.entries

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .graphicsLayer { clip = false }
                .testTag("cat_floating_bar_mini_preview"),
        contentAlignment = Alignment.Center,
    ) {
        CatFloatingBarVisual(
            slices = slices,
            selectedIndex = previewSelectedIndex,
            tabLabels = destinations.map { stringResource(it.titleId) },
            tabTags = destinations.map { "cat_preview_tab_${it.name.lowercase()}" },
            onSelectTab = { idx ->
                if (idx != previewSelectedIndex) {
                    onInteractSound()
                    previewSelectedIndex = idx
                }
            },
            maxWidth = 264.dp,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CatFloatingBarVisual(
    slices: CatFloatingBarSlices,
    selectedIndex: Int,
    tabLabels: List<String>,
    tabTags: List<String>,
    onSelectTab: (Int) -> Unit,
    maxWidth: Dp,
) {
    val isDarkSurface = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val backdropColor = if (isDarkSurface) CatBackdropDark else CatBackdropLight
    val icons =
        remember(slices) {
            listOf(
                slices.homeIconBitmap,
                slices.libraryIconBitmap,
                slices.settingsIconBitmap,
            )
        }

    BoxWithConstraints(
        modifier =
            Modifier
                .widthIn(max = maxWidth)
                .fillMaxWidth()
                .graphicsLayer { clip = false },
    ) {
        val barWidth = this.maxWidth
        val totalHeight = barWidth / slices.frameAspectRatio
        val capsuleTop = totalHeight * slices.topperRatio
        val capsuleHeight = totalHeight - capsuleTop
        val innerPadH = (barWidth * 0.045f).coerceIn(10.dp, 18.dp)
        val innerPadV = (capsuleHeight * 0.11f).coerceIn(4.dp, 8.dp)
        val innerRowWidth = (barWidth - innerPadH * 2).coerceAtLeast(144.dp)
        val slotWidth = innerRowWidth / 3f

        val indicatorOffsetX by animateDpAsState(
            targetValue = slotWidth * selectedIndex.coerceIn(0, 2),
            animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
            label = "cat_floating_bar_indicator_x",
        )

        Box(
            modifier =
                Modifier
                    .width(barWidth)
                    .height(totalHeight)
                    .graphicsLayer { clip = false },
        ) {
            // Layer 1: Inner cozy backdrop pill tucked cleanly inside the peach-cream rim
            Surface(
                shape = CircleShape,
                color = backdropColor,
                shadowElevation = 6.dp,
                modifier =
                    Modifier
                        .offset(x = innerPadH * 0.45f, y = capsuleTop + innerPadV * 0.65f)
                        .width((barWidth - innerPadH * 0.90f).coerceAtLeast(120.dp))
                        .height((capsuleHeight - innerPadV * 1.30f).coerceAtLeast(40.dp)),
            ) {}

            // Layer 2: Sliding peach-cream active tab ring indicator
            Box(
                modifier =
                    Modifier
                        .offset(x = innerPadH + indicatorOffsetX, y = capsuleTop)
                        .width(slotWidth)
                        .height(capsuleHeight),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    bitmap = slices.activeIndicatorBitmap,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier =
                        Modifier
                            .width((slotWidth * 0.84f).coerceAtLeast(52.dp))
                            .height((capsuleHeight * 0.72f).coerceAtLeast(36.dp)),
                )
            }

            // Layer 3: Three interactive tab icon slots (>= 48dp touch targets)
            Row(
                modifier =
                    Modifier
                        .offset(x = innerPadH, y = capsuleTop)
                        .width(innerRowWidth)
                        .height(capsuleHeight),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                icons.forEachIndexed { index, iconBitmap ->
                    val isSelected = index == selectedIndex
                    val labelText = tabLabels.getOrElse(index) { "" }
                    val tag = tabTags.getOrElse(index) { "cat_tab_$index" }
                    CatFloatingTabSlot(
                        iconBitmap = iconBitmap,
                        label = labelText,
                        isSelected = isSelected,
                        slotWidth = slotWidth,
                        capsuleHeight = capsuleHeight,
                        onClick = { onSelectTab(index) },
                        modifier = Modifier.testTag(tag),
                    )
                }
            }

            // Layer 4: Outer capsule rim + sleeping orange tabby cat resting on top edge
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
private fun CatFloatingTabSlot(
    iconBitmap: ImageBitmap,
    label: String,
    isSelected: Boolean,
    slotWidth: Dp,
    capsuleHeight: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.12f else 0.94f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "cat_tab_scale_$label",
    )
    val iconAlpha by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0.78f,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "cat_tab_alpha_$label",
    )
    val liftDp by animateDpAsState(
        targetValue = if (isSelected) (-1.5).dp else 0.dp,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "cat_tab_lift_$label",
    )
    val iconSize = (capsuleHeight * 0.50f).coerceIn(26.dp, 36.dp)
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier =
            modifier
                .width(slotWidth)
                .heightIn(min = 48.dp)
                .fillMaxHeight()
                .semantics {
                    role = Role.Tab
                    selected = isSelected
                    contentDescription = label
                }
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick,
                ),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            bitmap = iconBitmap,
            contentDescription = label,
            contentScale = ContentScale.Fit,
            modifier =
                Modifier
                    .size(iconSize)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        alpha = iconAlpha
                        translationY = liftDp.toPx()
                    },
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

@Preview(name = "Cat Floating Bar Mini Preview", showBackground = true, widthDp = 320)
@Composable
private fun CatFloatingBarMiniPreviewSample() {
    OctopusTheme(darkTheme = false, dynamicColor = false) {
        Surface {
            CatFloatingBarMiniPreview(modifier = Modifier.padding(16.dp))
        }
    }
}
