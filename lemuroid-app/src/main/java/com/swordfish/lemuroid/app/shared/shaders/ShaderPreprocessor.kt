package com.swordfish.lemuroid.app.shared.shaders

/**
 * Pure-Kotlin RetroArch GLSL -> Android OpenGL ES preprocessor.
 *
 * Handles:
 * 1. UTF-8 BOM stripping & CRLF normalization.
 * 2. Early detection of unsupported multi-pass presets (.glslp) and Vulkan/Slang shaders.
 * 3. Single-file RetroArch `.glsl` stage separation (`VERTEX` / `FRAGMENT` defines).
 * 4. Fragment-only `.glsl` pairing with a varying-matched OpenGL ES vertex shader.
 * 5. `#pragma parameter` -> `#ifndef NAME / #define NAME DEFAULT / #endif` conversion and
 *    stripping of non-GLES `#pragma` directives.
 * 6. `#version` normalization (keeps `#version 300 es` on line 1; removes desktop `#version 120..450`
 *    so shaders compile cleanly as GLSL ES 1.00).
 * 7. Precision header & RetroArch `COMPAT_*` macro injection without redefining macros already
 *    declared by the shader.
 */
object ShaderPreprocessor {
    sealed class PreprocessResult {
        data class Success(
            val vertexSource: String,
            val fragmentSource: String,
        ) : PreprocessResult()

        data class Unsupported(val reason: String) : PreprocessResult()
    }

    private val VERSION_LINE_REGEX = Regex("^\\s*#\\s*version\\s+(.+)$")
    private val PRAGMA_PARAM_REGEX =
        Regex("^\\s*#\\s*pragma\\s+parameter\\s+([A-Za-z_][A-Za-z0-9_]*)\\s+\"[^\"]*\"\\s+([+-]?\\d+(?:\\.\\d+)?(?:[eE][+-]?\\d+)?)")
    private val PRAGMA_ANY_REGEX = Regex("^\\s*#\\s*pragma\\b.*$")
    private val PRECISION_FLOAT_REGEX = Regex("\\bprecision\\s+(lowp|mediump|highp)\\s+float\\s*;")
    private val VERTEX_MARKER_REGEX =
        Regex("#\\s*(?:if\\s+defined\\s*\\(\\s*VERTEX\\s*\\)|ifdef\\s+VERTEX|elif\\s+defined\\s*\\(\\s*VERTEX\\s*\\))")
    private val FRAGMENT_MARKER_REGEX =
        Regex("#\\s*(?:if\\s+defined\\s*\\(\\s*FRAGMENT\\s*\\)|ifdef\\s+FRAGMENT|elif\\s+defined\\s*\\(\\s*FRAGMENT\\s*\\))")
    private val PRESET_FILE_REGEX = Regex("(?m)^\\s*(?:shaders\\s*=\\s*\\d+|shader0\\s*=)")
    private val SLANG_SHADER_REGEX =
        Regex("(?:layout\\s*\\(\\s*(?:push_constant|set\\s*=)|#\\s*pragma\\s+stage\\s+(?:vertex|fragment))", RegexOption.IGNORE_CASE)
    private val VARYING_DECL_REGEX =
        Regex(
            "(?m)^\\s*(?:varying|in|COMPAT_VARYING)\\s+(?:(?:lowp|mediump|highp|HIGHP|COMPAT_PRECISION)\\s+)?(vec[234])\\s+([A-Za-z_][A-Za-z0-9_]*)\\s*;",
        )

    private const val GLES_HIGHP_MACRO =
        "#ifdef GL_FRAGMENT_PRECISION_HIGH\n" +
            "#define HIGHP highp\n" +
            "#else\n" +
            "#define HIGHP mediump\n" +
            "#endif\n"

    private const val GLES_PRECISION_FLOAT =
        "#ifdef GL_ES\n" +
            "#ifdef GL_FRAGMENT_PRECISION_HIGH\n" +
            "precision highp float;\n" +
            "#else\n" +
            "precision mediump float;\n" +
            "#endif\n" +
            "#endif\n"

