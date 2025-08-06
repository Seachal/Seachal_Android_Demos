package com.seachal.seachaltest.webview

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.os.Bundle
import android.view.KeyEvent
import android.view.Menu
import android.view.MenuItem
import android.webkit.*
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.seachal.seachaltest.BuildConfig
import com.seachal.seachaltest.R

/**
 * 极简 WebView 界面
 * 
 * 本活动提供最简洁的网页浏览体验：
 * 1. 保留Android系统状态栏和导航栏
 * 2. 其他所有区域完全用于显示网页内容
 * 3. 无地址栏、无工具栏、无按钮
 * 4. 通过菜单提供必要的操作功能
 * 5. 最大化网页显示区域
 * 6. 专注于内容浏览体验
 * 7. 支持基本的网页导航功能
 * 8. 通过返回键处理网页历史
 * 
 * 特色功能：
 * - 极简界面设计，最大化内容区域
 * - 保留必要的系统UI（状态栏+导航栏）
 * - 菜单方式提供核心功能
 * - 智能返回键处理
 * - 完整的WebView功能支持
 * - 加载进度显示
 * - 网络错误处理
 * - 页面标题显示
 * 
 * @author Seachal
 * @since 2025-01-27
 */
class MinimalWebViewActivity : AppCompatActivity() {
    
    private lateinit var webView: WebView
    private var homeUrl: String = ""
    
    companion object {
        const val EXTRA_URL = "extra_url"
        const val DEFAULT_URL = "https://www.baidu.com"
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_minimal_webview)
        
        // 获取传入的 URL，如果没有则使用默认URL
        homeUrl = intent.getStringExtra(EXTRA_URL) ?: DEFAULT_URL
        
