package com.seachal.seachaltest.webview

import android.annotation.SuppressLint
import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.MenuItem
import android.view.View
import android.webkit.*
import android.widget.ProgressBar
import androidx.appcompat.app.AppCompatActivity
import com.seachal.seachaltest.R

/**
 * sca: 这自测功能有问题，请查看：DynamicCaptureWebViewActivity
 *
 *
 * 动态屏幕方向控制的 WebView 容器 Activity
 *
 * 功能特点：
 * 1. 默认支持横竖屏自动切换
 * 2. 网页可通过 JavaScript 接口动态锁定/解锁屏幕方向
 * 3. 专为拍照功能设计：拍照时锁定竖屏，拍照完成后恢复自动切换
 * 4. 支持重力感应，拍照框和文案可根据设备方向调整
 * 5. 完整的 WebView 功能支持（进度条、错误处理、导航等）
 *
 * JavaScript 接口说明：
 * - window.AndroidInterface.lockPortraitOrientation() - 锁定竖屏
 * - window.AndroidInterface.unlockOrientation() - 解锁屏幕方向（恢复自动切换）
 * - window.AndroidInterface.getCurrentOrientation() - 获取当前屏幕方向
 *
 * 使用场景：
 * - 网页中的拍照功能需要固定竖屏显示
 * - 拍照界面的拍照框和提示文案需要支持重力感应
 * - 其他页面需要支持横竖屏自动切换
 *
 * @author Seachal
 * @since 2025-01-27
 */
class DynamicOrientationWebViewActivity : AppCompatActivity() {

    companion object {
        private const val TAG = "DynamicOrientationWeb"

        // 屏幕方向常量
        const val ORIENTATION_PORTRAIT = 1
        const val ORIENTATION_LANDSCAPE = 2
        const val ORIENTATION_UNSPECIFIED = 0
    }

    private lateinit var webView: WebView
    private lateinit var progressBar: ProgressBar

    // 当前屏幕方向锁定状态
    private var isOrientationLocked = false
    private var currentLockedOrientation = ORIENTATION_UNSPECIFIED

    /**
     * 生命周期入口。负责初始化 UI、配置 WebView，并加载默认测试页面。
     * 注意：此示例仍引用旧的 camera_demo.html，仅用于展示早期逻辑。
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_dynamic_orientation_webview)

        setupActionBar()
        initViews()
        setupWebView()

        // 从 Intent 中获取要加载的 URL，如果没有则加载默认测试页面
        val url = intent.getStringExtra("url") ?: "file:///android_asset/camera_demo.html"
        webView.loadUrl(url)

        Log.d(TAG, "Activity created, loading URL: $url")
    }

    /**
     * 配置 ActionBar：显示标题与返回按钮。
     * 在无 ActionBar 的主题下调用前需确保主题支持。
     */
    private fun setupActionBar() {
        supportActionBar?.apply {
            title = "动态屏幕方向控制浏览器"
            setDisplayHomeAsUpEnabled(true)
            setDisplayShowHomeEnabled(true)
        }
    }

    /**
     * 通过 findViewById 初始化 WebView 及进度条控件。
     * 此方法应在 setContentView 之后调用。
     */
    private fun initViews() {
        webView = findViewById(R.id.webview)
        progressBar = findViewById(R.id.progress_bar)
    }

