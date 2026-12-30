package com.example

import android.graphics.Color
import android.os.Bundle
import android.webkit.WebResourceRequest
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
            settings.allowFileAccess = true
            settings.allowContentAccess = false
            settings.setSupportZoom(false)
            settings.builtInZoomControls = false
            settings.displayZoomControls = false
            addJavascriptInterface(
                LegacyDataBridge(AppDatabase.getInstance(applicationContext)),
                "AlazziNative"
            )
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?
                ): Boolean {
                    val url = request?.url?.toString().orEmpty()
                    return !url.startsWith("file:///android_asset/web/") &&
                        !url.startsWith("file:///android_res/")
                }
            }
            setBackgroundColor(Color.WHITE)
            loadUrl("file:///android_asset/web/index.html")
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