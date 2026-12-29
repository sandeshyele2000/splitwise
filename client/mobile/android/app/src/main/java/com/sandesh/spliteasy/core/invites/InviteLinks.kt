package com.sandesh.spliteasy.core.invites

import com.sandesh.spliteasy.BuildConfig
import java.net.URI

/** Only exact-origin HTTPS invitations are accepted, including the configured port. */
internal object InviteLinks {
    private val tokenPattern = Regex("[A-Za-z0-9_-]{43}")

    fun parse(link: String, server: String = BuildConfig.API_BASE_URL): Pair<String, String>? =
        runCatching {
            val base = URI(server)
            val uri = URI(link.trim())
            require(base.scheme == "https" && uri.scheme == "https")
            require(
                uri.host?.equals(base.host, ignoreCase = true) == true &&
                    effectivePort(uri) == effectivePort(base)
            )
            require(uri.rawUserInfo == null && uri.rawQuery == null && uri.rawFragment == null)
            val prefix = base.path.trimEnd('/') + "/invite/"
            require(uri.rawPath.startsWith(prefix))
            val parts = uri.rawPath.removePrefix(prefix).split('/')
            require(
                parts.size == 2 &&
                    parts[0] in listOf("friend", "group") &&
                    tokenPattern.matches(parts[1])
            )
            parts[0] to parts[1]
        }
        .getOrNull()

    fun create(kind: String, token: String, server: String = BuildConfig.API_BASE_URL): String {
        val link = server.trimEnd('/') + "/invite/$kind/$token"
        require(parse(link, server) != null) { "An HTTPS server URL is required" }
        return link
    }

    private fun effectivePort(uri: URI) = if (uri.port == -1) 443 else uri.port

    fun configured() = runCatching {
        URI(BuildConfig.API_BASE_URL).scheme == "https"
    }
        .getOrDefault(false)
}
