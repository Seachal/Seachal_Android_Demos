package com.seachal.seachaltest.webview

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.os.Bundle
import android.view.*
import android.webkit.*
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.seachal.seachaltest.BuildConfig
import com.seachal.seachaltest.R

/**
 * 标准 WebView 界面
 * 
 * 本活动提供标准的网页浏览体验：
 * 1. 保留系统状态栏和导航栏
 * 2. 使用标准的 AppBar 显示标题
 * 3. 提供工具栏按钮进行网页操作
 * 4. 支持地址栏显示和编辑
 * 5. 完整的网页功能支持
 * 6. 友好的加载进度提示
 * 7. 标准的返回和菜单操作
 * 8. 网络错误处理
 * 
 * 特色功能：
 * - 标准界面布局设计
 * - 地址栏实时更新
 * - 工具栏快捷操作
 * - 加载进度显示
 * - 网页标题动态更新
 * - 完整的导航控制
 * - 分享和书签功能
 * - 网页搜索支持
 * 
 * @author Seachal
 * @since 2025-01-27
 */
class StandardWebViewActivity : AppCompatActivity() {
    
    private lateinit var webView: WebView
    private lateinit var progressBar: ProgressBar
    private lateinit var etUrl: EditText
    private lateinit var btnGo: Button
    private lateinit var btnBack: ImageButton
    private lateinit var btnForward: ImageButton
    private lateinit var btnRefresh: ImageButton
    private lateinit var btnHome: ImageButton
    
    private var homeUrl: String = ""
    
    companion object {
        const val EXTRA_URL = "extra_url"
        const val DEFAULT_URL = "https://www.baidu.com"
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_standard_webview)
        
        // 获取传入的 URL，如果没有则使用默认URL
        homeUrl = intent.getStringExtra(EXTRA_URL) ?: DEFAULT_URL
        
        setupActionBar()
        initViews()
        setupWebView()
        setupListeners()
        loadUrl(homeUrl)
    }
    
    /**
     * 设置标题栏
     */
    private fun setupActionBar() {
        supportActionBar?.apply {
            title = "标准浏览器"
            subtitle = "保留系统UI的网页浏览体验"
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
        etUrl = findViewById(R.id.et_url)
        btnGo = findViewById(R.id.btn_go)
        btnBack = findViewById(R.id.btn_back)
        btnForward = findViewById(R.id.btn_forward)
        btnRefresh = findViewById(R.id.btn_refresh)
        btnHome = findViewById(R.id.btn_home)
        
        // 设置初始URL
        etUrl.setText(homeUrl)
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
                userAgentString = "$userAgentString StandardWebView/1.0"
            }
            
            // 设置 WebViewClient
            webViewClient = object : WebViewClient() {
                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    super.onPageStarted(view, url, favicon)
                    progressBar.visibility = View.VISIBLE
                    updateNavigationButtons()
                    
                    // 更新地址栏
                    etUrl.setText(url)
                    showToast("开始加载...")
                }
                
                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    progressBar.visibility = View.GONE
                    updateNavigationButtons()
                    
                    // 更新地址栏和标题
                    etUrl.setText(url)
                    val title = view?.title
                    if (!title.isNullOrEmpty()) {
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
                    progressBar.visibility = View.GONE
                    updateNavigationButtons()
                    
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
                    progressBar.progress = newProgress
                    
                    if (newProgress >= 100) {
                        progressBar.visibility = View.GONE
                    } else {
                        progressBar.visibility = View.VISIBLE
                    }
                }
                
                override fun onReceivedTitle(view: WebView?, title: String?) {
                    super.onReceivedTitle(view, title)
                    if (!title.isNullOrEmpty()) {
                        supportActionBar?.title = title
                    }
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
                    AlertDialog.Builder(this@StandardWebViewActivity)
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
     * 设置事件监听器
     */
    private fun setupListeners() {
        // 地址栏跳转按钮
        btnGo.setOnClickListener {
            val url = etUrl.text.toString().trim()
            if (url.isNotEmpty()) {
                loadUrl(processUrl(url))
            }
        }
        
        // 地址栏回车事件
        etUrl.setOnEditorActionListener { _, _, _ ->
            btnGo.performClick()
            true
        }
        
        // 导航按钮
        btnBack.setOnClickListener {
            if (webView.canGoBack()) {
                webView.goBack()
                showToast("后退")
            } else {
                showToast("无法后退")
            }
        }
        
        btnForward.setOnClickListener {
            if (webView.canGoForward()) {
                webView.goForward()
                showToast("前进")
            } else {
                showToast("无法前进")
            }
        }
        
        btnRefresh.setOnClickListener {
            webView.reload()
            showToast("刷新页面")
        }
        
        btnHome.setOnClickListener {
            loadUrl(homeUrl)
            showToast("返回首页")
        }
    }
    
    /**
     * 处理 URL - 自动添加协议前缀
     */
    private fun processUrl(url: String): String {
        var processedUrl = url.trim()
        if (!processedUrl.startsWith("http://") && !processedUrl.startsWith("https://")) {
            processedUrl = "https://$processedUrl"
        }
        return processedUrl
    }
    
    /**
     * 加载 URL
     */
    private fun loadUrl(url: String) {
        etUrl.setText(url)
        webView.loadUrl(url)
    }
    
    /**
     * 更新导航按钮状态
     */
    private fun updateNavigationButtons() {
        btnBack.isEnabled = webView.canGoBack()
        btnForward.isEnabled = webView.canGoForward()
        
        // 设置按钮透明度表示可用状态
        btnBack.alpha = if (webView.canGoBack()) 1.0f else 0.5f
        btnForward.alpha = if (webView.canGoForward()) 1.0f else 0.5f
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
     * 处理返回键
     */
    override fun onBackPressed() {
        when {
            webView.canGoBack() -> {
                webView.goBack()
                showToast("后退")
            }
            else -> {
                super.onBackPressed()
            }
        }
    }
    
    /**
     * 处理菜单创建
     */
    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.menu_standard_webview, menu)
        return true
    }
    
    /**
     * 处理菜单项选择
     */
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                onBackPressed()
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
            R.id.action_settings -> {
                showWebViewSettings()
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
     * 显示WebView设置
     */
    private fun showWebViewSettings() {
        val settings = webView.settings
        val message = """
            JavaScript: ${if (settings.javaScriptEnabled) "启用" else "禁用"}
            缩放支持: ${if (settings.supportZoom()) "启用" else "禁用"}
            本地存储: ${if (settings.domStorageEnabled) "启用" else "禁用"}
            地理位置: ${if (settings.geolocationEnabled) "启用" else "禁用"}
            字体缩放: ${settings.textZoom}%
            User Agent: ${settings.userAgentString}
        """.trimIndent()
        
        AlertDialog.Builder(this)
            .setTitle("WebView 设置")
            .setMessage(message)
            .setPositiveButton("确定", null)
            .show()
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
        updateNavigationButtons()
    }
    
    override fun onDestroy() {
        super.onDestroy()
        webView.destroy()
    }
}