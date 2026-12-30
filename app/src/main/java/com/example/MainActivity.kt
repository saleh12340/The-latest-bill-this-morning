package com.example

import android.graphics.Color
import android.os.Bundle
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import com.example.data.AppDatabase

class MainActivity : ComponentActivity() {
    private var appWebView: WebView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.parseColor("#0E2AA8")),
            navigationBarStyle = SystemBarStyle.light(Color.WHITE, Color.LTGRAY)
        )

        val webView = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            settings.setSupportZoom(false)
            settings.builtInZoomControls = false
            settings.displayZoomControls = false
            addJavascriptInterface(
                LegacyDataBridge(AppDatabase.getInstance(applicationContext)),
                "AlazziNative"
            )
            webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(
                    view: WebView?,
                    request: WebResourceRequest?
                ): WebResourceResponse? {
                    val uri = request?.url ?: return null
                    if (uri.host != "appassets.androidplatform.net") return null
                    val path = uri.path.orEmpty()
                    if (!path.startsWith("/assets/web/")) return null
                    val relativePath = path.removePrefix("/assets/")
                    return try {
                        val mime = when {
                            relativePath.endsWith(".html") -> "text/html"
                            relativePath.endsWith(".css") -> "text/css"
                            relativePath.endsWith(".js") -> "application/javascript"
                            relativePath.endsWith(".webmanifest") -> "application/manifest+json"
                            relativePath.endsWith(".json") -> "application/json"
                            else -> "application/octet-stream"
                        }
                        WebResourceResponse(
                            mime,
                            "UTF-8",
                            assets.open(relativePath)
                        )
                    } catch (_: Exception) {
                        WebResourceResponse("text/plain", "UTF-8", null)
                    }
                }

                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?
                ): Boolean {
                    val uri = request?.url ?: return true
                    return uri.scheme != "https" ||
                        uri.host != "appassets.androidplatform.net" ||
                        !uri.path.orEmpty().startsWith("/assets/web/")
                }
            }
            setBackgroundColor(Color.WHITE)
            loadUrl("https://appassets.androidplatform.net/assets/web/index.html")
        }
        appWebView = webView
        setContentView(webView)
    }

    override fun onDestroy() {
        appWebView?.apply {
            removeJavascriptInterface("AlazziNative")
            stopLoading()
            loadUrl("about:blank")
            destroy()
        }
        appWebView = null
        super.onDestroy()
    }
}