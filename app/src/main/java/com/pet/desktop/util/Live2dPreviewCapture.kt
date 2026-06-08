package com.pet.desktop.util

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import android.util.Log
import android.view.ViewGroup
import android.webkit.ConsoleMessage
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import kotlin.coroutines.resume

object Live2dPreviewCapture {

    private const val TAG = "Live2DPreview"
    private const val PREVIEW_FILE = "pio_preview.png"
    @Volatile private var capturing = false

    fun getCachedPreview(context: Context): Bitmap? {
        val file = File(context.cacheDir, PREVIEW_FILE)
        if (!file.exists()) return null
        return try { BitmapFactory.decodeFile(file.absolutePath) } catch (_: Exception) { null }
    }

    @SuppressLint("SetJavaScriptEnabled")
    suspend fun captureInto(container: ViewGroup): Bitmap? {
        val context = container.context
        val cached = getCachedPreview(context)
        if (cached != null) return cached

        if (capturing) { Log.w(TAG, "Already capturing"); return null }
        capturing = true
        Log.w(TAG, "Starting capture into container")

        return withTimeoutOrNull(15000L) {
            withContext(Dispatchers.Main) {
                suspendCancellableCoroutine { cont ->
                    var resumed = false

                    val wv = WebView(context).apply {
                        layoutParams = ViewGroup.LayoutParams(300, 300)
                        alpha = 0.01f
                    }

                    val bridge = object {
                        @JavascriptInterface
                        fun onFrame(dataUrl: String) {
                            Log.w(TAG, "onFrame called, dataUrl length=${dataUrl.length}")
                            if (resumed) return
                            resumed = true
                            var bmp: Bitmap? = null
                            try {
                                if (dataUrl.contains("base64,")) {
                                    val base64 = dataUrl.substringAfter("base64,")
                                    val bytes = Base64.decode(base64, Base64.DEFAULT)
                                    bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                                    if (bmp != null) {
                                        val file = File(context.cacheDir, PREVIEW_FILE)
                                        file.outputStream().use {
                                            bmp.compress(Bitmap.CompressFormat.PNG, 100, it)
                                        }
                                        Log.w(TAG, "Preview saved: ${file.length()} bytes")
                                    } else {
                                        Log.w(TAG, "BitmapFactory returned null")
                                    }
                                } else {
                                    Log.w(TAG, "No base64 in dataUrl")
                                }
                            } catch (e: Exception) {
                                Log.w(TAG, "Decode failed: ${e.message}")
                            }
                            capturing = false
                            cont.resume(bmp)
                            wv.post {
                                container.removeView(wv)
                                wv.loadUrl("about:blank")
                                wv.destroy()
                            }
                        }
                    }

                    wv.settings.javaScriptEnabled = true
                    wv.settings.domStorageEnabled = true
                    wv.settings.allowFileAccess = true
                    @Suppress("DEPRECATION")
                    wv.settings.allowFileAccessFromFileURLs = true
                    @Suppress("DEPRECATION")
                    wv.settings.allowUniversalAccessFromFileURLs = true
                    wv.settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                    wv.setBackgroundColor(0x00000000)
                    wv.addJavascriptInterface(bridge, "AndroidBridge")

                    wv.webChromeClient = object : WebChromeClient() {
                        override fun onConsoleMessage(msg: ConsoleMessage): Boolean {
                            Log.w(TAG, "JS: ${msg.message()}")
                            return true
                        }
                    }

                    fun tryCapture(attempt: Int) {
                        if (resumed || attempt > 15) return
                        wv.evaluateJavascript("try{isModelReady()}catch(e){false}") { result ->
                            Log.w(TAG, "Poll #$attempt ready=$result")
                            if (result == "true") {
                                wv.postDelayed({
                                    Log.w(TAG, "Calling captureFrame...")
                                    wv.evaluateJavascript(
                                        "try{AndroidBridge.onFrame(captureFrame())}catch(e){AndroidBridge.onFrame('error:'+e.message)}",
                                        null
                                    )
                                }, 1500)
                            } else {
                                wv.postDelayed({ tryCapture(attempt + 1) }, 500)
                            }
                        }
                    }

                    wv.webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            Log.w(TAG, "Page loaded: $url")
                            wv.postDelayed({ tryCapture(0) }, 1000)
                        }
                    }

                    container.addView(wv)
                    wv.loadUrl("file:///android_asset/live2d_web/index.html")

                    cont.invokeOnCancellation {
                        capturing = false
                        if (!resumed) {
                            resumed = true
                            wv.post {
                                container.removeView(wv)
                                wv.loadUrl("about:blank")
                                wv.destroy()
                            }
                        }
                    }
                }
            }
        }
    }

    fun clearCache(context: Context) {
        File(context.cacheDir, PREVIEW_FILE).delete()
    }
}