        initViews()
        setupWebView()
        loadUrl(homeUrl)
    }
    

    
    /**
     * 初始化视图
     */
    private fun initViews() {
        webView = findViewById(R.id.webview)
        
        // 设置长按监听器显示菜单
        webView.setOnLongClickListener {
            openOptionsMenu()
            true
        }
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
                
                // 混合内容模式
                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                
                // User Agent 设置
                userAgentString = "$userAgentString MinimalWebView/1.0"
            }
            
            // 设置 WebViewClient
            webViewClient = object : WebViewClient() {
                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    super.onPageStarted(view, url, favicon)
                    showToast("开始加载...")
                }
                
                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    
                    // 更新标题
                    val title = view?.title
                    if (!title.isNullOrEmpty() && title != url) {
                        supportActionBar?.title = title
                        showToast("加载完成")
                    }
                }
                
                override fun onReceivedError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    error: WebResourceError?
                ) {
                    super.onReceivedError(view, request, error)
                    
                    val errorMsg = "加载失败: ${error?.description ?: "网络错误"}"
                    showToast(errorMsg)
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
                    // 在当前 WebView 中加载所有链接
                    return false
                }
            }
            
            // 设置 WebChromeClient
            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    super.onProgressChanged(view, newProgress)
                    // 极简模式：不显示进度信息，保持界面纯净
                }
                
                override fun onReceivedTitle(view: WebView?, title: String?) {
                    super.onReceivedTitle(view, title)
                    // 极简模式：不显示标题，保持界面纯净
                }
                
                override fun onGeolocationPermissionsShowPrompt(
                    origin: String?,
                    callback: GeolocationPermissions.Callback?
                ) {
                    // 自动允许地理位置权限
                    callback?.invoke(origin, true, false)
                }
                
                override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean {
                    android.util.Log.d(
                        "WebConsole",
                        "${consoleMessage?.message()} -- From line ${consoleMessage?.lineNumber()} of ${consoleMessage?.sourceId()}"
                    )
                    return true
                }
                
                override fun onJsAlert(
                    view: WebView?,
                    url: String?,
                    message: String?,
                    result: JsResult?
                ): Boolean {
                    AlertDialog.Builder(this@MinimalWebViewActivity)
                        .setTitle("网页提示")
                        .setMessage(message)
                        .setPositiveButton("确定") { _, _ ->
                            result?.confirm()
                        }
                        .setOnCancelListener {
                            result?.cancel()
                        }
                        .show()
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
    private fun loadUrl(url: String) {
        webView.loadUrl(url)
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
            .setNegativeButton("返回首页") { _, _ ->
                loadUrl(homeUrl)
            }
            .setNeutralButton("取消", null)
            .show()
    }
    
    /**
     * 处理返回键 - 智能网页导航
     */
    override fun onBackPressed() {
        when {
            webView.canGoBack() -> {
                webView.goBack()
                showToast("后退")
            }
            else -> {
                // 询问是否退出
                AlertDialog.Builder(this)
                    .setTitle("退出浏览")
                    .setMessage("确定要退出浏览器吗？")
                    .setPositiveButton("退出") { _, _ ->
                        super.onBackPressed()
                    }
                    .setNegativeButton("取消", null)
                    .show()
            }
        }
    }
    
    /**
     * 处理物理按键 - 用于网页导航和菜单
     */
    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        return when (keyCode) {
            KeyEvent.KEYCODE_VOLUME_UP -> {
                // 音量上键：前进
                if (webView.canGoForward()) {
                    webView.goForward()
                    showToast("前进")
                } else {
                    showToast("无法前进")
                }
                true
            }
            KeyEvent.KEYCODE_VOLUME_DOWN -> {
                // 音量下键：后退
                if (webView.canGoBack()) {
                    webView.goBack()
                    showToast("后退")
                } else {
                    showToast("无法后退")
                }
                true
            }
            KeyEvent.KEYCODE_MENU -> {
                // 菜单键：显示选项菜单
                openOptionsMenu()
                true
            }
            else -> super.onKeyDown(keyCode, event)
        }
    }
    
    /**
     * 处理菜单创建 - 通过长按WebView显示
     */
    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.menu_minimal_webview, menu)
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
            R.id.action_home -> {
                loadUrl(homeUrl)
                showToast("返回首页")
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
            R.id.action_share -> {
                shareCurrentPage()
                true
            }
            R.id.action_copy_url -> {
                copyCurrentUrl()
                true
            }
            R.id.action_open_in_browser -> {
                openInExternalBrowser()
                true
            }
            R.id.action_zoom_in -> {
                webView.zoomIn()
                showToast("放大")
                true
            }
            R.id.action_zoom_out -> {
                webView.zoomOut()
                showToast("缩小")
                true
            }
            R.id.action_view_source -> {
                viewPageSource()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
    
    /**
     * 分享当前页面
     */
    private fun shareCurrentPage() {
        val url = webView.url
        val title = webView.title
        if (!url.isNullOrEmpty()) {
            val shareIntent = android.content.Intent().apply {
                action = android.content.Intent.ACTION_SEND
                type = "text/plain"
                putExtra(android.content.Intent.EXTRA_TEXT, "$title\n$url")
                putExtra(android.content.Intent.EXTRA_SUBJECT, title)
            }
            startActivity(android.content.Intent.createChooser(shareIntent, "分享网页"))
        }
    }
    
    /**
     * 复制当前URL
     */
    private fun copyCurrentUrl() {
        val url = webView.url
        if (!url.isNullOrEmpty()) {
            val clipboard = getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
            val clip = android.content.ClipData.newPlainText("URL", url)
            clipboard.setPrimaryClip(clip)
            showToast("URL已复制到剪贴板")
        }
    }
    
    /**
     * 在外部浏览器中打开
     */
    private fun openInExternalBrowser() {
        val url = webView.url
        if (!url.isNullOrEmpty()) {
            val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url))
            if (intent.resolveActivity(packageManager) != null) {
                startActivity(intent)
            } else {
                showToast("没有找到可用的浏览器")
            }
        }
    }
    
    /**
     * 查看页面源码
     */
    private fun viewPageSource() {
        val url = webView.url
        if (!url.isNullOrEmpty()) {
            val sourceUrl = "view-source:$url"
            
            AlertDialog.Builder(this)
                .setTitle("查看源码")
                .setMessage("在新窗口中查看页面源码？")
                .setPositiveButton("查看") { _, _ ->
                    val intent = android.content.Intent(this, MinimalWebViewActivity::class.java).apply {
                        putExtra(EXTRA_URL, sourceUrl)
                    }
                    startActivity(intent)
                }
                .setNegativeButton("取消", null)
                .show()
        }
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
}