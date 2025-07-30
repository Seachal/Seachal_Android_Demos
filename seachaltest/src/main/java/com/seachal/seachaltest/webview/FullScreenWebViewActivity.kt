package com.seachal.seachaltest.webview

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.os.Bundle
import android.view.*
import android.webkit.*
import android.widget.ProgressBar
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.seachal.seachaltest.BuildConfig
import com.seachal.seachaltest.R

/**
 * 全屏 WebView 界面
 * 
 * 本活动提供沉浸式的网页浏览体验：
 * 1. 全屏显示网页内容
 * 2. 自动隐藏状态栏和导航栏
 * 3. 加载进度提示
 * 4. 网络错误处理
 * 5. 返回键控制网页后退
 * 6. 长按菜单功能
 * 7. 网页缩放支持
 * 8. JavaScript 支持
 * 
 * 特色功能：
 * - 沉浸式全屏体验
 * - 智能加载进度显示
 * - 网络状态监测
 * - 安全设置优化
 * - 手势导航支持
 * - 页面标题动态更新
 * - 错误页面友好提示
 * 
 * @author Seachal
 * @since 2025-01-27
 */
class FullScreenWebViewActivity : AppCompatActivity(), View.OnLongClickListener {
    
    private lateinit var webView: WebView
    private lateinit var progressBar: ProgressBar
    
    private var originalUrl: String = ""
    private var canGoBack = false
    
    companion object {
        const val EXTRA_URL = "extra_url"
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // 设置全屏模式
        setupFullScreenMode()
        
        setContentView(R.layout.activity_full_screen_webview)
        
        // 获取传入的 URL
        originalUrl = intent.getStringExtra(EXTRA_URL) ?: ""
        if (originalUrl.isEmpty()) {
            showToast("未获取到有效的网址")
            finish()
            return
        }
        
        initViews()
        setupWebView()
        loadUrl()
    }
    
    /**
     * 设置全屏模式
     */
    private fun setupFullScreenMode() {
        // 隐藏状态栏和导航栏
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
            or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            or View.SYSTEM_UI_FLAG_FULLSCREEN
            or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
        )
        
        // 隐藏标题栏
        supportActionBar?.hide()
        
