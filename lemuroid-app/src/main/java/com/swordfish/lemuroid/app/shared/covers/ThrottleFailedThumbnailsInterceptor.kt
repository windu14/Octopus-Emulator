package com.swordfish.lemuroid.app.shared.covers

import android.util.LruCache
import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException

object ThrottleFailedThumbnailsInterceptor : Interceptor {
    private const val FAILURE_CACHE_TTL_MS = 10L * 60L * 1000L

    private data class FailureRecord(
        val statusCode: Int,
        val timestampMs: Long,
    )

    private val failedThumbnails = LruCache<String, FailureRecord>(4096)

    fun clear() {
        failedThumbnails.evictAll()
    }

    override fun intercept(chain: Interceptor.Chain): Response {
        val requestUrl = chain.request().url.toString()
        val now = System.currentTimeMillis()
        val previousFailure = failedThumbnails[requestUrl]
        if (previousFailure != null) {
            if (now - previousFailure.timestampMs < FAILURE_CACHE_TTL_MS) {
                throw IOException("Thumbnail previously failed with code: ${previousFailure.statusCode}")
            } else {
                failedThumbnails.remove(requestUrl)
            }
        }

        val response = chain.proceed(chain.request())
        // Only cache permanent missing-resource codes (404/410) so transient offline/5xx errors can retry
        if (response.code == 404 || response.code == 410) {
            failedThumbnails.put(requestUrl, FailureRecord(response.code, now))
        }

        return response
    }
}
