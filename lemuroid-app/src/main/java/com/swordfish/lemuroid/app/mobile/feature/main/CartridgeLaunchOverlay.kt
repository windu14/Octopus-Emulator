package com.swordfish.lemuroid.app.mobile.feature.main

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.octopus.emulator.R
import com.swordfish.lemuroid.app.mobile.shared.compose.ui.OctopusTheme
import com.swordfish.lemuroid.lib.library.db.entity.Game
import com.swordfish.lemuroid.lib.patching.PatchedRomContract
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CartridgeLaunchOverlay(
    game: Game,
    onCartridgeSnap: () -> Unit,
    onLaunchReady: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onCancel)

    val spatialSpring = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val fastSpring = MaterialTheme.motionScheme.fastSpatialSpec<Float>()

    val scrimAlpha = remember(game.id) { Animatable(0f) }
    val cardScale = remember(game.id) { Animatable(0.82f) }
    val cardAlpha = remember(game.id) { Animatable(0f) }
    val insertProgress = remember(game.id) { Animatable(0f) }
    val slotReveal = remember(game.id) { Animatable(0f) }
    var showSlowLoading by remember(game.id) { mutableStateOf(false) }

    val density = LocalDensity.current
    val slideDistancePx = with(density) { 215.dp.toPx() }
    val liftDistancePx = with(density) { 18.dp.toPx() }

    LaunchedEffect(game.id) {
        // Stage 1 (0–180ms): Dim background and morph/lift cartridge into center focus
        launch { scrimAlpha.animateTo(0.82f, animationSpec = tween(durationMillis = 175)) }
        launch { cardAlpha.animateTo(1f, animationSpec = tween(durationMillis = 140)) }
        launch { cardScale.animateTo(1.0f, animationSpec = fastSpring) }
        delay(180L)

        // Stage 2 (180–450ms): Reveal console slot and glide cartridge cleanly into the slot
        launch { slotReveal.animateTo(1f, animationSpec = tween(durationMillis = 140)) }
        launch {
            delay(170L)
            onCartridgeSnap()
        }
        insertProgress.animateTo(1f, animationSpec = spatialSpring)

        // Stage 3 (450–560ms): Settle and hand off smoothly to GameActivity
        delay(80L)
        onLaunchReady()

        // Safety indicator if process start takes longer on slower devices
        delay(220L)
        showSlowLoading = true
    }

    val isNds = game.systemId.equals("nds", ignoreCase = true)
    val isPatched = PatchedRomContract.isPatchedGame(game)

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = scrimAlpha.value))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                )
                .testTag("cartridge_launch_overlay"),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Chamber above the slot lip: clips the cartridge cleanly as it glides into the slot
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(250.dp)
                        .clipToBounds(),
                contentAlignment = Alignment.BottomCenter,
            ) {
                val liftOffsetY = -(1f - insertProgress.value) * liftDistancePx
                val slideOffsetY = insertProgress.value * slideDistancePx
                val activeScale = cardScale.value * (1f - insertProgress.value * 0.06f)

                Box(
                    modifier =
                        Modifier
                            .padding(bottom = 14.dp)
                            .graphicsLayer {
                                alpha = cardAlpha.value
                                scaleX = activeScale
                                scaleY = activeScale
                                translationY = liftOffsetY + slideOffsetY
                            },
                ) {
                    if (isNds) {
                        NdsCartridgeArtwork(
                            title = game.displayName(),
                            coverUri = game.effectiveCoverUri(),
                            isPatched = isPatched,
                        )
                    } else {
                        GbaCartridgeArtwork(
                            title = game.displayName(),
                            coverUri = game.effectiveCoverUri(),
                            isPatched = isPatched,
                        )
                    }
                }
            }

            // Console Cartridge Slot Opening
            CartridgeSlotMouth(
                revealFraction = slotReveal.value,
                isNds = isNds,
            )

            Spacer(modifier = Modifier.height(18.dp))

            AnimatedVisibility(
                visible = showSlowLoading,
                enter = fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()),
                exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()),
            ) {
                ContainedLoadingIndicator(modifier = Modifier.size(36.dp))
            }

            if (!showSlowLoading) {
                Text(
                    text =
                        stringResource(
                            if (isNds) R.string.cartridge_inserting_nds else R.string.cartridge_inserting_gba,
                        ),
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White.copy(alpha = (0.78f * slotReveal.value).coerceIn(0f, 0.78f)),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun GbaCartridgeArtwork(
    title: String,
    coverUri: String?,
    isPatched: Boolean,
) {
    val shellTop = MaterialTheme.colorScheme.surfaceContainerHighest
    val shellBottom = MaterialTheme.colorScheme.surfaceContainerHigh
    val borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
    val grooveColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)

    Box(
        modifier =
            Modifier
                .width(248.dp)
                .height(166.dp)
                .testTag("cartridge_silhouette_gba"),
    ) {
        // GBA shell with upper shoulder lip + side notches + tactile grip ridges
        Surface(
            shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 10.dp, bottomEnd = 10.dp),
            color = Color.Transparent,
            shadowElevation = 10.dp,
            border = BorderStroke(1.5.dp, borderColor),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(shellTop, shellBottom))),
            ) {
                // Upper grip ridges + side notches drawn cleanly via Canvas
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val ridgeWidth = size.width * 0.56f
                    val ridgeLeft = (size.width - ridgeWidth) / 2f
                    repeat(3) { idx ->
                        val y = 9.dp.toPx() + idx * 5.dp.toPx()
                        drawRoundRect(
                            color = grooveColor,
                            topLeft = Offset(ridgeLeft, y),
                            size = Size(ridgeWidth, 2.2.dp.toPx()),
                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                        )
                    }
                    // Characteristic left/right GBA corner notches
                    val notchW = 10.dp.toPx()
                    val notchH = 14.dp.toPx()
                    drawRoundRect(
                        color = grooveColor,
                        topLeft = Offset(4.dp.toPx(), 10.dp.toPx()),
                        size = Size(notchW, notchH),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                    )
                    drawRoundRect(
                        color = grooveColor,
                        topLeft = Offset(size.width - notchW - 4.dp.toPx(), 10.dp.toPx()),
                        size = Size(notchW, notchH),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                    )
                }

                Column(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(start = 18.dp, end = 18.dp, top = 26.dp, bottom = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    CartridgeSystemBadge(
                        label =
                            if (isPatched) {
                                "GBA • ${stringResource(R.string.badge_patch_suffix)}"
                            } else {
                                "GAME BOY ADVANCE"
                            },
                    )
                    CartridgeStickerLabel(
                        title = title,
                        coverUri = coverUri,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun NdsCartridgeArtwork(
    title: String,
    coverUri: String?,
    isPatched: Boolean,
) {
    val shellTop = MaterialTheme.colorScheme.surfaceContainerHighest
    val shellBottom = MaterialTheme.colorScheme.surfaceContainer
    val borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.72f)
    val grooveColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)

    // Signature NDS game card silhouette with bottom-right chamfered notch
    val ndsShape =
        remember {
            GenericShape { size, _ ->
                val r = size.width * 0.07f
                val cut = size.width * 0.14f
                moveTo(r, 0f)
                lineTo(size.width - r, 0f)
                quadraticTo(size.width, 0f, size.width, r)
                lineTo(size.width, size.height - cut)
                lineTo(size.width - cut, size.height)
                lineTo(r, size.height)
                quadraticTo(0f, size.height, 0f, size.height - r)
                lineTo(0f, r)
                quadraticTo(0f, 0f, r, 0f)
                close()
            }
        }

    Surface(
        shape = ndsShape,
        color = Color.Transparent,
        shadowElevation = 10.dp,
        border = BorderStroke(1.5.dp, borderColor),
        modifier =
            Modifier
                .width(184.dp)
                .height(194.dp)
                .testTag("cartridge_silhouette_nds"),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(shellTop, shellBottom))),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                // Subtle NDS top grip bar & bottom directional arrow
                drawRoundRect(
                    color = grooveColor,
                    topLeft = Offset(size.width * 0.14f, 8.dp.toPx()),
                    size = Size(size.width * 0.72f, 4.dp.toPx()),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                )
            }

            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                CartridgeSystemBadge(
                    label =
                        if (isPatched) {
                            "NDS • ${stringResource(R.string.badge_patch_suffix)}"
                        } else {
                            "NINTENDO DS"
                        },
                )
                CartridgeStickerLabel(
                    title = title,
                    coverUri = coverUri,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .weight(1f),
                )
            }
        }
    }
}

