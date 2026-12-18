package com.swordfish.lemuroid.app.shared.skins

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.util.concurrent.atomic.AtomicReference

/**
 * Sliced textures extracted from the bundled 2-row "Kucing Cozy" floating bar sprite sheet.
 * All ImageBitmaps are cached once in memory off the main thread for zero-allocation rendering.
 */
data class CatFloatingBarSlices(
    val barFrameWithTopperBitmap: ImageBitmap,
    val homeIconBitmap: ImageBitmap,
    val libraryIconBitmap: ImageBitmap,
    val settingsIconBitmap: ImageBitmap,
    val activeIndicatorBitmap: ImageBitmap,
    val topperRatio: Float,
    val frameAspectRatio: Float,
)

object FloatingBarSkinSlicer {
    const val CAT_SKIN_ASSET_PATH = "skins/floating_bar_cat.png"

    private const val ALPHA_THRESHOLD = 16
    private const val ROW_SPLIT_FRACTION = 0.56f
    private const val MIN_ISLAND_WIDTH_PX = 12
    private const val CAPSULE_RIM_WIDTH_FRACTION = 0.70f

    private val cachedSlices = AtomicReference<CatFloatingBarSlices?>(null)

    fun getCached(): CatFloatingBarSlices? = cachedSlices.get()

    suspend fun loadCatSkinSlices(context: Context): CatFloatingBarSlices? {
        cachedSlices.get()?.let { return it }
        val appContext = context.applicationContext
        return withContext(Dispatchers.IO) {
            cachedSlices.get()?.let { return@withContext it }
            runCatching {
                val options =
                    BitmapFactory.Options().apply {
                        inPreferredConfig = Bitmap.Config.ARGB_8888
                        inScaled = false
                    }
                val sheet =
                    appContext.assets.open(CAT_SKIN_ASSET_PATH).use { input ->
                        BitmapFactory.decodeStream(input, null, options)
                    } ?: return@runCatching null

                try {
                    sliceSpriteSheet(sheet)?.also { parsed ->
                        cachedSlices.compareAndSet(null, parsed)
                    }
                } finally {
                    sheet.recycle()
                }
            }.onFailure { error ->
                Timber.e(error, "Failed to slice bundled cat floating bar sprite sheet")
            }.getOrNull()
        }
    }

    private fun sliceSpriteSheet(sheet: Bitmap): CatFloatingBarSlices? {
        val width = sheet.width
        val height = sheet.height
        if (width < 32 || height < 32) return null

        val pixels = IntArray(width * height)
        sheet.getPixels(pixels, 0, width, 0, 0, width, height)

        val splitY = (height * ROW_SPLIT_FRACTION).toInt().coerceIn(1, height - 1)

        // Row 1 (0%..56%): Tight bounding box of capsule frame + sleeping cat topper
        val topBounds = findTightBounds(pixels, width, 0, width - 1, 0, splitY - 1) ?: return null
        val topW = topBounds.width
        val topH = topBounds.height
        val topperRatio = computeTopperRatio(pixels, width, topBounds)
        val frameBitmap =
            Bitmap.createBitmap(sheet, topBounds.left, topBounds.top, topW, topH).asImageBitmap()

        // Row 2 (56%..100%): Detect 4 horizontal islands left-to-right (fallback to 4 equal columns)
        val islands = detectHorizontalIslands(pixels, width, splitY, height - 1)
        val columnRanges: List<IntRange> =
            if (islands.size == 4) {
                islands
            } else {
                val quarter = width / 4
                listOf(
                    0 until quarter,
                    quarter until (quarter * 2),
                    (quarter * 2) until (quarter * 3),
                    (quarter * 3) until width,
                )
            }

        val slicedIcons =
            columnRanges.map { xRange ->
                val bounds =
                    findTightBounds(
                        pixels = pixels,
                        stride = width,
                        startX = xRange.first.coerceIn(0, width - 1),
                        endX = xRange.last.coerceIn(0, width - 1),
                        startY = splitY,
                        endY = height - 1,
                    ) ?: PixelBounds(
                        left = xRange.first.coerceIn(0, width - 1),
                        top = splitY,
                        right = xRange.last.coerceIn(0, width - 1),
                        bottom = height - 1,
                    )
                Bitmap.createBitmap(sheet, bounds.left, bounds.top, bounds.width, bounds.height)
                    .asImageBitmap()
            }

        if (slicedIcons.size < 4) return null

        return CatFloatingBarSlices(
            barFrameWithTopperBitmap = frameBitmap,
            homeIconBitmap = slicedIcons[0],
            libraryIconBitmap = slicedIcons[1],
            settingsIconBitmap = slicedIcons[2],
            activeIndicatorBitmap = slicedIcons[3],
            topperRatio = topperRatio,
            frameAspectRatio = (topW.toFloat() / topH.toFloat()).coerceIn(2.0f, 5.0f),
        )
    }

