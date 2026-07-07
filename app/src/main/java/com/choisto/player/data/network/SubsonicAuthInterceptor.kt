package com.choisto.player.data.network

import com.choisto.player.data.auth.CredentialStore
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Single source of authentication for every request made by the shared OkHttp client
 * (Retrofit API calls, ExoPlayer streaming, Coil cover art, downloads).
 *
 * For each request it:
 *  1. Re-points the request at the currently configured server (scheme/host/port/base path),
 *     keeping only the `rest/...` tail of the path. This lets callers build URLs against a
 *     placeholder host and lets this interceptor normalize them to the real server, including
 *     servers hosted under a sub-path (e.g. `https://host/navidrome`).
 *  2. Appends the Subsonic auth params `u`, `t`, `s`, `v`, `c`, `f=json`.
 *
 * If there are no stored credentials (logged out) the request is passed through untouched.
 * Login itself does NOT go through this interceptor — see AuthRepository.
 */
class SubsonicAuthInterceptor(
    private val credentialStore: CredentialStore,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val creds = credentialStore.current() ?: return chain.proceed(original)
        val base = creds.serverUrl.toHttpUrlOrNull() ?: return chain.proceed(original)

        val segments = original.url.encodedPathSegments
        val restIndex = segments.indexOf("rest")
        val tail = if (restIndex >= 0) segments.subList(restIndex, segments.size) else segments

        val builder = base.newBuilder()
        tail.forEach { builder.addPathSegment(it) }

        // Preserve caller-supplied query params (id, type, query, ...).
        for (name in original.url.queryParameterNames) {
            for (value in original.url.queryParameterValues(name)) {
                if (value != null) builder.addQueryParameter(name, value)
            }
        }

        builder
            .addQueryParameter("u", creds.username)
            .addQueryParameter("t", creds.token)
            .addQueryParameter("s", creds.salt)
            .addQueryParameter("v", SubsonicConstants.PROTOCOL_VERSION)
            .addQueryParameter("c", SubsonicConstants.CLIENT_NAME)
            .addQueryParameter("f", "json")

        val authed = original.newBuilder().url(builder.build()).build()
        return chain.proceed(authed)
    }
}
