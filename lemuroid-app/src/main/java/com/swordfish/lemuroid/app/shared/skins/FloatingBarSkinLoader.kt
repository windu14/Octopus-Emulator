package com.swordfish.lemuroid.app.shared.skins

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.swordfish.lemuroid.app.shared.settings.FloatingBarSkinPreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.max
import kotlin.math.min

/**
 * Decoded and tightly trimmed wrapper frame for a themed Floating Bottom Bar overlay.
 *
 * [topperRatio] is the fraction of [frameBitmap] height occupied by the mascot topper above
 * the horizontal capsule rim. [capsuleAspectRatio] is the width-to-height aspect ratio of the
 * capsule ring below the topper so it aligns accurately around the default floating bar.
 */
data class FloatingBarSkinFrame(
    val frameBitmap: ImageBitmap,
    val topperRatio: Float,
    val capsuleAspectRatio: Float,
)

/**
 * Loads, sanitizes (edge flood-fill fallback if opaque white background), trims, and caches
 * embedded Floating Bar wrapper skin frames off the main thread.
 */
object FloatingBarSkinLoader {
    const val CAT_SKIN_ASSET_PATH = "skins/floating_cat_skin.png"
    const val OCTOPUS_SKIN_ASSET_PATH = "skins/floating_octopus_skin.png"

    private val cache = ConcurrentHashMap<FloatingBarSkinPreset, FloatingBarSkinFrame>()

    fun assetPathFor(preset: FloatingBarSkinPreset): String? {
        return when (preset) {
            FloatingBarSkinPreset.DEFAULT -> null
            FloatingBarSkinPreset.CAT -> CAT_SKIN_ASSET_PATH
            FloatingBarSkinPreset.OCTOPUS -> OCTOPUS_SKIN_ASSET_PATH
        }
    }

    fun getCached(preset: FloatingBarSkinPreset): FloatingBarSkinFrame? = cache[preset]

    suspend fun loadFrame(
        context: Context,
        preset: FloatingBarSkinPreset,
    ): FloatingBarSkinFrame? {
        val assetPath = assetPathFor(preset) ?: return null
        cache[preset]?.let { return it }

        return withContext(Dispatchers.IO) {
            cache[preset]?.let { return@withContext it }
            runCatching {
                val appContext = context.applicationContext
                val decoded =
                    appContext.assets.open(assetPath).use { stream ->
                        val options =
                            BitmapFactory.Options().apply {
                                inPreferredConfig = Bitmap.Config.ARGB_8888
                                inScaled = false
                                inMutable = true
                            }
                        BitmapFactory.decodeStream(stream, null, options)
                    } ?: return@withContext null

                val working =
                    if (decoded.config != Bitmap.Config.ARGB_8888 || !decoded.isMutable) {
                        val copy = decoded.copy(Bitmap.Config.ARGB_8888, true)
                        decoded.recycle()
                        copy ?: return@withContext null
                    } else {
                        decoded
                    }

                try {
                    val prepared = prepareFrame(working) ?: return@withContext null
                    cache[preset] = prepared
                    prepared
                } finally {
                    working.recycle()
                }
            }.onFailure { error ->
                Timber.e(error, "Failed to load floating bar skin frame for %s", preset.name)
            }.getOrNull()
        }
    }

