package com.seachal.seachaltest.webview

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Bitmap
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.MenuItem
import android.view.View
import android.webkit.ConsoleMessage
import android.webkit.JavascriptInterface
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.ProgressBar
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.seachal.seachaltest.R
import java.util.Locale

/**
 * 动态拍照 WebView 容器 Activity
 *
 * 功能特点：
 * 1. 默认支持横竖屏切换
 * 2. 当网页进入拍照页时锁定竖屏，离开后解锁
 * 3. 通过 JavaScript 接口与网页协同控制屏幕方向
 * 4. 支持真实相机取景（基于 WebRTC getUserMedia）
 * 5. 将原生屏幕方向变化回调给网页，实现重力感应 UI
 *
 * @author Seachal
 * @since 2025-01-27
 */
class DynamicCaptureWebViewActivity : AppCompatActivity() {

    companion object {
        private const val TAG = "DynamicCaptureWeb"

        /** Intent 传入的目标 URL */
        const val EXTRA_URL = "extra_url"

        /** 拍照页 URL 关键字（用于兜底判断） */
        const val EXTRA_CAMERA_KEYWORDS = "extra_camera_keywords"

        /** 默认加载的本地演示页面 */
        private const val DEFAULT_URL = "file:///android_asset/camera_capture.html"

        /** WebView JS 接口名称 */
        private const val JS_BRIDGE_NAME = "AndroidCaptureBridge"

        /** 运行时权限请求码 */
        private const val PERMISSION_REQUEST_CODE = 0xCA01
    }

    private val requiredPermissions = arrayOf(
        Manifest.permission.CAMERA,
        Manifest.permission.RECORD_AUDIO,
        Manifest.permission.MODIFY_AUDIO_SETTINGS
    )

    private lateinit var webView: WebView
    private lateinit var progressBar: ProgressBar

    private var pendingPermissionRequest: PermissionRequest? = null
    private var cameraModeActive = false
    private var isOrientationLocked = false
    private var currentLockedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED

    private lateinit var cameraUrlKeywords: List<String>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_dynamic_capture_webview)

        cameraUrlKeywords = buildCameraKeywords()

        setupActionBar()
        initViews()
        setupWebView()

        if (checkPermissions()) {
            loadTargetUrl()
        } else {
            requestPermissions()
        }
    }

    private fun buildCameraKeywords(): List<String> {
        val fromIntent = intent.getStringExtra(EXTRA_CAMERA_KEYWORDS)
        return if (!fromIntent.isNullOrBlank()) {
            fromIntent.split(',')
                .map { keyword -> keyword.trim().toLowerCase(Locale.ROOT) }
                .filter { keyword -> keyword.isNotEmpty() }
        } else {
            listOf("camera_capture", "camera-mode", "capture-page")
        }
    }

    private fun setupActionBar() {
        supportActionBar?.apply {
            title = "动态屏幕方向控制浏览器"
            setDisplayHomeAsUpEnabled(true)
            setDisplayShowHomeEnabled(true)
        }
    }

    private fun initViews() {
        webView = findViewById(R.id.webview_dynamic_capture)
        progressBar = findViewById(R.id.progress_bar_dynamic_capture)
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun setupWebView() {
        WebView.setWebContentsDebuggingEnabled(true)

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            allowFileAccess = true
            allowContentAccess = true
            allowFileAccessFromFileURLs = true
            allowUniversalAccessFromFileURLs = true
            mediaPlaybackRequiresUserGesture = false
            useWideViewPort = true
            loadWithOverviewMode = true
            userAgentString = "$userAgentString DynamicCaptureWebView/1.0"
            builtInZoomControls = false
            displayZoomControls = false
            cacheMode = WebSettings.LOAD_DEFAULT
        }

        webView.addJavascriptInterface(CaptureJsBridge(), JS_BRIDGE_NAME)

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                return false
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                super.onPageStarted(view, url, favicon)
                progressBar.visibility = View.VISIBLE
                url?.let { evaluateUrlForOrientation(it) }
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                progressBar.visibility = View.GONE
                dispatchOrientationToWeb()
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?
            ) {
                super.onReceivedError(view, request, error)
                progressBar.visibility = View.GONE
                Toast.makeText(this@DynamicCaptureWebViewActivity, error?.description ?: "网页加载失败", Toast.LENGTH_SHORT).show()
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                progressBar.progress = newProgress
                if (newProgress >= 100) {
                    progressBar.visibility = View.GONE
                } else if (progressBar.visibility != View.VISIBLE) {
                    progressBar.visibility = View.VISIBLE
                }
            }

            override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean {
                consoleMessage?.let {
                    Log.d(TAG, "WebConsole[${it.lineNumber()}]: ${it.message()}")
                }
                return true
            }

            override fun onPermissionRequest(request: PermissionRequest?) {
                request ?: return
                val resources = request.resources
                val granted = mutableListOf<String>()
                resources.forEach { res ->
                    when (res) {
                        PermissionRequest.RESOURCE_VIDEO_CAPTURE,
                        PermissionRequest.RESOURCE_AUDIO_CAPTURE -> granted.add(res)
                    }
                }

                if (granted.isEmpty()) {
                    request.deny()
                    return
                }

                if (checkPermissions()) {
                    request.grant(granted.toTypedArray())
                } else {
                    pendingPermissionRequest = request
                    requestPermissions()
                }
            }

            override fun onPermissionRequestCanceled(request: PermissionRequest?) {
                super.onPermissionRequestCanceled(request)
                if (pendingPermissionRequest == request) {
                    pendingPermissionRequest = null
                }
            }
        }
    }

    private fun loadTargetUrl() {
        val targetUrl = intent.getStringExtra(EXTRA_URL)?.takeIf { it.isNotBlank() } ?: DEFAULT_URL
        Log.d(TAG, "Loading url: $targetUrl")
        if (targetUrl == DEFAULT_URL) {
            loadCapturePage()
        } else {
            webView.loadUrl(targetUrl)
        }
    }

    private fun loadCapturePage() {
        webView.loadUrl(DEFAULT_URL)
    }

    private fun evaluateUrlForOrientation(url: String) {
        val normalized = url.toLowerCase(Locale.ROOT)
        val hit = cameraUrlKeywords.any { normalized.contains(it) }
        if (hit) {
            lockOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT, reason = "url-match")
            cameraModeActive = true
        } else if (cameraModeActive && isOrientationLocked) {
            unlockOrientation(reason = "leave-camera-url")
            cameraModeActive = false
        }
    }

    private fun checkPermissions(): Boolean {
        return requiredPermissions.all { permission ->
            ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED
        }
    }

    private fun requestPermissions() {
        val shouldShowRationale = requiredPermissions.any { ActivityCompat.shouldShowRequestPermissionRationale(this, it) }
        if (shouldShowRationale) {
            AlertDialog.Builder(this)
                .setTitle("相机权限申请")
                .setMessage("网页拍照功能需要相机和麦克风权限，请授权以保证正常使用。")
                .setPositiveButton("去授权") { _, _ ->
                    ActivityCompat.requestPermissions(this, requiredPermissions, PERMISSION_REQUEST_CODE)
                }
                .setNegativeButton("取消") { _, _ ->
                    Toast.makeText(this, "未授予权限，拍照功能不可用", Toast.LENGTH_LONG).show()
                }
                .show()
        } else {
            ActivityCompat.requestPermissions(this, requiredPermissions, PERMISSION_REQUEST_CODE)
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        if (requestCode == PERMISSION_REQUEST_CODE) {
            val allGranted = grantResults.all { it == PackageManager.PERMISSION_GRANTED }
            if (allGranted) {
                pendingPermissionRequest?.grant(pendingPermissionRequest?.resources)
                pendingPermissionRequest = null
                loadTargetUrl()
            } else {
                Toast.makeText(this, "相机/麦克风权限被拒绝，网页拍照功能将不可用", Toast.LENGTH_LONG).show()
                pendingPermissionRequest?.deny()
                pendingPermissionRequest = null
            }
        }
    }

    private fun lockOrientation(orientation: Int, reason: String = "") {
        if (isOrientationLocked && currentLockedOrientation == orientation) {
            return
        }
        requestedOrientation = orientation
        isOrientationLocked = true
        currentLockedOrientation = orientation
        Log.d(TAG, "Lock orientation -> ${orientationName(orientation)} $reason")
        dispatchOrientationToWeb()
    }

    private fun unlockOrientation(reason: String = "") {
        if (!isOrientationLocked) return
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        isOrientationLocked = false
        currentLockedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        Log.d(TAG, "Unlock orientation $reason")
        dispatchOrientationToWeb()
    }

    private fun orientationName(orientation: Int): String = when (orientation) {
        ActivityInfo.SCREEN_ORIENTATION_PORTRAIT -> "PORTRAIT"
        ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE -> "LANDSCAPE"
        else -> "UNSPECIFIED"
    }

    private fun getCurrentOrientation(): Int {
        return when (resources.configuration.orientation) {
            Configuration.ORIENTATION_PORTRAIT -> 1
            Configuration.ORIENTATION_LANDSCAPE -> 2
            else -> 0
        }
    }

    private fun dispatchOrientationToWeb() {
        if (!::webView.isInitialized) return
        val orientation = getCurrentOrientation()
        val locked = if (isOrientationLocked) "true" else "false"
        val lockedOrientation = when (currentLockedOrientation) {
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT -> 1
            ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE -> 2
            else -> 0
        }

        val script = """
            (function() {
                if (window.AndroidCaptureClient && typeof window.AndroidCaptureClient.onOrientationChanged === 'function') {
                    window.AndroidCaptureClient.onOrientationChanged($orientation, $locked, $lockedOrientation);
                } else if (typeof window.onOrientationChanged === 'function') {
                    window.onOrientationChanged($orientation, $locked);
                }
            })();
        """.trimIndent()

        webView.post {
            webView.evaluateJavascript(script, null)
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        dispatchOrientationToWeb()
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                onBackPressed()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    override fun onBackPressed() {
        if (webView.canGoBack()) {
            webView.goBack()
        } else {
            if (isOrientationLocked) {
                unlockOrientation("back-pressed")
            }
            super.onBackPressed()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        pendingPermissionRequest?.deny()
        pendingPermissionRequest = null
        if (isOrientationLocked) {
            unlockOrientation("activity-destroy")
        }

        try {
            webView.apply {
                stopLoading()
                loadUrl("about:blank")
                clearHistory()
                removeJavascriptInterface(JS_BRIDGE_NAME)
                removeAllViews()
                destroy()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error destroying WebView: ${e.message}")
        }
    }

    /**
     * 提供给网页调用的 JavaScript 接口
     */
    inner class CaptureJsBridge {

        @JavascriptInterface
        fun enterCameraMode() {
            runOnUiThread {
                cameraModeActive = true
                lockOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT, reason = "js-enter-camera")
                Toast.makeText(this@DynamicCaptureWebViewActivity, "已进入拍照模式，屏幕锁定竖屏", Toast.LENGTH_SHORT).show()
            }
        }

        @JavascriptInterface
        fun exitCameraMode() {
            runOnUiThread {
                cameraModeActive = false
                unlockOrientation("js-exit-camera")
                Toast.makeText(this@DynamicCaptureWebViewActivity, "已退出拍照模式，恢复自动旋转", Toast.LENGTH_SHORT).show()
            }
        }

        @JavascriptInterface
        fun notifyPageState(state: String?) {
            val pageState = state?.toLowerCase(Locale.ROOT) ?: return
            runOnUiThread {
                when (pageState) {
                    "camera", "capture", "shoot" -> {
                        cameraModeActive = true
                        lockOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT, reason = "js-page-state")
                    }
                    "result", "review", "list", "default" -> {
                        cameraModeActive = false
                        unlockOrientation("js-page-state")
                    }
                }
            }
        }

        @JavascriptInterface
        fun getCurrentOrientation(): Int = this@DynamicCaptureWebViewActivity.getCurrentOrientation()

        @JavascriptInterface
        fun isOrientationLocked(): Boolean = isOrientationLocked

        @JavascriptInterface
        fun getLockedOrientation(): Int = when (currentLockedOrientation) {
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT -> 1
            ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE -> 2
            else -> 0
        }

        @JavascriptInterface
        fun log(message: String?) {
            Log.d(TAG, "WebLog: ${message.orEmpty()}")
        }

        @JavascriptInterface
        fun showToast(message: String?) {
            runOnUiThread {
                Toast.makeText(this@DynamicCaptureWebViewActivity, message.orEmpty(), Toast.LENGTH_SHORT).show()
            }
        }
    }
}