    /**
     * 配置 WebView 参数：启用 JS、DOM 存储、跨域访问、媒体权限等。
     * 同时设置 WebViewClient 与 WebChromeClient 以处理加载流程和权限请求。
     */
    @SuppressLint("SetJavaScriptEnabled")
    @Suppress("DEPRECATION")
    private fun setupWebView() {
        webView.settings.apply {
            // 基础设置：启用 JavaScript 以及 DOM 存储，保证 H5 页面可正常运行。
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true

            // 缓存设置：使用默认缓存策略，兼容在线及离线场景。
            cacheMode = WebSettings.LOAD_DEFAULT

            // 文件访问权限：允许加载本地文件、跨域资源（用于演示）。
            allowFileAccess = true
            allowContentAccess = true
            allowFileAccessFromFileURLs = true
            allowUniversalAccessFromFileURLs = true

            // 媒体权限：允许自动播放音视频，适配拍照/录音场景。
            mediaPlaybackRequiresUserGesture = false

            // 显示设置：宽视口 + 概览模式，开启缩放但隐藏缩放控件。
            useWideViewPort = true
            loadWithOverviewMode = true
            setSupportZoom(true)
            builtInZoomControls = true
            displayZoomControls = false

            // 自定义 UA，方便日志排查。
            userAgentString = "$userAgentString DynamicOrientationWebView/1.0"
        }

        // 暴露 JavaScript 接口，供页面锁定/解锁屏幕方向。
        webView.addJavascriptInterface(WebViewJavaScriptInterface(), "AndroidInterface")

        // WebViewClient：处理加载进度与错误回调。
        webView.webViewClient = object : WebViewClient() {
            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                super.onPageStarted(view, url, favicon)
                progressBar.visibility = View.VISIBLE
                Log.d(TAG, "Page started loading: $url")
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                progressBar.visibility = View.GONE
                Log.d(TAG, "Page finished loading: $url")
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?
            ) {
                super.onReceivedError(view, request, error)
                progressBar.visibility = View.GONE
                Log.e(TAG, "WebView error: ${error?.description}")
            }
        }