    private fun prepareFrame(bitmap: Bitmap): FloatingBarSkinFrame? {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= 8 || height <= 8) return null

        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)

        // Only run edge flood-fill if the asset has an opaque near-white background.
        // Already-transparent RGBA assets skip flood-fill completely to preserve crisp anti-aliasing.
        if (hasOpaqueWhiteBorder(pixels, width, height)) {
            floodFillOuterWhiteBackground(pixels, width, height)
        }

        // Find tight non-transparent bounding box across the whole image.
        var minX = width
        var minY = height
        var maxX = -1
        var maxY = -1
        for (y in 0 until height) {
            val rowOffset = y * width
            for (x in 0 until width) {
                if (Color.alpha(pixels[rowOffset + x]) > 16) {
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
            }
        }
        if (maxX <= minX || maxY <= minY) return null

        val trimmedW = maxX - minX + 1
        val trimmedH = maxY - minY + 1
        val trimmedPixels = IntArray(trimmedW * trimmedH)
        for (row in 0 until trimmedH) {
            System.arraycopy(
                pixels,
                (minY + row) * width + minX,
                trimmedPixels,
                row * trimmedW,
                trimmedW,
            )
        }

        // Measure the capsule top rim on the right half (clear of the left-side mascot topper)
        // so topperRatio & capsuleAspectRatio accurately fit the default floating bar.
        val probeFractions = floatArrayOf(0.68f, 0.74f, 0.80f)
        val detectedRimTops = mutableListOf<Int>()
        for (fraction in probeFractions) {
            val probeX = (trimmedW * fraction).toInt().coerceIn(0, trimmedW - 1)
            for (y in 0 until trimmedH) {
                if (Color.alpha(trimmedPixels[y * trimmedW + probeX]) >= 48) {
                    detectedRimTops.add(y)
                    break
                }
            }
        }
        detectedRimTops.sort()
        val capsuleTopY =
            if (detectedRimTops.isNotEmpty()) {
                detectedRimTops[detectedRimTops.size / 2]
            } else {
                (trimmedH * 0.34f).toInt()
            }

        val topperRatio = (capsuleTopY.toFloat() / trimmedH.toFloat()).coerceIn(0.18f, 0.45f)
        val capsuleHeightPx = (trimmedH - capsuleTopY).coerceAtLeast(1)
        val capsuleAspectRatio = (trimmedW.toFloat() / capsuleHeightPx.toFloat()).coerceIn(2.6f, 6.0f)

        val trimmedBitmap = Bitmap.createBitmap(trimmedW, trimmedH, Bitmap.Config.ARGB_8888)
        trimmedBitmap.setPixels(trimmedPixels, 0, trimmedW, 0, 0, trimmedW, trimmedH)

        return FloatingBarSkinFrame(
            frameBitmap = trimmedBitmap.asImageBitmap(),
            topperRatio = topperRatio,
            capsuleAspectRatio = capsuleAspectRatio,
        )
    }

    private fun hasOpaqueWhiteBorder(
        pixels: IntArray,
        width: Int,
        height: Int,
    ): Boolean {
        val corners =
            intArrayOf(
                pixels[0],
                pixels[width - 1],
                pixels[(height - 1) * width],
                pixels[(height - 1) * width + (width - 1)],
            )
        return corners.count { isNearWhiteOpaque(it) } >= 3
    }

    /**
     * BFS flood-fill from the image perimeter only, clearing outer white background while
     * never touching enclosed white fur, highlights, or bubbles inside the artwork.
     */
    private fun floodFillOuterWhiteBackground(
        pixels: IntArray,
        width: Int,
        height: Int,
    ) {
        val total = width * height
        val visited = BooleanArray(total)
        val cleared = BooleanArray(total)
        val queue = IntArray(total)
        var head = 0
        var tail = 0

        fun tryEnqueue(idx: Int) {
            if (visited[idx]) return
            visited[idx] = true
            if (isNearWhiteBackgroundCandidate(pixels[idx])) {
                cleared[idx] = true
                pixels[idx] = Color.TRANSPARENT
                queue[tail++] = idx
            }
        }

        for (x in 0 until width) {
            tryEnqueue(x)
            tryEnqueue((height - 1) * width + x)
        }
        for (y in 1 until height - 1) {
            tryEnqueue(y * width)
            tryEnqueue(y * width + (width - 1))
        }

        while (head < tail) {
            val idx = queue[head++]
            val x = idx % width
            val y = idx / width
            if (x > 0) tryEnqueue(idx - 1)
            if (x < width - 1) tryEnqueue(idx + 1)
            if (y > 0) tryEnqueue(idx - width)
            if (y < height - 1) tryEnqueue(idx + width)
        }

        // Gentle 1-px anti-alias feather on bright fringe directly bordering cleared background
        for (y in 1 until height - 1) {
            val rowOffset = y * width
            for (x in 1 until width - 1) {
                val idx = rowOffset + x
                if (cleared[idx]) continue
                val touchesCleared =
                    cleared[idx - 1] || cleared[idx + 1] || cleared[idx - width] || cleared[idx + width]
                if (!touchesCleared) continue
                val px = pixels[idx]
                val a = Color.alpha(px)
                if (a <= 0) continue
                val r = Color.red(px)
                val g = Color.green(px)
                val b = Color.blue(px)
                val luma = (r * 299 + g * 587 + b * 114) / 1000
                val chroma = max(r, max(g, b)) - min(r, min(g, b))
                if (luma >= 218 && chroma <= 28) {
                    val newAlpha = ((255 - luma).coerceIn(0, 37) * a / 37).coerceIn(0, a)
                    pixels[idx] = Color.argb(newAlpha, r, g, b)
                }
            }
        }
    }

    private fun isNearWhiteOpaque(pixel: Int): Boolean {
        val a = Color.alpha(pixel)
        if (a < 235) return false
        val r = Color.red(pixel)
        val g = Color.green(pixel)
        val b = Color.blue(pixel)
        return r >= 238 && g >= 238 && b >= 238
    }

    private fun isNearWhiteBackgroundCandidate(pixel: Int): Boolean {
        val a = Color.alpha(pixel)
        if (a < 200) return false
        val r = Color.red(pixel)
        val g = Color.green(pixel)
        val b = Color.blue(pixel)
        val chroma = max(r, max(g, b)) - min(r, min(g, b))
        return r >= 232 && g >= 232 && b >= 232 && chroma <= 22
    }
}