    private fun computeTopperRatio(
        pixels: IntArray,
        stride: Int,
        topBounds: PixelBounds,
    ): Float {
        var maxSpan = 0
        val rowSpans = IntArray(topBounds.height)
        for (y in topBounds.top..topBounds.bottom) {
            val rowOffset = y * stride
            var firstX = -1
            var lastX = -1
            for (x in topBounds.left..topBounds.right) {
                val alpha = (pixels[rowOffset + x] ushr 24) and 0xFF
                if (alpha > ALPHA_THRESHOLD) {
                    if (firstX == -1) firstX = x
                    lastX = x
                }
            }
            val span = if (firstX != -1) (lastX - firstX + 1) else 0
            rowSpans[y - topBounds.top] = span
            if (span > maxSpan) {
                maxSpan = span
            }
        }
        if (maxSpan <= 0 || topBounds.height <= 0) return 0.33f
        val thresholdSpan = (maxSpan * CAPSULE_RIM_WIDTH_FRACTION).toInt()
        val rimOffset = rowSpans.indexOfFirst { it >= thresholdSpan }.takeIf { it >= 0 } ?: 0
        return (rimOffset.toFloat() / topBounds.height.toFloat()).coerceIn(0.18f, 0.45f)
    }

    private fun detectHorizontalIslands(
        pixels: IntArray,
        stride: Int,
        startY: Int,
        endY: Int,
    ): List<IntRange> {
        val islands = mutableListOf<IntRange>()
        var inIsland = false
        var islandStart = 0

        for (x in 0 until stride) {
            var columnOccupied = false
            for (y in startY..endY) {
                val alpha = (pixels[y * stride + x] ushr 24) and 0xFF
                if (alpha > ALPHA_THRESHOLD) {
                    columnOccupied = true
                    break
                }
            }
            if (columnOccupied && !inIsland) {
                islandStart = x
                inIsland = true
            } else if (!columnOccupied && inIsland) {
                if (x - islandStart >= MIN_ISLAND_WIDTH_PX) {
                    islands.add(islandStart until x)
                }
                inIsland = false
            }
        }
        if (inIsland && stride - islandStart >= MIN_ISLAND_WIDTH_PX) {
            islands.add(islandStart until stride)
        }
        return islands
    }

    private fun findTightBounds(
        pixels: IntArray,
        stride: Int,
        startX: Int,
        endX: Int,
        startY: Int,
        endY: Int,
    ): PixelBounds? {
        var minX = Int.MAX_VALUE
        var minY = Int.MAX_VALUE
        var maxX = Int.MIN_VALUE
        var maxY = Int.MIN_VALUE

        for (y in startY..endY) {
            val rowOffset = y * stride
            for (x in startX..endX) {
                val alpha = (pixels[rowOffset + x] ushr 24) and 0xFF
                if (alpha > ALPHA_THRESHOLD) {
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
            }
        }

        if (minX > maxX || minY > maxY) return null
        return PixelBounds(left = minX, top = minY, right = maxX, bottom = maxY)
    }

    private data class PixelBounds(
        val left: Int,
        val top: Int,
        val right: Int,
        val bottom: Int,
    ) {
        val width: Int get() = (right - left + 1).coerceAtLeast(1)
        val height: Int get() = (bottom - top + 1).coerceAtLeast(1)
    }
}
