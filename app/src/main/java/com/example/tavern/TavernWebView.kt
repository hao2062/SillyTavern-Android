package com.example.tavern

import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import org.json.JSONTokener

@SuppressLint("SetJavaScriptEnabled")
class TavernWebView(
    context: Context,
    onLoadError: () -> Unit,
    openFiles: (WebChromeClient.FileChooserParams, ValueCallback<Array<Uri>>) -> Boolean,
) : WebView(context) {
    private val replyScript = context.assets.open("read_latest_reply.js")
        .bufferedReader().use { it.readText() }

    init {
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.allowFileAccess = false

        webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                return request.isForMainFrame && !isTavern(request.url)
            }

            override fun onReceivedError(
                view: WebView,
                request: WebResourceRequest,
                error: WebResourceError,
            ) {
                if (request.isForMainFrame) onLoadError()
            }

            override fun onReceivedHttpError(
                view: WebView,
                request: WebResourceRequest,
                response: WebResourceResponse,
            ) {
                if (request.isForMainFrame && response.statusCode >= 500) onLoadError()
            }
        }

        webChromeClient = object : WebChromeClient() {
            override fun onShowFileChooser(
                webView: WebView,
                filePathCallback: ValueCallback<Array<Uri>>,
                fileChooserParams: FileChooserParams,
            ): Boolean = openFiles(fileChooserParams, filePathCallback)
        }
    }

    fun openTavern() = loadUrl(ADDRESS)

    fun readLatestReply(callback: (String?) -> Unit) {
        if (url?.let { isTavern(Uri.parse(it)) } != true) {
            callback(null)
            return
        }
        evaluateJavascript(replyScript) { result ->
            callback(result?.let { JSONTokener(it).nextValue() as? String })
        }
    }

    private fun isTavern(uri: Uri): Boolean =
        uri.scheme == "http" && uri.host == "127.0.0.1" && uri.port == 8000

    companion object {
        private const val ADDRESS = "http://127.0.0.1:8000/"
    }
}
