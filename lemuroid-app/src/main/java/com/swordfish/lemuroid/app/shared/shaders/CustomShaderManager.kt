package com.swordfish.lemuroid.app.shared.shaders

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import android.provider.OpenableColumns
import androidx.documentfile.provider.DocumentFile
import com.octopus.emulator.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File

data class CustomShaderFile(
    val id: String,
    val displayName: String,
    val fileName: String,
    val uriString: String,
    val isValidGlsl: Boolean,
)

data class ParsedGlslShader(
    val vertexSource: String,
    val fragmentSource: String,
)

sealed class ShaderImportResult {
    data class Success(val fileName: String) : ShaderImportResult()

    data class Failure(val reason: String) : ShaderImportResult()
}

sealed class CustomShaderLoadResult {
    data class Loaded(val shader: ParsedGlslShader) : CustomShaderLoadResult()

    data class FileNotFound(val reason: String) : CustomShaderLoadResult()

    data class InvalidFormat(val reason: String) : CustomShaderLoadResult()
}

class CustomShaderManager(
    private val context: Context,
    private val sharedPreferences: SharedPreferences,
) {
    private val shaderFilterKey = context.getString(R.string.pref_key_shader_filter)
    private val customFolderUriKey = context.getString(R.string.pref_key_custom_shader_folder_uri)

    private val _selectedFilter = MutableStateFlow(readSelectedFilter())
    val selectedFilter: StateFlow<String> = _selectedFilter.asStateFlow()

    private val _customFolderUri = MutableStateFlow(readCustomFolderUri())
    val customFolderUri: StateFlow<String?> = _customFolderUri.asStateFlow()

    private val preferenceChangeListener =
        SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == null || key == shaderFilterKey) {
                _selectedFilter.value = readSelectedFilter()
            }
            if (key == null || key == customFolderUriKey) {
                _customFolderUri.value = readCustomFolderUri()
            }
        }

    init {
        sharedPreferences.registerOnSharedPreferenceChangeListener(preferenceChangeListener)
    }

    private fun readSelectedFilter(): String {
        return sharedPreferences.getString(shaderFilterKey, DEFAULT_FILTER) ?: DEFAULT_FILTER
    }

    private fun readCustomFolderUri(): String? {
        return sharedPreferences.getString(customFolderUriKey, null)?.takeIf { it.isNotBlank() }
    }

    fun ensureDefaultShaderFolderExists(): File? {
        return runCatching {
            val dir =
                context.getExternalFilesDir(DEFAULT_SHADERS_DIR_NAME)
                    ?: File(context.filesDir, DEFAULT_SHADERS_DIR_NAME)
            if (!dir.exists()) {
                dir.mkdirs()
            }
            dir
        }.onFailure { error ->
            Timber.e(error, "Failed to auto-create default shaders folder")
        }.getOrNull()
    }

    fun getDefaultShaderFolder(): File {
        return ensureDefaultShaderFolderExists() ?: File(context.filesDir, DEFAULT_SHADERS_DIR_NAME)
    }

    fun isUsingCustomFolder(): Boolean {
        return !readCustomFolderUri().isNullOrBlank()
    }

    fun getActiveFolderDisplayPath(): String {
        val customUriString = readCustomFolderUri()
        if (!customUriString.isNullOrBlank()) {
            val parsedName =
                runCatching {
                    val uri = Uri.parse(customUriString)
                    val docName = DocumentFile.fromTreeUri(context, uri)?.name
                    val lastSegment = uri.lastPathSegment?.substringAfter(':')
                    when {
                        !lastSegment.isNullOrBlank() -> lastSegment
                        !docName.isNullOrBlank() -> docName
                        else -> customUriString
                    }
                }.getOrNull()
            if (!parsedName.isNullOrBlank()) {
                return parsedName
            }
        }
        return getDefaultShaderFolder().absolutePath
    }

    fun getActiveFolderShortName(): String {
        val customUriString = readCustomFolderUri()
        if (customUriString.isNullOrBlank()) {
            return context.getString(R.string.shader_folder_default_short_name)
        }
        val friendlyName =
            runCatching {
                val uri = Uri.parse(customUriString)
                val docName = DocumentFile.fromTreeUri(context, uri)?.name?.trim()
                val lastSegment =
                    uri.lastPathSegment
                        ?.substringAfter(':')
                        ?.trimEnd('/')
                        ?.substringAfterLast('/')
                        ?.trim()
                when {
                    !docName.isNullOrBlank() -> docName
                    !lastSegment.isNullOrBlank() -> lastSegment
                    else -> null
                }
            }.getOrNull()
        return friendlyName?.takeIf { it.isNotBlank() }
            ?: context.getString(R.string.shader_folder_custom_badge)
    }

    fun setCustomFolderUri(uri: Uri?) {
        val serialized = uri?.toString()
        sharedPreferences.edit().apply {
            if (serialized.isNullOrBlank()) {
                remove(customFolderUriKey)
            } else {
                putString(customFolderUriKey, serialized)
            }
        }.apply()
        _customFolderUri.value = serialized
    }

    fun selectFilter(filterValue: String) {
        sharedPreferences.edit()
            .putString(shaderFilterKey, filterValue)
            .apply()
        _selectedFilter.value = filterValue
    }

    fun extractDisplayNameFromFilterValue(filterValue: String): String {
        val rawUri = filterValue.removePrefix(CUSTOM_SHADER_PREFIX)
        return runCatching {
            val uri = Uri.parse(rawUri)
            val fromDoc =
                if (uri.scheme == "content") {
                    DocumentFile.fromSingleUri(context, uri)?.name ?: queryDisplayName(uri)
                } else {
                    uri.lastPathSegment?.substringAfterLast('/')
                }
            stripShaderExtension(fromDoc ?: rawUri.substringAfterLast('/'))
        }.getOrDefault(stripShaderExtension(rawUri.substringAfterLast('/')))
    }

    suspend fun scanShaders(): List<CustomShaderFile> =
        withContext(Dispatchers.IO) {
            ensureDefaultShaderFolderExists()
            val customUriString = readCustomFolderUri()
            if (!customUriString.isNullOrBlank()) {
                scanSafFolder(Uri.parse(customUriString))
            } else {
                scanLocalFolder(getDefaultShaderFolder())
            }
        }

    suspend fun importShaderFile(sourceUri: Uri): ShaderImportResult =
        withContext(Dispatchers.IO) {
            runCatching {
                val originalName = queryDisplayName(sourceUri) ?: "custom_shader_${System.currentTimeMillis()}.glsl"
                val sanitizedName = sanitizeShaderFileName(originalName)
                val customUriString = readCustomFolderUri()

                val inputBytes =
                    context.contentResolver.openInputStream(sourceUri)?.use { it.readBytes() }
                        ?: return@withContext ShaderImportResult.Failure("Unable to read source file")

                if (!customUriString.isNullOrBlank()) {
                    val treeUri = Uri.parse(customUriString)
                    val targetDir =
                        DocumentFile.fromTreeUri(context, treeUri)
                            ?: return@withContext ShaderImportResult.Failure("Selected shader folder is inaccessible")
                    targetDir.findFile(sanitizedName)?.delete()
                    val createdFile =
                        targetDir.createFile("application/octet-stream", sanitizedName)
                            ?: return@withContext ShaderImportResult.Failure("Unable to create shader file in folder")
                    context.contentResolver.openOutputStream(createdFile.uri)?.use { output ->
                        output.write(inputBytes)
                    } ?: return@withContext ShaderImportResult.Failure("Unable to write shader file")
                } else {
                    val defaultDir = getDefaultShaderFolder()
                    val destination = File(defaultDir, sanitizedName)
                    destination.writeBytes(inputBytes)
                }

                ShaderImportResult.Success(sanitizedName)
            }.getOrElse { error ->
                Timber.e(error, "Failed to import custom GLSL shader from %s", sourceUri)
                ShaderImportResult.Failure(error.localizedMessage ?: "Import error")
            }
        }

    fun loadSinglePassGlsl(uriString: String): CustomShaderLoadResult {
        return try {
            val content =
                readTextFromUriString(uriString)
                    ?: return CustomShaderLoadResult.FileNotFound("File shader tidak ditemukan")
            val parsed =
                parseGlslSource(content)
                    ?: return CustomShaderLoadResult.InvalidFormat("Format GLSL tidak valid")
            CustomShaderLoadResult.Loaded(parsed)
        } catch (e: java.io.FileNotFoundException) {
            Timber.w(e, "Custom GLSL shader file not found: %s", uriString)
            CustomShaderLoadResult.FileNotFound("File shader tidak ditemukan")
        } catch (e: SecurityException) {
            Timber.w(e, "No permission to read custom GLSL shader: %s", uriString)
            CustomShaderLoadResult.FileNotFound("Akses file shader ditolak")
        } catch (e: Exception) {
            Timber.e(e, "Failed to load custom GLSL shader: %s", uriString)
            CustomShaderLoadResult.InvalidFormat(e.localizedMessage ?: "Gagal membaca file shader")
        }
    }

    fun parseSinglePassGlsl(uriString: String): ParsedGlslShader? {
        return when (val result = loadSinglePassGlsl(uriString)) {
            is CustomShaderLoadResult.Loaded -> result.shader
            else -> null
        }
    }

    private fun scanLocalFolder(folder: File): List<CustomShaderFile> {
        val files = folder.listFiles().orEmpty()
        return files
            .filter { it.isFile && hasShaderExtension(it.name) }
            .sortedBy { it.name.lowercase() }
            .map { file ->
                val uriString = Uri.fromFile(file).toString()
                val isValid = runCatching { parseGlslSource(file.readText()) != null }.getOrDefault(false)
                CustomShaderFile(
                    id = "$CUSTOM_SHADER_PREFIX$uriString",
                    displayName = stripShaderExtension(file.name),
                    fileName = file.name,
                    uriString = uriString,
                    isValidGlsl = isValid,
                )
            }
    }

    private fun scanSafFolder(treeUri: Uri): List<CustomShaderFile> {
        val root = DocumentFile.fromTreeUri(context, treeUri) ?: return emptyList()
        if (!root.exists() || !root.isDirectory) return emptyList()

        return root.listFiles()
            .filter { file ->
                val name = file.name ?: return@filter false
                file.isFile && hasShaderExtension(name)
            }
            .sortedBy { it.name?.lowercase().orEmpty() }
            .mapNotNull { docFile ->
                val fileName = docFile.name ?: return@mapNotNull null
                val uriString = docFile.uri.toString()
                val isValid = runCatching { parseSinglePassGlsl(uriString) != null }.getOrDefault(false)
                CustomShaderFile(
                    id = "$CUSTOM_SHADER_PREFIX$uriString",
                    displayName = stripShaderExtension(fileName),
                    fileName = fileName,
                    uriString = uriString,
                    isValidGlsl = isValid,
                )
            }
    }

    private fun readTextFromUriString(uriString: String): String? {
        val trimmed = uriString.removePrefix(CUSTOM_SHADER_PREFIX)
        val uri = Uri.parse(trimmed)
        return when (uri.scheme) {
            "content" ->
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            "file" ->
                uri.path?.let { File(it) }?.takeIf { it.exists() }?.readText()
            else ->
                File(trimmed).takeIf { it.exists() }?.readText()
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        if (uri.scheme == "content") {
            runCatching {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
                    if (it.moveToFirst()) {
                        val idx = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) return it.getString(idx)
                    }
                }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/')
    }

    private fun sanitizeShaderFileName(rawName: String): String {
        val cleaned = rawName.substringAfterLast('/').replace(Regex("[^a-zA-Z0-9._ -]"), "_").trim()
        val base = cleaned.ifBlank { "custom_shader" }
        return if (hasShaderExtension(base)) base else "$base.glsl"
    }

    private fun hasShaderExtension(name: String): Boolean {
        val lower = name.lowercase()
        return lower.endsWith(".glsl") || lower.endsWith(".gsls")
    }

    private fun stripShaderExtension(name: String): String {
        return name.replace(Regex("\\.(glsl|gsls)$", RegexOption.IGNORE_CASE), "")
    }

    companion object {
        const val DEFAULT_SHADERS_DIR_NAME = "shaders"
        const val DEFAULT_FILTER = "auto"
        const val CUSTOM_SHADER_PREFIX = "custom:"

        fun isCustomShaderValue(value: String): Boolean {
            return value.startsWith(CUSTOM_SHADER_PREFIX)
        }

        private const val GLES_PRECISION_HEADER =
            "#ifdef GL_ES\n" +
                "#ifdef GL_FRAGMENT_PRECISION_HIGH\n" +
                "precision highp float;\n" +
                "#else\n" +
                "precision mediump float;\n" +
                "#endif\n" +
                "#endif\n"

        private val VERSION_DIRECTIVE_REGEX = Regex("^\\s*#version\\b.*$")
        private val PRECISION_DIRECTIVE_REGEX = Regex("\\bprecision\\s+(lowp|mediump|highp)\\s+float\\s*;")

        fun parseGlslSource(rawSource: String): ParsedGlslShader? {
            val normalized = rawSource.replace("\r\n", "\n").replace("\r", "\n").trim()
            if (normalized.isBlank()) return null

            val hasVertexMarker =
                normalized.contains("#if defined(VERTEX)", ignoreCase = true) ||
                    normalized.contains("#ifdef VERTEX", ignoreCase = true) ||
                    normalized.contains("#elif defined(VERTEX)", ignoreCase = true)
            val hasFragmentMarker =
                normalized.contains("#if defined(FRAGMENT)", ignoreCase = true) ||
                    normalized.contains("#ifdef FRAGMENT", ignoreCase = true) ||
                    normalized.contains("#elif defined(FRAGMENT)", ignoreCase = true)

            if (hasVertexMarker && hasFragmentMarker) {
                val vertexSource = buildGlslStage(normalized, stageDefine = "VERTEX", ensurePrecision = false)
                val fragmentSource = buildGlslStage(normalized, stageDefine = "FRAGMENT", ensurePrecision = true)
                return ParsedGlslShader(vertexSource = vertexSource, fragmentSource = fragmentSource)
            }

            if (normalized.contains("void main", ignoreCase = true)) {
                val fragmentSource = buildGlslStage(normalized, stageDefine = null, ensurePrecision = true)
                return ParsedGlslShader(vertexSource = "", fragmentSource = fragmentSource)
            }

            return null
        }

        private fun buildGlslStage(
            source: String,
            stageDefine: String?,
            ensurePrecision: Boolean,
        ): String {
            val lines = source.split('\n')
            val firstNonEmptyIndex = lines.indexOfFirst { it.isNotBlank() }
            val hasVersionHeader =
                firstNonEmptyIndex >= 0 && VERSION_DIRECTIVE_REGEX.matches(lines[firstNonEmptyIndex])

            val headerBuilder = StringBuilder()
            if (hasVersionHeader) {
                headerBuilder.append(lines[firstNonEmptyIndex].trim()).append('\n')
            }
            if (stageDefine != null) {
                headerBuilder.append("#define ").append(stageDefine).append('\n')
            }
            if (ensurePrecision && !PRECISION_DIRECTIVE_REGEX.containsMatchIn(source)) {
                headerBuilder.append(GLES_PRECISION_HEADER)
            }

            val body =
                if (hasVersionHeader) {
                    lines.filterIndexed { index, _ -> index != firstNonEmptyIndex }.joinToString("\n")
                } else {
                    source
                }

            return headerBuilder.append(body).toString()
        }
    }
}
