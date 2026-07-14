package com.wwwescape.deviceinfox.console.ui.site

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.wwwescape.deviceinfox.R
import com.wwwescape.deviceinfox.console.data.site.ConsoleSite
import kotlinx.coroutines.launch

/** The couple's own website ([ConsoleSite]), shown inside the app. The site decides who gets in:
 * no password or key of its belongs in this app, where it could be read out of the APK.
 * [signInCookies] asks it to accept the account signed in here (see
 * [com.wwwescape.deviceinfox.console.data.site.SiteSignIn]); with none, it shows its own login.
 *
 * Only pages under the site's own address load here; other https links open in the browser, which
 * also locks the console like any other way of leaving it. The sign-in cookies and cached pages
 * are wiped when this screen closes, which includes the console locking, since that finishes its
 * Activity. They are wiped before loading too, in case the process was killed before it could. The
 * site's local storage is kept on purpose, for things like favorites.
 *
 * System back steps through the site's pages first; the arrow always leaves. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SiteScreen(site: ConsoleSite, signInCookies: suspend () -> List<String>, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var isLoading by remember { mutableStateOf(true) }
    var hasFailed by remember { mutableStateOf(false) }
    var webView by remember { mutableStateOf<WebView?>(null) }
    var canGoBack by remember { mutableStateOf(false) }

    BackHandler(enabled = canGoBack) { webView?.goBack() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(siteTitle(site), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
            )
        },
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding).consumeWindowInsets(innerPadding).imePadding()) {
            if (hasFailed) {
                Column(
                    modifier = Modifier.align(Alignment.Center).padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text(stringResource(R.string.console_error_network), textAlign = TextAlign.Center)
                    // Leaving the error state recreates the WebView, which loads the site again.
                    Button(onClick = { isLoading = true; hasFailed = false }) {
                        Text(stringResource(R.string.console_update_how_to_retry_action))
                    }
                }
            } else {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { context ->
                        @SuppressLint("SetJavaScriptEnabled") // The site needs it, and only the site loads here.
                        val view = WebView(context).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT,
                            )
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.allowFileAccess = false
                            settings.allowContentAccess = false
                            webChromeClient = WebChromeClient()
                            webViewClient = SiteWebViewClient(
                                siteUrl = Uri.parse(site.url),
                                onLoadingChange = { isLoading = it },
                                onHistoryChange = { canGoBack = it },
                                onFailed = { hasFailed = true },
                            )
                        }
                        webView = view
                        val cookieManager = CookieManager.getInstance()
                        cookieManager.removeAllCookies {
                            scope.launch {
                                val cookies = signInCookies()
                                // Closed, or replaced by a retry, in the meantime.
                                if (webView !== view) return@launch
                                cookies.forEach { cookieManager.setCookie(site.url, it) }
                                view.loadUrl(site.url)
                            }
                        }
                        view
                    },
                    onRelease = { view ->
                        webView = null
                        canGoBack = false
                        view.stopLoading()
                        view.clearCache(true)
                        view.destroy()
                        CookieManager.getInstance().run {
                            removeAllCookies(null)
                            flush()
                        }
                    },
                )
                if (isLoading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

/** The server's name for the site, or a generic one. */
@Composable
fun siteTitle(site: ConsoleSite): String = site.name ?: stringResource(R.string.console_site_title_fallback)

private class SiteWebViewClient(
    private val siteUrl: Uri,
    private val onLoadingChange: (Boolean) -> Unit,
    private val onHistoryChange: (canGoBack: Boolean) -> Unit,
    private val onFailed: () -> Unit,
) : WebViewClient() {

    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
        val url = request.url
        if (url.isSitePage()) return false
        // Only for a real tap, so a page can't send the user out of the app by itself.
        if (url.scheme == "https" && request.hasGesture()) {
            runCatching { view.context.startActivity(Intent(Intent.ACTION_VIEW, url)) }
        }
        return true
    }

    override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) = onLoadingChange(true)

    override fun onPageFinished(view: WebView, url: String) = onLoadingChange(false)

    override fun doUpdateVisitedHistory(view: WebView, url: String, isReload: Boolean) = onHistoryChange(view.canGoBack())

    override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
        if (request.isForMainFrame) onFailed()
    }

    /** Server errors only: a 4xx still has a page of the site's own worth showing, such as its login. */
    override fun onReceivedHttpError(view: WebView, request: WebResourceRequest, errorResponse: WebResourceResponse) {
        if (request.isForMainFrame && errorResponse.statusCode >= 500) onFailed()
    }

    /** Same host and port, and at or below the site's own path (`/us/` covers `/us/photos`, not
     * `/used`; `/us/home.html` covers everything beside it). */
    private fun Uri.isSitePage(): Boolean =
        scheme == "https" &&
            host.equals(siteUrl.host, ignoreCase = true) &&
            httpsPort() == siteUrl.httpsPort() &&
            pathSegments.take(sitePath.size) == sitePath

    private val sitePath: List<String> = siteUrl.pathSegments.let { segments ->
        if (segments.lastOrNull()?.contains('.') == true && siteUrl.path?.endsWith('/') == false) segments.dropLast(1) else segments
    }

    private fun Uri.httpsPort(): Int = if (port == -1) 443 else port
}