    fun preprocess(rawSource: String): PreprocessResult {
        val cleaned =
            rawSource
                .removePrefix("\uFEFF")
                .replace("\r\n", "\n")
                .replace("\r", "\n")
                .trim()

        if (cleaned.isBlank()) {
            return PreprocessResult.Unsupported("File shader kosong")
        }

        if (PRESET_FILE_REGEX.containsMatchIn(cleaned)) {
            return PreprocessResult.Unsupported("Preset multi-pass (.glslp) tidak didukung; gunakan shader 1-pass (.glsl)")
        }

        if (SLANG_SHADER_REGEX.containsMatchIn(cleaned)) {
            return PreprocessResult.Unsupported("Shader Slang/Vulkan tidak didukung di OpenGL ES; gunakan format .glsl")
        }

        val hasVertexMarker = VERTEX_MARKER_REGEX.containsMatchIn(cleaned)
        val hasFragmentMarker = FRAGMENT_MARKER_REGEX.containsMatchIn(cleaned)

        val extracted = extractDirectives(cleaned)
        val versionLine = extracted.glesVersionLine
        val isGles300 = versionLine != null && versionLine.contains("300")
        val paramDefines = buildParameterDefines(extracted.parameters)
        val body = extracted.sanitizedBody

        if (hasVertexMarker && hasFragmentMarker) {
            val vertexSource =
                assembleStage(
                    body = body,
                    versionLine = versionLine,
                    isGles300 = isGles300,
                    stageDefine = "VERTEX",
                    isFragment = false,
                    paramDefines = paramDefines,
                )
            val fragmentSource =
                assembleStage(
                    body = body,
                    versionLine = versionLine,
                    isGles300 = isGles300,
                    stageDefine = "FRAGMENT",
                    isFragment = true,
                    paramDefines = paramDefines,
                )
            return PreprocessResult.Success(
                vertexSource = vertexSource,
                fragmentSource = fragmentSource,
            )
        }

        if (body.contains("void main", ignoreCase = true) || body.contains("main(", ignoreCase = true)) {
            val fragmentSource =
                assembleStage(
                    body = body,
                    versionLine = versionLine,
                    isGles300 = isGles300,
                    stageDefine = null,
                    isFragment = true,
                    paramDefines = paramDefines,
                )
            val vertexSource = buildCompatibleVertexShaderForFragment(fragmentSource, versionLine, isGles300)
            return PreprocessResult.Success(
                vertexSource = vertexSource,
                fragmentSource = fragmentSource,
            )
        }

        return PreprocessResult.Unsupported("Tidak ditemukan fungsi main() GLSL yang valid")
    }

    private data class ExtractedDirectives(
        val glesVersionLine: String?,
        val parameters: LinkedHashMap<String, String>,
        val sanitizedBody: String,
    )

    private fun extractDirectives(source: String): ExtractedDirectives {
        var glesVersionLine: String? = null
        val parameters = LinkedHashMap<String, String>()
        val outputLines = ArrayList<String>()

        for (line in source.split('\n')) {
            val versionMatch = VERSION_LINE_REGEX.matchEntire(line)
            if (versionMatch != null) {
                val spec = versionMatch.groupValues[1].trim()
                if (spec.contains("300") && spec.contains("es", ignoreCase = true)) {
                    glesVersionLine = "#version 300 es"
                }
                // Desktop #version 110/120/130/140/330/450 or redundant #version 100 are stripped
                // so Android OpenGL ES compiles cleanly in ES 2.0 (GLSL ES 1.00) or ES 3.0.
                outputLines.add("// normalized version: $spec")
                continue
            }

            val pragmaParamMatch = PRAGMA_PARAM_REGEX.matchEntire(line)
            if (pragmaParamMatch != null) {
                val name = pragmaParamMatch.groupValues[1]
                val defaultValue = pragmaParamMatch.groupValues[2]
                parameters[name] = defaultValue
                outputLines.add("// parameter $name = $defaultValue")
                continue
            }

            if (PRAGMA_ANY_REGEX.matches(line)) {
                val trimmed = line.trim()
                if (trimmed.startsWith("#pragma STDGL", ignoreCase = true)) {
                    outputLines.add(line)
                } else {
                    outputLines.add("// stripped pragma: $trimmed")
                }
                continue
            }

            outputLines.add(line)
        }

        return ExtractedDirectives(
            glesVersionLine = glesVersionLine,
            parameters = parameters,
            sanitizedBody = outputLines.joinToString("\n"),
        )
    }

