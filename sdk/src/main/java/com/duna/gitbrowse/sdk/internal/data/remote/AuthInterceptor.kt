package com.duna.gitbrowse.sdk.internal.data.remote

import okhttp3.Interceptor
import okhttp3.Response

/**
 * Adds the standard GitHub headers to every request, plus an optional
 * `Authorization: Bearer <token>` when [token] is non-empty.
 *
 * The SDK is fully usable without a token; this just lifts the
 * unauthenticated rate limit (10 req/min for search) up to the much
 * more generous 5 000 req/hour allowed for personal access tokens.
 */
internal class GithubHeadersInterceptor(
    private val token: String,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val builder = chain.request().newBuilder()
            .header("Accept", "application/vnd.github+json")
            .header("X-GitHub-Api-Version", "2022-11-28")
            .header("User-Agent", "GitBrowse-SDK")

        if (token.isNotBlank()) {
            builder.header("Authorization", "Bearer $token")
        }

        return chain.proceed(builder.build())
    }
}
