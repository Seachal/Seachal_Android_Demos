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
     * 设置标题栏
     */
    private fun setupActionBar() {
        supportActionBar?.apply {
            title = "动态屏幕方向控制浏览器"
            setDisplayHomeAsUpEnabled(true)
            setDisplayShowHomeEnabled(true)
        }
    }
    
    /**
     * 初始化视图
     */
    private fun initViews() {
        webView = findViewById(R.id.webview)
        progressBar = findViewById(R.id.progress_bar)
    }
    
    /**
     * 设置 WebView 配置
     */
    @SuppressLint("SetJavaScriptEnabled")
    @Suppress("DEPRECATION")
    private fun setupWebView() {
        webView.settings.apply {
            // 基础设置
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            
            // 缓存设置
            cacheMode = WebSettings.LOAD_DEFAULT
            
            // 文件访问权限
            allowFileAccess = true
            allowContentAccess = true
            allowFileAccessFromFileURLs = true
            allowUniversalAccessFromFileURLs = true
            
            // 媒体权限（相机、麦克风）
            mediaPlaybackRequiresUserGesture = false
            
            // 显示设置
            useWideViewPort = true
            loadWithOverviewMode = true
            setSupportZoom(true)
            builtInZoomControls = true
            displayZoomControls = false
            
            // 用户代理
            userAgentString = "$userAgentString DynamicOrientationWebView/1.0"
        }
        
        // 添加 JavaScript 接口
        webView.addJavascriptInterface(WebViewJavaScriptInterface(), "AndroidInterface")
        
        // 设置 WebViewClient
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
        
        // 设置 WebChromeClient（处理权限请求）
        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                super.onProgressChanged(view, newProgress)
                progressBar.progress = newProgress
            }
            
            override fun onPermissionRequest(request: PermissionRequest?) {
                Log.d(TAG, "Permission request: ${request?.resources?.joinToString()}")
                
                // 自动授权相机和麦克风权限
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
     * JavaScript 接口类
     * 提供网页与原生应用的通信接口
     */
    inner class WebViewJavaScriptInterface {
        
        /**
         * 锁定屏幕为竖屏方向
         * 用于拍照功能，确保拍照界面始终为竖屏显示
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
         * 锁定屏幕为横屏方向
         * 备用接口，如果需要锁定横屏时使用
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
         * 解锁屏幕方向
         * 恢复自动横竖屏切换功能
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
         * 获取当前屏幕方向
         * @return 返回当前方向：1-竖屏，2-横屏，0-未指定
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
         * 获取屏幕方向锁定状态
         * @return true-已锁定，false-未锁定
         */
        @JavascriptInterface
        fun isOrientationLocked(): Boolean {
            return isOrientationLocked
        }
        
        /**
         * 获取当前锁定的方向
         * @return 锁定的方向：1-竖屏，2-横屏，0-未锁定
         */
        @JavascriptInterface
        fun getLockedOrientation(): Int {
            return currentLockedOrientation
        }
        
        /**
         * 日志输出接口
         * 方便网页端调试
         */
        @JavascriptInterface
        fun log(message: String) {
            Log.d("WebView-JS", message)
        }
        
        /**
         * 显示 Toast 消息
         * 方便网页端显示提示信息
         */
        @JavascriptInterface
        fun showToast(message: String) {
            runOnUiThread {
                android.widget.Toast.makeText(this@DynamicOrientationWebViewActivity, message, android.widget.Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    /**
     * 处理返回键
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
     * 处理菜单项点击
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
     * Activity 销毁时的清理工作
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
     * 屏幕方向改变时的回调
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
     * 获取当前屏幕方向
     */
    private fun getCurrentOrientation(): Int {
        return when (resources.configuration.orientation) {
            android.content.res.Configuration.ORIENTATION_PORTRAIT -> ORIENTATION_PORTRAIT
            android.content.res.Configuration.ORIENTATION_LANDSCAPE -> ORIENTATION_LANDSCAPE
            else -> ORIENTATION_UNSPECIFIED
        }
    }
}
