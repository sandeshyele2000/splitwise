package com.sandesh.spliteasy.data.remote

import kotlinx.coroutines.runBlocking
import okhttp3.HttpUrl
import okhttp3.Interceptor
import okhttp3.Response

/** Handles only the app API's bearer session. Login failures stay with the sign-in flow. */
internal class SessionInterceptor(
    private val apiBaseUrl: HttpUrl,
    private val currentToken: () -> String?,
    private val invalidateSession: suspend (token: String, notify: Boolean) -> Unit,
) : Interceptor {
    private val publicAuthUrls =
        setOf(apiBaseUrl.resolve("api/auth/login"), apiBaseUrl.resolve("api/auth/register"))
    private val logoutUrl = apiBaseUrl.resolve("api/auth/logout")

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (!isApiOrigin(request.url) || request.url in publicAuthUrls)
            return chain.proceed(request)
        val token = currentToken() ?: return chain.proceed(request)

        val bearer = "Bearer $token"
        val authenticated =
            if (request.header("Authorization") == null) {
                request.newBuilder().header("Authorization", bearer).build()
            } else {
                request
            }
        val response = chain.proceed(authenticated)
        if (
            response.code == 401 &&
                isApiOrigin(response.request.url) &&
                response.request.header("Authorization") == bearer
        ) {
            try {
                runBlocking { invalidateSession(token, request.url != logoutUrl) }
            } catch (error: Exception) {
                response.close()
                throw error
            }
        }
        return response
    }

    private fun isApiOrigin(url: HttpUrl): Boolean =
        url.scheme == apiBaseUrl.scheme &&
            url.host == apiBaseUrl.host &&
            url.port == apiBaseUrl.port
}