        // 设置窗口标志
        window.setFlags(
            WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
            WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED
        )
    }
    
    /**
     * 初始化视图
     */
    private fun initViews() {
        webView = findViewById(R.id.webview)
        progressBar = findViewById(R.id.progress_bar)
        
        // 设置长按监听器
        webView.setOnLongClickListener(this)
    }
    
    /**
     * 配置 WebView 设置
     */
    @SuppressLint("SetJavaScriptEnabled")
    private fun setupWebView() {
        webView.apply {
            // WebView 基础设置
            settings.apply {
                // 启用 JavaScript
                javaScriptEnabled = true
                
                // 启用缩放
                setSupportZoom(true)
                builtInZoomControls = true
                displayZoomControls = false // 隐藏缩放控制按钮
                
                // 启用本地存储
                domStorageEnabled = true
                databaseEnabled = true
                
                // 缓存设置
                cacheMode = WebSettings.LOAD_DEFAULT
                
                // 自适应屏幕
                useWideViewPort = true
                loadWithOverviewMode = true
                
                // 支持多窗口
                setSupportMultipleWindows(false)
                
                // 启用地理位置
                setGeolocationEnabled(true)
                
                // 字体缩放
                textZoom = 100
                
                // 混合内容模式（允许 HTTPS 页面加载 HTTP 资源）
                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                
                // User Agent 设置
                userAgentString = "$userAgentString FullScreenWebView/1.0"
            }
            
            // 设置 WebViewClient
            webViewClient = object : WebViewClient() {
                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    super.onPageStarted(view, url, favicon)
                    progressBar.visibility = View.VISIBLE
                    showToast("开始加载: ${url ?: "未知地址"}")
                }
                
                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    progressBar.visibility = View.GONE
                    canGoBack = view?.canGoBack() ?: false
                    
                    // 更新标题
                    val title = view?.title
                    if (!title.isNullOrEmpty() && title != url) {
                        // 可以在这里设置标题，但在全屏模式下通常不显示
                        showToast("加载完成: $title")
                    }
                }
                
                override fun onReceivedError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    error: WebResourceError?
                ) {
                    super.onReceivedError(view, request, error)
                    progressBar.visibility = View.GONE
                    
                    val errorMsg = "加载失败: ${error?.description ?: "网络错误"}"
                    showToast(errorMsg)
                    
                    // 显示错误页面选项
                    showErrorDialog(errorMsg)
                }
                
                override fun onReceivedHttpError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    errorResponse: WebResourceResponse?
                ) {
                    super.onReceivedHttpError(view, request, errorResponse)
                    val statusCode = errorResponse?.statusCode ?: 0
                    if (statusCode >= 400) {
                        showToast("HTTP 错误: $statusCode")
                    }
                }
                
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?
                ): Boolean {
                    // 允许在当前 WebView 中加载所有链接
                    return false
                }
            }
            
            // 设置 WebChromeClient
            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    super.onProgressChanged(view, newProgress)
                    progressBar.progress = newProgress
                    
                    if (newProgress >= 100) {
                        progressBar.visibility = View.GONE
                    } else {
                        progressBar.visibility = View.VISIBLE
                    }
                }
                
                override fun onReceivedTitle(view: WebView?, title: String?) {
                    super.onReceivedTitle(view, title)
                    // 在全屏模式下，标题通常不显示，但可以记录日志
                    android.util.Log.d("FullScreenWebView", "页面标题: $title")
                }
                
                override fun onGeolocationPermissionsShowPrompt(
                    origin: String?,
                    callback: GeolocationPermissions.Callback?
                ) {
                    // 自动允许地理位置权限（实际项目中应该询问用户）
                    callback?.invoke(origin, true, false)
                }
                
                override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean {
                    android.util.Log.d(
                        "WebConsole",
                        "${consoleMessage?.message()} -- From line ${consoleMessage?.lineNumber()} of ${consoleMessage?.sourceId()}"
                    )
                    return true
                }
            }
            
            // 启用调试模式（仅在调试版本中）
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.KITKAT) {
                WebView.setWebContentsDebuggingEnabled(BuildConfig.DEBUG)
            }
        }
    }
    
    /**
     * 加载 URL
     */
    private fun loadUrl() {
        showToast("正在加载: $originalUrl")
        webView.loadUrl(originalUrl)
    }
    
    /**
     * 显示错误对话框
     */
    private fun showErrorDialog(errorMsg: String) {
        AlertDialog.Builder(this)
            .setTitle("加载失败")
            .setMessage("$errorMsg\n\n您想要:")
            .setPositiveButton("重新加载") { _, _ ->
                webView.reload()
            }
            .setNegativeButton("返回") { _, _ ->
                finish()
            }
            .setNeutralButton("加载首页") { _, _ ->
                webView.loadUrl(originalUrl)
            }
            .setCancelable(false)
            .show()
    }
    
    /**
     * 处理返回键
     */
    override fun onBackPressed() {
        when {
            webView.canGoBack() -> {
                webView.goBack()
                showToast("返回上一页")
            }
            else -> {
                // 显示退出确认对话框
                AlertDialog.Builder(this)
                    .setTitle("退出浏览")
                    .setMessage("确定要退出全屏浏览模式吗？")
                    .setPositiveButton("确定") { _, _ ->
                        super.onBackPressed()
                    }
                    .setNegativeButton("取消", null)
                    .show()
            }
        }
    }
    
    /**
     * 处理菜单创建
     */
    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.menu_fullscreen_webview, menu)
        return true
    }
    
    /**
     * 处理菜单项选择
     */
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_refresh -> {
                webView.reload()
                showToast("刷新页面")
                true
            }
            R.id.action_forward -> {
                if (webView.canGoForward()) {
                    webView.goForward()
                    showToast("前进")
                } else {
                    showToast("无法前进")
                }
                true
            }
            R.id.action_home -> {
                webView.loadUrl(originalUrl)
                showToast("返回首页")
                true
            }
            R.id.action_exit -> {
                finish()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
    
    /**
     * 长按显示菜单
     */
    override fun onLongClick(v: View?): Boolean {
        openOptionsMenu()
        return true
    }
    
    /**
     * 显示提示信息
     */
    private fun showToast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
    
    override fun onPause() {
        super.onPause()
        webView.onPause()
    }
    
    override fun onResume() {
        super.onResume()
        webView.onResume()
    }
    
    override fun onDestroy() {
        super.onDestroy()
        webView.destroy()
    }
    
    /**
     * 处理系统 UI 可见性变化
     */
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            // 重新进入全屏模式
            setupFullScreenMode()
        }
    }
}