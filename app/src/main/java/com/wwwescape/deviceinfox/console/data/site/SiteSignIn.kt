package com.wwwescape.deviceinfox.console.data.site

import com.wwwescape.deviceinfox.console.data.network.AuthAuthenticator
import com.wwwescape.deviceinfox.console.data.network.ConsoleAuthTokenStore
import java.io.IOException
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response

/**
 * Signs in to the couple's own website with the account already signed in here, so it doesn't ask
 * for its own login. Optional for a site: one that supports it has a `_auth/app` address next to
 * its home page, which checks the access token with the couple's server and answers with session
 * cookies.
 *
 * The first request carries no token. Only a site that answers it with the expected challenge gets
 * one, so an ordinary website set as the couple's site never sees it.
 */
@Singleton
class SiteSignIn @Inject constructor(
    private val tokenStore: ConsoleAuthTokenStore,
    private val authAuthenticator: AuthAuthenticator,
) {
    // Its own client: the console's would send every request to the couple's server instead, with
    // the token already attached. No redirects, so the token can't be carried to another address.
    private val client = OkHttpClient.Builder()
        .followRedirects(false)
        .followSslRedirects(false)
        .callTimeout(10, TimeUnit.SECONDS)
        .build()

    /** The site's `Set-Cookie` values, or none if it doesn't support this or it failed for any
     * reason. The site then shows its own login, so there is nothing to report. */
    suspend fun cookies(site: ConsoleSite): List<String> = withContext(Dispatchers.IO) {
        val url = site.url.toHttpUrlOrNull()?.takeIf { it.isHttps }?.resolve("_auth/app")
            ?: return@withContext emptyList()
        try {
            if (!post(url, token = null).use { it.asksForConsoleToken() }) return@withContext emptyList()
            val token = tokenStore.accessToken ?: return@withContext emptyList()
            post(url, token).use { response ->
                if (response.code != 401) return@withContext response.sessionCookies()
            }
            // Most likely expired: it only lasts minutes.
            val freshToken = authAuthenticator.refreshTokenBlocking() ?: return@withContext emptyList()
            post(url, freshToken).use { it.sessionCookies() }
        } catch (_: IOException) {
            emptyList()
        }
    }

    private fun post(url: HttpUrl, token: String?): Response {
        val request = Request.Builder().url(url).post(ByteArray(0).toRequestBody())
        if (token != null) request.header("Authorization", "Bearer $token")
        return client.newCall(request.build()).execute()
    }

    private fun Response.asksForConsoleToken(): Boolean =
        code == 401 && challenges().any { it.scheme.equals("Bearer", ignoreCase = true) && it.realm == REALM }

    private fun Response.sessionCookies(): List<String> = if (isSuccessful) headers("Set-Cookie") else emptyList()

    private companion object {
        const val REALM = "console"
    }
}
