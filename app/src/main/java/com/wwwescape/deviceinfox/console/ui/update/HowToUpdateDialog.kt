package com.wwwescape.deviceinfox.console.ui.update

import android.content.Intent
import android.net.Uri
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.wwwescape.deviceinfox.R

private const val HOW_TO_URL = "https://www.ericppereira.co.in/apps/device-info-x/how-to-install-or-update.html"

/** The install/update steps per phone brand, a page on the developer's own site, shown inside the
 * app. The page needs no JavaScript, so it stays off, and nothing but that page loads here: any
 * other link opens in the browser.
 *
 * Both the arrow and the system back button close it. Jumping to a brand from the page's table of
 * contents isn't treated as a step to go back through. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HowToUpdateDialog(onDismiss: () -> Unit) {
    var isLoading by remember { mutableStateOf(true) }
    var hasFailed by remember { mutableStateOf(false) }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(stringResource(R.string.console_update_popup_how_to_action)) },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back))
                        }
                    },
                )
            },
        ) { innerPadding ->
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                if (hasFailed) {
                    Column(
                        modifier = Modifier.align(Alignment.Center).padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Text(stringResource(R.string.console_error_network), textAlign = TextAlign.Center)
                        // Leaving the error state recreates the WebView, which loads the page again.
                        Button(onClick = { isLoading = true; hasFailed = false }) {
                            Text(stringResource(R.string.console_update_how_to_retry_action))
                        }
                    }
                } else {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { context ->
                            WebView(context).apply {
                                settings.allowFileAccess = false
                                settings.allowContentAccess = false
                                webViewClient = HowToWebViewClient(
                                    onLoaded = { isLoading = false },
                                    onFailed = { hasFailed = true },
                                )
                                loadUrl(HOW_TO_URL)
                            }
                        },
                        onRelease = { it.destroy() },
                    )
                    if (isLoading) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}

private class HowToWebViewClient(private val onLoaded: () -> Unit, private val onFailed: () -> Unit) : WebViewClient() {

    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
        val url = request.url
        if (url.buildUpon().fragment(null).build() == Uri.parse(HOW_TO_URL)) return false
        if (url.scheme == "https") {
            runCatching { view.context.startActivity(Intent(Intent.ACTION_VIEW, url)) }
        }
        return true
    }

    override fun onPageFinished(view: WebView, url: String) = onLoaded()

    override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
        if (request.isForMainFrame) onFailed()
    }

    override fun onReceivedHttpError(view: WebView, request: WebResourceRequest, errorResponse: WebResourceResponse) {
        if (request.isForMainFrame) onFailed()
    }
}
