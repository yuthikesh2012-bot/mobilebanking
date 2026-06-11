package com.apex.sandbox

import android.annotation.SuppressLint
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.webkit.WebViewAssetLoader
import androidx.webkit.WebViewAssetLoader.AssetsPathHandler
import java.util.concurrent.Executor

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private lateinit var executor: Executor
    private lateinit var biometricPrompt: BiometricPrompt
    private lateinit var promptInfo: BiometricPrompt.PromptInfo

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Setup simple full-screen content programmatically
        webView = WebView(this)
        setContentView(webView)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
            WebView.setWebContentsDebuggingEnabled(true)
        }

        val assetLoader = WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", AssetsPathHandler(this))
            .build()

        // Webview configuration specs
        val settings = webView.settings
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.databaseEnabled = true
        settings.loadWithOverviewMode = true
        settings.useWideViewPort = true
        settings.builtInZoomControls = false
        settings.displayZoomControls = false
        settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
        settings.allowFileAccess = true
        settings.allowContentAccess = true

        // Handle URL links loading inside the WebView itself
        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                return false // load links inside webview
            }

            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): android.webkit.WebResourceResponse? {
                android.util.Log.d("WebViewAssetLoader", "Intercepting: ${request.url}")
                return assetLoader.shouldInterceptRequest(request.url)
            }
        }
        
        webView.webChromeClient = object : WebChromeClient() {
            override fun onConsoleMessage(consoleMessage: android.webkit.ConsoleMessage): Boolean {
                android.util.Log.d("WebViewConsole", "${consoleMessage.message()} -- From line ${consoleMessage.lineNumber()} of ${consoleMessage.sourceId()}")
                return true
            }
        }

        // Inject Native Bridge Object so JS can call native processes
        webView.addJavascriptInterface(AndroidBridge(), "AndroidBridge")

        // Setup Biometric authentication pipeline
        setupBiometricAuthentication()

        // Loads the build output (index.html inside /assets)
        // Note: For local live debugging against your computer, uncomment:
        // webView.loadUrl("http://10.0.2.2:3000") // 10.0.2.2 points to local dev-host machine in Android Emulator
        webView.loadUrl("https://appassets.androidplatform.net/assets/dist/index.html")
    }

    private fun setupBiometricAuthentication() {
        executor = ContextCompat.getMainExecutor(this)
        biometricPrompt = BiometricPrompt(this, executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    triggerVibration(150)
                    runOnUiThread {
                        Toast.makeText(applicationContext, "Authorization Interrupted: $errString", Toast.LENGTH_SHORT).show()
                        webView.evaluateJavascript("javascript:if(window.onAndroidAuthError){ window.onAndroidAuthError('$errString'); }", null)
                    }
                }

                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    triggerVibration(50)
                    runOnUiThread {
                        Toast.makeText(applicationContext, "Hardware attestation clearance granted!", Toast.LENGTH_SHORT).show()
                        // Callback to JS context running within React app
                        webView.evaluateJavascript("javascript:if(window.onAndroidAuthSuccess){ window.onAndroidAuthSuccess(); }", null)
                    }
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    triggerVibration(100)
                    runOnUiThread {
                        Toast.makeText(applicationContext, "Attestation failed. Pin/fingerprint unrecognized.", Toast.LENGTH_SHORT).show()
                        webView.evaluateJavascript("javascript:if(window.onAndroidAuthFailed){ window.onAndroidAuthFailed(); }", null)
                    }
                }
            })

        promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Apex Knox Hardware Attestation")
            .setSubtitle("Confirm dynamic signature to access trusted sandbox accounts")
            .setNegativeButtonText("Use alternative PIN")
            .build()
    }

    private fun triggerVibration(durationMs: Long) {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = getSystemService(VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vibratorManager.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(VIBRATOR_SERVICE) as Vibrator
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(durationMs)
        }
    }

    // JS Bridge containing native routines
    inner class AndroidBridge {
        
        @JavascriptInterface
        fun startBiometricScan() {
            runOnUiThread {
                biometricPrompt.authenticate(promptInfo)
            }
        }

        @JavascriptInterface
        fun makeToast(message: String) {
            runOnUiThread {
                Toast.makeText(this@MainActivity, message, Toast.LENGTH_LONG).show()
            }
        }

        @JavascriptInterface
        fun vibrateDevice(ms: Long) {
            triggerVibration(ms)
        }
    }

    override fun onBackPressed() {
        if (webView.canGoBack()) {
            webView.goBack()
        } else {
            @Suppress("DEPRECATION")
            super.onBackPressed()
        }
    }
}