    private fun buildParameterDefines(parameters: Map<String, String>): String {
        if (parameters.isEmpty()) return ""
        val sb = StringBuilder()
        for ((name, defaultValue) in parameters) {
            sb.append("#ifndef ").append(name).append('\n')
            sb.append("#define ").append(name).append(' ').append(defaultValue).append('\n')
            sb.append("#endif\n")
        }
        return sb.toString()
    }

    private fun assembleStage(
        body: String,
        versionLine: String?,
        isGles300: Boolean,
        stageDefine: String?,
        isFragment: Boolean,
        paramDefines: String,
    ): String {
        val header = StringBuilder()

        // #version MUST be the absolute first line with no characters before it.
        if (versionLine != null) {
            header.append(versionLine).append('\n')
        }

        if (stageDefine != null) {
            header.append("#define ").append(stageDefine).append('\n')
        }

        if (isFragment && !PRECISION_FLOAT_REGEX.containsMatchIn(body)) {
            header.append(GLES_PRECISION_FLOAT)
        }

        if (!definesMacro(body, "HIGHP")) {
            header.append(GLES_HIGHP_MACRO)
        }

        header.append(buildCompatMacros(body, isGles300 = isGles300, isFragment = isFragment))

        if (paramDefines.isNotEmpty()) {
            header.append(paramDefines)
        }

        return header.append(body).toString()
    }

    private fun buildCompatMacros(
        body: String,
        isGles300: Boolean,
        isFragment: Boolean,
    ): String {
        val sb = StringBuilder()

        if (usesIdentifier(body, "COMPAT_PRECISION") && !definesMacro(body, "COMPAT_PRECISION")) {
            sb.append(
                "#ifndef COMPAT_PRECISION\n" +
                    "#ifdef GL_ES\n" +
                    "#ifdef GL_FRAGMENT_PRECISION_HIGH\n" +
                    "#define COMPAT_PRECISION highp\n" +
                    "#else\n" +
                    "#define COMPAT_PRECISION mediump\n" +
                    "#endif\n" +
                    "#else\n" +
                    "#define COMPAT_PRECISION\n" +
                    "#endif\n" +
                    "#endif\n",
            )
        }

        if (usesIdentifier(body, "COMPAT_ATTRIBUTE") && !definesMacro(body, "COMPAT_ATTRIBUTE")) {
            val replacement = if (isGles300) "in" else "attribute"
            sb.append("#ifndef COMPAT_ATTRIBUTE\n#define COMPAT_ATTRIBUTE ").append(replacement).append("\n#endif\n")
        }

        if (usesIdentifier(body, "COMPAT_VARYING") && !definesMacro(body, "COMPAT_VARYING")) {
            val replacement =
                when {
                    isGles300 && isFragment -> "in"
                    isGles300 -> "out"
                    else -> "varying"
                }
            sb.append("#ifndef COMPAT_VARYING\n#define COMPAT_VARYING ").append(replacement).append("\n#endif\n")
        }

        if (usesIdentifier(body, "COMPAT_TEXTURE") && !definesMacro(body, "COMPAT_TEXTURE")) {
            val replacement = if (isGles300) "texture" else "texture2D"
            sb.append("#ifndef COMPAT_TEXTURE\n#define COMPAT_TEXTURE ").append(replacement).append("\n#endif\n")
        }

        if (isFragment && usesIdentifier(body, "COMPAT_FRAGCOLOR") && !definesMacro(body, "COMPAT_FRAGCOLOR")) {
            if (isGles300) {
                if (!body.contains("out vec4 FragColor") && !body.contains("FragColor;")) {
                    sb.append("out vec4 FragColor;\n")
                }
                sb.append("#ifndef COMPAT_FRAGCOLOR\n#define COMPAT_FRAGCOLOR FragColor\n#endif\n")
            } else {
                sb.append("#ifndef COMPAT_FRAGCOLOR\n#define COMPAT_FRAGCOLOR gl_FragColor\n#endif\n")
            }
        }

        return sb.toString()
    }

