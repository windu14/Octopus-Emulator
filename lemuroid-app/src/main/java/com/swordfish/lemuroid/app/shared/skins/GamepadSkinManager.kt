package com.swordfish.lemuroid.app.shared.skins

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import timber.log.Timber
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min

sealed class SkinImportResult {
    data class Success(val config: GamepadSkinConfig) : SkinImportResult()

    data class Failure(val reason: String) : SkinImportResult()
}

@Serializable
private data class GamepadSkinStore(
    val configs: Map<String, GamepadSkinConfig> = emptyMap(),
)

class GamepadSkinManager(
    context: Context,
) {
    private val appContext = context.applicationContext

    private val json =
        Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

    private val skinsDir: File
        get() = File(appContext.filesDir, SKINS_DIR)

    private val configFile: File
        get() = File(skinsDir, CONFIG_FILE_NAME)

    private val _configs = MutableStateFlow(readStoreFromDisk())
    val configs: StateFlow<Map<String, GamepadSkinConfig>> = _configs.asStateFlow()

    fun reload(): Map<String, GamepadSkinConfig> {
        val loaded = readStoreFromDisk()
        _configs.value = loaded
        return loaded
    }

    fun getConfig(systemId: String): GamepadSkinConfig {
        val normalizedId = normalizeSystemId(systemId)
        val existing = _configs.value[normalizedId]
        if (existing != null) {
            return existing
        }
        return GamepadSkinConfig(
            systemId = normalizedId,
            screenBox = GamepadSkinPresets.defaultScreenBox(normalizedId),
            buttons = GamepadSkinPresets.defaultButtons(normalizedId),
        )
    }

    fun getActiveCustomSkinOrNull(systemId: String): GamepadSkinConfig? {
        val config = getConfig(systemId)
        if (config.controlStyle != GamepadControlStyle.CUSTOM_SKIN) return null
        val path = config.imagePath ?: return null
        val file = File(path)
        if (!file.exists() || file.length() <= 0L) return null
        return config
    }

    fun hasImportedSkin(systemId: String): Boolean {
        val config = getConfig(systemId)
        val path = config.imagePath ?: return false
        val file = File(path)
        return file.exists() && file.length() > 0L
    }

    /**
     * Switches control style. If [requireSkinForCustom] is true and no image is imported,
     * safely stays on [GamepadControlStyle.DEFAULT] and returns false.
     */
    fun setControlStyle(
        systemId: String,
        style: GamepadControlStyle,
        requireSkinForCustom: Boolean = false,
    ): Boolean {
        val normalizedId = normalizeSystemId(systemId)
        if (style == GamepadControlStyle.CUSTOM_SKIN && requireSkinForCustom && !hasImportedSkin(normalizedId)) {
            return false
        }
        updateConfig(normalizedId) { current ->
            current.copy(controlStyle = style)
        }
        return true
    }

    fun setTouchGlowEnabled(
        systemId: String,
        enabled: Boolean,
    ) {
        updateConfig(normalizeSystemId(systemId)) { current ->
            current.copy(touchGlowEnabled = enabled)
        }
    }

    fun setHighlightOpacity(
        systemId: String,
        opacity: Float,
    ) {
        updateConfig(normalizeSystemId(systemId)) { current ->
            current.copy(highlightOpacity = opacity.coerceIn(0.05f, 0.70f))
        }
    }

    fun updateCalibration(
        systemId: String,
        screenBox: NormalizedRect,
        buttons: List<SkinButtonLayout>,
        screenScaleMode: SkinScreenScaleMode = getConfig(systemId).screenScaleMode,
    ) {
        val normalizedId = normalizeSystemId(systemId)
        updateConfig(normalizedId) { current ->
            current.copy(
                screenBox = screenBox.sanitized(),
                screenScaleMode = screenScaleMode,
                buttons = buttons.map { it.sanitized() },
            )
        }
    }

    fun resetCalibration(systemId: String): GamepadSkinConfig {
        val normalizedId = normalizeSystemId(systemId)
        return updateConfig(normalizedId) { current ->
            current.copy(
                screenBox = GamepadSkinPresets.defaultScreenBox(normalizedId),
                screenScaleMode = SkinScreenScaleMode.FIT,
                buttons = GamepadSkinPresets.defaultButtons(normalizedId),
            )
        }
    }

    fun clearSkin(systemId: String) {
        val normalizedId = normalizeSystemId(systemId)
        val existing = getConfig(normalizedId)
        existing.imagePath?.let { path ->
            runCatching { File(path).delete() }
        }
        updateConfig(normalizedId) { current ->
            current.copy(
                controlStyle = GamepadControlStyle.DEFAULT,
                imagePath = null,
                imageWidth = 0,
                imageHeight = 0,
                isTransparentCutout = false,
                topFillColorArgb = GamepadSkinConfig.DEFAULT_FILL_COLOR_ARGB,
                bottomFillColorArgb = GamepadSkinConfig.DEFAULT_FILL_COLOR_ARGB,
                screenBox = GamepadSkinPresets.defaultScreenBox(normalizedId),
                screenScaleMode = SkinScreenScaleMode.FIT,
                buttons = GamepadSkinPresets.defaultButtons(normalizedId),
            )
        }
    }

    suspend fun importSkinImage(
        systemId: String,
        sourceUri: Uri,
    ): SkinImportResult =
        withContext(Dispatchers.IO) {
            val normalizedId = normalizeSystemId(systemId)
            val tempFile = File(appContext.cacheDir, "skin_import_${System.currentTimeMillis()}.tmp")
            try {
                runCatching {
                    val copiedBytes = copyUriToFile(sourceUri, tempFile)
                    if (copiedBytes <= 0L) {
                        return@withContext SkinImportResult.Failure("Tidak dapat membuka file gambar.")
                    }

                    val metrics = appContext.resources.displayMetrics
                    val maxEdgePx =
                        max(metrics.widthPixels, metrics.heightPixels)
                            .coerceIn(1280, MAX_SKIN_EDGE_PX)

                    val decoded =
                        decodeBitmapSafely(tempFile, maxEdgePx)
                            ?: return@withContext SkinImportResult.Failure("Format gambar tidak didukung atau rusak.")

                    val bitmap =
                        if (decoded.config != Bitmap.Config.ARGB_8888) {
                            val converted = decoded.copy(Bitmap.Config.ARGB_8888, false)
                            decoded.recycle()
                            converted ?: return@withContext SkinImportResult.Failure("Gagal memproses bitmap gambar.")
                        } else {
                            decoded
                        }

                    try {
                        val dir = skinsDir
                        if (!dir.exists()) dir.mkdirs()

                        // Remove any previous file for this system before writing new one
                        getConfig(normalizedId).imagePath?.let { oldPath ->
                            runCatching { File(oldPath).delete() }
                        }

                        val analysis = analyzeSkinBitmap(bitmap, normalizedId)
                        val hasAlpha = bitmap.hasAlpha() || analysis.isTransparentCutout
                        val ext = if (hasAlpha) "png" else "jpg"
                        val targetFile = File(dir, "${normalizedId}_skin_${System.currentTimeMillis()}.$ext")
                        FileOutputStream(targetFile).use { fos ->
                            val format =
                                if (hasAlpha) {
                                    Bitmap.CompressFormat.PNG
                                } else {
                                    Bitmap.CompressFormat.JPEG
                                }
                            val quality = if (hasAlpha) 100 else 92
                            bitmap.compress(format, quality, fos)
                        }

                        val updated =
                            updateConfig(normalizedId) { current ->
                                current.copy(
                                    controlStyle = GamepadControlStyle.CUSTOM_SKIN,
                                    imagePath = targetFile.absolutePath,
                                    imageWidth = bitmap.width,
                                    imageHeight = bitmap.height,
                                    topFillColorArgb = analysis.topFillColorArgb,
                                    bottomFillColorArgb = analysis.bottomFillColorArgb,
                                    isTransparentCutout = analysis.isTransparentCutout,
                                    screenBox = analysis.suggestedScreenBox.sanitized(),
                                    buttons = GamepadSkinPresets.defaultButtons(normalizedId),
                                )
                            }
                        SkinImportResult.Success(updated)
                    } finally {
                        bitmap.recycle()
                    }
                }.getOrElse { error ->
                    Timber.e(error, "Failed importing gamepad skin image")
                    SkinImportResult.Failure(error.localizedMessage ?: "Gagal mengimpor gambar skin.")
                }
            } finally {
                runCatching {
                    if (tempFile.exists()) tempFile.delete()
                }
            }
        }

    private fun copyUriToFile(
        sourceUri: Uri,
        destFile: File,
    ): Long {
        val resolver = appContext.contentResolver
        resolver.openInputStream(sourceUri)?.use { input ->
            FileOutputStream(destFile).use { output ->
                return input.copyTo(output)
            }
        }
        resolver.openFileDescriptor(sourceUri, "r")?.use { pfd ->
            FileInputStream(pfd.fileDescriptor).use { input ->
                FileOutputStream(destFile).use { output ->
                    return input.copyTo(output)
                }
            }
        }
        return -1L
    }

    private fun decodeBitmapSafely(
        file: File,
        maxEdgePx: Int,
    ): Bitmap? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val fromDecoder =
                runCatching {
                    val source = ImageDecoder.createSource(file)
                    ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                        val srcW = info.size.width
                        val srcH = info.size.height
                        val longest = max(srcW, srcH)
                        if (longest > maxEdgePx && srcW > 0 && srcH > 0) {
                            val scale = maxEdgePx.toFloat() / longest.toFloat()
                            val targetW = (srcW * scale).toInt().coerceAtLeast(1)
                            val targetH = (srcH * scale).toInt().coerceAtLeast(1)
                            decoder.setTargetSize(targetW, targetH)
                        }
                    }
                }.getOrNull()
            if (fromDecoder != null) {
                return fromDecoder
            }
        }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            return null
        }

        val sampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, maxEdgePx)
        val decodeOptions =
            BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
        return BitmapFactory.decodeFile(file.absolutePath, decodeOptions)
    }

    private data class SkinBitmapAnalysis(
        val topFillColorArgb: Long,
        val bottomFillColorArgb: Long,
        val isTransparentCutout: Boolean,
        val suggestedScreenBox: NormalizedRect,
    )

    private fun analyzeSkinBitmap(
        bitmap: Bitmap,
        systemId: String,
    ): SkinBitmapAnalysis {
        val width = bitmap.width
        val height = bitmap.height
        val topFill = sampleEdgeBandColor(bitmap, startY = 0, endY = min(height, max(4, height / 40)))
        val bottomFill =
            sampleEdgeBandColor(
                bitmap,
                startY = max(0, height - max(4, height / 40)),
                endY = height,
            )

        // Downsampled grid analysis for fast, reliable cutout detection (< 5ms)
        val gridW = 64
        val gridH = 96
        val searchMaxRow = (gridH * 0.62f).toInt().coerceAtLeast(1)

        var transparentCutoutCells = 0
        var totalUpperCenterCells = 0

        val isCutoutCell = Array(searchMaxRow) { BooleanArray(gridW) }
        val isTransparentCell = Array(searchMaxRow) { BooleanArray(gridW) }

        for (gy in 0 until searchMaxRow) {
            val py = ((gy + 0.5f) / gridH * height).toInt().coerceIn(0, height - 1)
            for (gx in 0 until gridW) {
                val px = ((gx + 0.5f) / gridW * width).toInt().coerceIn(0, width - 1)
                val pixel = bitmap.getPixel(px, py)
                val alpha = Color.alpha(pixel)
                val r = Color.red(pixel)
                val g = Color.green(pixel)
                val b = Color.blue(pixel)

                val transparent = alpha < 48
                val solidBlack = alpha >= 200 && r < 26 && g < 26 && b < 26

                isTransparentCell[gy][gx] = transparent
                isCutoutCell[gy][gx] = transparent || solidBlack

                if (gx in (gridW / 5)..(gridW * 4 / 5) && gy in (gridH / 10)..(gridH * 45 / 100)) {
                    totalUpperCenterCells++
                    if (transparent) transparentCutoutCells++
                }
            }
        }

        val detectedTransparent =
            totalUpperCenterCells > 0 &&
                (transparentCutoutCells.toFloat() / totalUpperCenterCells.toFloat()) > 0.35f

        val detectedRect =
            findLargestCutoutRect(
                grid = if (detectedTransparent) isTransparentCell else isCutoutCell,
                gridW = gridW,
                gridH = gridH,
            )

        val suggestedBox = detectedRect ?: GamepadSkinPresets.defaultScreenBox(systemId)

        return SkinBitmapAnalysis(
            topFillColorArgb = topFill,
            bottomFillColorArgb = bottomFill,
            isTransparentCutout = detectedTransparent,
            suggestedScreenBox = suggestedBox,
        )
    }

    /**
     * Finds the largest solid axis-aligned rectangle of cutout cells (transparent or dark screen area)
     * in the upper portion of the skin image using maximal-rectangle histogram scan.
     */
    private fun findLargestCutoutRect(
        grid: Array<BooleanArray>,
        gridW: Int,
        gridH: Int,
    ): NormalizedRect? {
        val rows = grid.size
        if (rows == 0) return null
        val heights = IntArray(gridW)
        var bestArea = 0
        var bestLeft = 0
        var bestRight = 0
        var bestTop = 0
        var bestBottom = 0

        for (r in 0 until rows) {
            for (c in 0 until gridW) {
                heights[c] = if (grid[r][c]) heights[c] + 1 else 0
            }
            for (startCol in 0 until gridW) {
                var minH = heights[startCol]
                if (minH == 0) continue
                for (endCol in startCol until gridW) {
                    minH = min(minH, heights[endCol])
                    if (minH == 0) break
                    val area = (endCol - startCol + 1) * minH
                    if (area > bestArea) {
                        bestArea = area
                        bestLeft = startCol
                        bestRight = endCol + 1
                        bestTop = r - minH + 1
                        bestBottom = r + 1
                    }
                }
            }
        }

        val normW = (bestRight - bestLeft).toFloat() / gridW.toFloat()
        val normH = (bestBottom - bestTop).toFloat() / gridH.toFloat()
        // Reject tiny accidental dark patches or full-bleed dark backgrounds
        val isPlausibleScreen =
            normW in 0.42f..0.96f &&
                normH in 0.16f..0.56f &&
                (bestLeft > 0 || bestRight < gridW || bestTop > 0)

        if (!isPlausibleScreen) return null

        return NormalizedRect(
            x = (bestLeft.toFloat() / gridW.toFloat()).coerceIn(0f, 1f),
            y = (bestTop.toFloat() / gridH.toFloat()).coerceIn(0f, 1f),
            width = normW,
            height = normH,
        )
    }

    private fun sampleEdgeBandColor(
        bitmap: Bitmap,
        startY: Int,
        endY: Int,
    ): Long {
        val width = bitmap.width
        val stepX = max(1, width / 32)
        val stepY = max(1, (endY - startY) / 4)
        var sumR = 0L
        var sumG = 0L
        var sumB = 0L
        var samples = 0L

        var y = startY
        while (y < endY) {
            var x = 0
            while (x < width) {
                val px = bitmap.getPixel(x, y)
                if (Color.alpha(px) >= 180) {
                    sumR += Color.red(px)
                    sumG += Color.green(px)
                    sumB += Color.blue(px)
                    samples++
                }
                x += stepX
            }
            y += stepY
        }

        if (samples == 0L) {
            return GamepadSkinConfig.DEFAULT_FILL_COLOR_ARGB
        }

        val r = (sumR / samples).toInt().coerceIn(0, 255)
        val g = (sumG / samples).toInt().coerceIn(0, 255)
        val b = (sumB / samples).toInt().coerceIn(0, 255)
        val argb = Color.argb(255, r, g, b)
        return argb.toLong() and 0xFFFFFFFFL
    }

    private fun computeInSampleSize(
        width: Int,
        height: Int,
        maxEdge: Int,
    ): Int {
        var sample = 1
        var longest = max(width, height)
        while (longest / 2 >= maxEdge) {
            sample *= 2
            longest /= 2
        }
        return sample
    }

    private fun normalizeSystemId(systemId: String): String {
        return when (systemId.lowercase()) {
            GamepadSkinConfig.SYSTEM_NDS -> GamepadSkinConfig.SYSTEM_NDS
            else -> GamepadSkinConfig.SYSTEM_GBA
        }
    }

    private fun updateConfig(
        systemId: String,
        transform: (GamepadSkinConfig) -> GamepadSkinConfig,
    ): GamepadSkinConfig {
        val currentMap = _configs.value.toMutableMap()
        val current = getConfig(systemId)
        val updated = transform(current)
        currentMap[systemId] = updated
        _configs.value = currentMap
        writeStoreToDisk(currentMap)
        return updated
    }

    private fun readStoreFromDisk(): Map<String, GamepadSkinConfig> {
        return runCatching {
            val file = configFile
            if (!file.exists()) return emptyMap()
            val raw = file.readText()
            if (raw.isBlank()) return emptyMap()
            json.decodeFromString<GamepadSkinStore>(raw).configs
        }.getOrElse { error ->
            Timber.w(error, "Unable to decode gamepad skin store")
            emptyMap()
        }
    }

    private fun writeStoreToDisk(configs: Map<String, GamepadSkinConfig>) {
        runCatching {
            val dir = skinsDir
            if (!dir.exists()) dir.mkdirs()
            val encoded = json.encodeToString(GamepadSkinStore(configs))
            val target = configFile
            val tmp = File(dir, "${target.name}.tmp")
            tmp.writeText(encoded)
            if (!tmp.renameTo(target)) {
                target.writeText(encoded)
                tmp.delete()
            }
        }.onFailure { error ->
            Timber.w(error, "Unable to persist gamepad skin store")
        }
    }

    companion object {
        private const val SKINS_DIR = "skins"
        private const val CONFIG_FILE_NAME = "skin_configs.json"
        private const val MAX_SKIN_EDGE_PX = 2048
    }
}
