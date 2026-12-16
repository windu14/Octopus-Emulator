package com.swordfish.lemuroid.app.shared.covers

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.Response
import timber.log.Timber
import java.io.IOException

/**
 * Ensures reliable boxart downloads for GBA and NDS covers:
 * 1. Sends a clean User-Agent header so thumbnail CDNs and GitHub do not reject requests.
 * 2. Upgrades legacy cleartext http://thumbnails.libretro.com URLs to HTTPS automatically.
 * 3. If thumbnails.libretro.com fails (network error or non-2xx status), transparently retries
 *    the matching boxart from raw.githubusercontent.com/libretro-thumbnails.
 */
object LibretroThumbnailFallbackInterceptor : Interceptor {
    private const val USER_AGENT = "OctopusEmulator/1.0 (Android)"
    private const val LIBRETRO_HOST = "thumbnails.libretro.com"

    private val SYSTEM_TO_GITHUB_REPO =
        mapOf(
            "Nintendo - Game Boy Advance" to "Nintendo_-_Game_Boy_Advance",
            "Nintendo - Nintendo DS" to "Nintendo_-_Nintendo_DS",
        )

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()
        val upgradedUrl =
            if (originalRequest.url.scheme == "http" && originalRequest.url.host == LIBRETRO_HOST) {
                originalRequest.url.newBuilder().scheme("https").build()
            } else {
                originalRequest.url
            }

        val requestWithHeaders =
            originalRequest.newBuilder()
                .url(upgradedUrl)
                .header("User-Agent", USER_AGENT)
                .build()

        val mirrorUrl = buildGitHubMirrorUrl(upgradedUrl.toString())

        val primaryResponse =
            try {
                chain.proceed(requestWithHeaders)
            } catch (ioException: IOException) {
                if (mirrorUrl != null) {
                    Timber.d("Primary cover fetch failed, trying GitHub mirror: $mirrorUrl")
                    return chain.proceed(
                        requestWithHeaders.newBuilder()
                            .url(mirrorUrl)
                            .build(),
                    )
                }
                throw ioException
            }

        if (!primaryResponse.isSuccessful && mirrorUrl != null) {
            primaryResponse.close()
            Timber.d("Primary cover HTTP ${primaryResponse.code}, trying GitHub mirror: $mirrorUrl")
            return chain.proceed(
                requestWithHeaders.newBuilder()
                    .url(mirrorUrl)
                    .build(),
            )
        }

        return primaryResponse
    }

    private fun buildGitHubMirrorUrl(primaryUrl: String): String? {
        val parsed = primaryUrl.toHttpUrlOrNull() ?: return null
        if (parsed.host != LIBRETRO_HOST) return null
        val segments = parsed.pathSegments
        if (segments.size < 3) return null

        val systemFolder = segments[0]
        val repoName = SYSTEM_TO_GITHUB_REPO[systemFolder] ?: return null
        val imageType = segments[1]
        val encodedFileName = parsed.encodedPathSegments.drop(2).joinToString("/")
        if (encodedFileName.isBlank()) return null

        return "https://raw.githubusercontent.com/libretro-thumbnails/$repoName/master/$imageType/$encodedFileName"
    }
}