    private fun buildCompatibleVertexShaderForFragment(
        fragmentSource: String,
        versionLine: String?,
        isGles300: Boolean,
    ): String {
        val attrKeyword = if (isGles300) "in" else "attribute"
        val varyingKeyword = if (isGles300) "out" else "varying"

        // Discover any custom varying names declared by the fragment shader so types match 100%.
        val declaredVaryings = LinkedHashMap<String, String>()
        for (match in VARYING_DECL_REGEX.findAll(fragmentSource)) {
            val vecType = match.groupValues[1]
            val name = match.groupValues[2]
            declaredVaryings.putIfAbsent(name, vecType)
        }

        val sb = StringBuilder()
        if (versionLine != null) {
            sb.append(versionLine).append('\n')
        }
        sb.append(GLES_HIGHP_MACRO)
        sb.append(attrKeyword).append(" vec4 vPosition;\n")
        sb.append(attrKeyword).append(" vec2 vCoordinate;\n")
        sb.append("uniform mediump float screenDensity;\n")
        sb.append("uniform HIGHP vec2 textureSize;\n")

        // Standard LibretroDroid varyings
        val emittedNames = HashSet<String>()
        if (declaredVaryings["coords"] == null) {
            sb.append(varyingKeyword).append(" HIGHP vec2 coords;\n")
            emittedNames.add("coords")
        }
        if (declaredVaryings["screenCoords"] == null) {
            sb.append(varyingKeyword).append(" HIGHP vec2 screenCoords;\n")
            emittedNames.add("screenCoords")
        }
        if (declaredVaryings["screenMaskStrength"] == null) {
            sb.append(varyingKeyword).append(" mediump float screenMaskStrength;\n")
            emittedNames.add("screenMaskStrength")
        }

        // Emit exact varying declarations expected by fragment-only RetroArch/custom shaders
        for ((name, vecType) in declaredVaryings) {
            if (name !in emittedNames) {
                sb.append(varyingKeyword).append(" HIGHP ").append(vecType).append(' ').append(name).append(";\n")
                emittedNames.add(name)
            }
        }

        sb.append("void main() {\n")
        sb.append("  HIGHP vec2 safeTexSize = max(textureSize, vec2(1.0));\n")
        if ("coords" !in declaredVaryings) {
            sb.append("  coords = vCoordinate;\n")
        }
        if ("screenCoords" !in declaredVaryings) {
            sb.append("  screenCoords = vCoordinate * safeTexSize;\n")
        }
        if ("screenMaskStrength" !in declaredVaryings) {
            sb.append("  screenMaskStrength = smoothstep(2.0, 6.0, screenDensity);\n")
        }

        for ((name, vecType) in declaredVaryings) {
            val lower = name.lowercase()
            val assignExpr =
                when {
                    lower.contains("screencoord") ->
                        when (vecType) {
                            "vec4" -> "vec4(vCoordinate * safeTexSize, 0.0, 1.0)"
                            "vec3" -> "vec3(vCoordinate * safeTexSize, 0.0)"
                            else -> "vCoordinate * safeTexSize"
                        }
                    lower.contains("color") || lower == "col0" ->
                        when (vecType) {
                            "vec4" -> "vec4(1.0)"
                            "vec3" -> "vec3(1.0)"
                            else -> "vec2(1.0)"
                        }
                    else ->
                        when (vecType) {
                            "vec4" -> "vec4(vCoordinate, 0.0, 1.0)"
                            "vec3" -> "vec3(vCoordinate, 0.0)"
                            else -> "vCoordinate"
                        }
                }
            sb.append("  ").append(name).append(" = ").append(assignExpr).append(";\n")
        }

        sb.append("  gl_Position = vPosition;\n")
        sb.append("}\n")
        return sb.toString()
    }

    private fun definesMacro(
        source: String,
        macroName: String,
    ): Boolean {
        return Regex("#\\s*define\\s+$macroName\\b").containsMatchIn(source)
    }

    private fun usesIdentifier(
        source: String,
        identifier: String,
    ): Boolean {
        return Regex("\\b$identifier\\b").containsMatchIn(source)
    }
}