@Composable
private fun CartridgeSystemBadge(label: String) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
        )
    }
}

@Composable
private fun CartridgeStickerLabel(
    title: String,
    coverUri: String?,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (!coverUri.isNullOrBlank()) {
                SubcomposeAsyncImage(
                    model = coverUri,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    error = {
                        CartridgeFallbackSticker(title = title)
                    },
                )
            } else {
                CartridgeFallbackSticker(title = title)
            }
            // Subtle glossy label highlight
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.14f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.18f),
                                ),
                            ),
                        ),
            )
        }
    }
}

@Composable
private fun CartridgeFallbackSticker(title: String) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.SportsEsports,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(28.dp),
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CartridgeSlotMouth(
    revealFraction: Float,
    isNds: Boolean,
) {
    val slotWidth = if (isNds) 216.dp else 276.dp
    Box(
        modifier =
            Modifier
                .width(slotWidth)
                .height(14.dp)
                .graphicsLayer {
                    alpha = revealFraction
                    scaleX = 0.72f + 0.28f * revealFraction
                }
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.92f))
                .padding(horizontal = 8.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.92f)),
        )
    }
}

@Preview(name = "GBA Cartridge Silhouette - Dark", showBackground = true)
@Composable
private fun GbaCartridgePreview() {
    OctopusTheme(darkTheme = true, dynamicColor = false) {
        Box(
            modifier =
                Modifier
                    .background(Color.Black.copy(alpha = 0.85f))
                    .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                GbaCartridgeArtwork(
                    title = "Pokemon Emerald",
                    coverUri = null,
                    isPatched = true,
                )
                Spacer(modifier = Modifier.height(14.dp))
                CartridgeSlotMouth(revealFraction = 1f, isNds = false)
            }
        }
    }
}

@Preview(name = "NDS Cartridge Silhouette - Light", showBackground = true)
@Composable
private fun NdsCartridgePreview() {
    OctopusTheme(darkTheme = false, dynamicColor = false) {
        Box(
            modifier =
                Modifier
                    .background(Color.Black.copy(alpha = 0.80f))
                    .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                NdsCartridgeArtwork(
                    title = "New Super Mario Bros.",
                    coverUri = null,
                    isPatched = false,
                )
                Spacer(modifier = Modifier.height(14.dp))
                CartridgeSlotMouth(revealFraction = 1f, isNds = true)
            }
        }
    }
}