        // WebChromeClient：处理加载进度显示及媒体权限请求。
        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                super.onProgressChanged(view, newProgress)
                progressBar.progress = newProgress
            }

            override fun onPermissionRequest(request: PermissionRequest?) {
                Log.d(TAG, "Permission request: ${request?.resources?.joinToString()}")

                // 自动授权相机和麦克风权限，仅用于 Demo。正式环境需要结合系统权限弹窗判定。
                request?.let { permissionRequest ->
                    val requestedResources = permissionRequest.resources
                    val supportedResources = mutableListOf<String>()

                    requestedResources.forEach { resource ->
                        when (resource) {
                            PermissionRequest.RESOURCE_VIDEO_CAPTURE,
                            PermissionRequest.RESOURCE_AUDIO_CAPTURE -> {
                                supportedResources.add(resource)
                            }
                        }
                    }

                    if (supportedResources.isNotEmpty()) {
                        permissionRequest.grant(supportedResources.toTypedArray())
                        Log.d(TAG, "Granted permissions: ${supportedResources.joinToString()}")
                    } else {
                        permissionRequest.deny()
                        Log.d(TAG, "No supported permissions to grant")
                    }
                }
            }
        }
    }

    /**
     * JavaScript 接口类，提供给 H5 调用。
     * 包含锁屏、解锁、获取屏幕状态、日志输出等方法。
     */
    inner class WebViewJavaScriptInterface {

        /**
         * 锁定屏幕为竖屏方向。
         * 网页在进入拍照模式时调用该方法，确保页面保持竖屏呈现。
         */
        @JavascriptInterface
        fun lockPortraitOrientation() {
            runOnUiThread {
                requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                isOrientationLocked = true
                currentLockedOrientation = ORIENTATION_PORTRAIT
                Log.d(TAG, "Screen orientation locked to PORTRAIT")
            }
        }

        /**
         * 锁定屏幕为横屏方向。
         * 虽然默认拍照以竖屏为主，但保留横屏接口便于扩展或调试。
         */
        @JavascriptInterface
        fun lockLandscapeOrientation() {
            runOnUiThread {
                requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                isOrientationLocked = true
                currentLockedOrientation = ORIENTATION_LANDSCAPE
                Log.d(TAG, "Screen orientation locked to LANDSCAPE")
            }
        }

        /**
         * 解锁屏幕方向，恢复系统自动旋转。
         * 通常在完成拍照或离开拍照页时调用。
         */
        @JavascriptInterface
        fun unlockOrientation() {
            runOnUiThread {
                requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                isOrientationLocked = false
                currentLockedOrientation = ORIENTATION_UNSPECIFIED
                Log.d(TAG, "Screen orientation unlocked")
            }
        }

        /**
         * 获取当前系统方向（非锁定状态下的真实方向）。
         */
        @JavascriptInterface
        fun getCurrentOrientation(): Int {
            return when (resources.configuration.orientation) {
                android.content.res.Configuration.ORIENTATION_PORTRAIT -> ORIENTATION_PORTRAIT
                android.content.res.Configuration.ORIENTATION_LANDSCAPE -> ORIENTATION_LANDSCAPE
                else -> ORIENTATION_UNSPECIFIED
            }
        }

        /**
         * 判断当前是否处于锁屏状态。
         */
        @JavascriptInterface
        fun isOrientationLocked(): Boolean {
            return isOrientationLocked
        }

        /**
         * 获取锁定方向：1=竖屏，2=横屏，0=未锁定。
         */
        @JavascriptInterface
        fun getLockedOrientation(): Int {
            return currentLockedOrientation
        }

        /**
         * 输出日志，方便 H5 调试信息同步到 Logcat。
         */
        @JavascriptInterface
        fun log(message: String) {
            Log.d("WebView-JS", message)
        }

        /**
         * 显示 Toast 提示，示例中用于快速反馈操作结果。
         */
        @JavascriptInterface
        fun showToast(message: String) {
            runOnUiThread {
                android.widget.Toast.makeText(this@DynamicOrientationWebViewActivity, message, android.widget.Toast.LENGTH_SHORT).show()
            }
        }
    }

    /**
     * 处理物理返回键。
     * - 若 WebView 可以后退，则优先后退网页历史
     * - 否则在退出前解锁屏幕，避免残留锁定状态
     */
    override fun onBackPressed() {
        if (webView.canGoBack()) {
            webView.goBack()
        } else {
            // 如果屏幕方向被锁定，在退出前解锁
            if (isOrientationLocked) {
                requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                Log.d(TAG, "Unlocking orientation before exit")
            }
            super.onBackPressed()
        }
    }

    /**
     * 处理 ActionBar 返回按钮点击事件
     */
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                onBackPressed()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    /**
     * Activity 销毁时释放 WebView 资源、解除屏幕锁定。
     * 注意：WebView 的 destroy 必须在 try-catch 中处理，避免崩溃。
     */
    override fun onDestroy() {
        super.onDestroy()

        // 清理 WebView
        try {
            webView.apply {
                stopLoading()
                loadUrl("about:blank")
                clearHistory()
                removeJavascriptInterface("AndroidInterface")
                removeAllViews()
                destroy()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error destroying WebView: ${e.message}")
        }

        // 如果屏幕方向被锁定，在销毁前解锁
        if (isOrientationLocked) {
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            Log.d(TAG, "Unlocking orientation on destroy")
        }

        Log.d(TAG, "Activity destroyed")
    }

    /**
     * 系统方向变化回调。
     * 这里仅将事件透传给 H5，方便前端更新 UI（取景框、提示文案等）。
     */
    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)

        val orientation = when (newConfig.orientation) {
            android.content.res.Configuration.ORIENTATION_PORTRAIT -> "Portrait"
            android.content.res.Configuration.ORIENTATION_LANDSCAPE -> "Landscape"
            else -> "Unknown"
        }

        Log.d(TAG, "Configuration changed to: $orientation")

        // 通知网页屏幕方向已改变
        webView.evaluateJavascript(
            "if (typeof window.onOrientationChanged === 'function') { window.onOrientationChanged(${getCurrentOrientation()}); }",
            null
        )
    }

    /**
     * 读取当前系统方向（竖屏/横屏），提供给 JS 回调使用。
     */
    private fun getCurrentOrientation(): Int {
        return when (resources.configuration.orientation) {
            android.content.res.Configuration.ORIENTATION_PORTRAIT -> ORIENTATION_PORTRAIT
            android.content.res.Configuration.ORIENTATION_LANDSCAPE -> ORIENTATION_LANDSCAPE
            else -> ORIENTATION_UNSPECIFIED
        }
    }
}
