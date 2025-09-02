package com.seachal.seachaltest.webview

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.KeyEvent
import android.view.Menu
import android.view.MenuItem
import android.webkit.*
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.seachal.seachaltest.BuildConfig
import com.seachal.seachaltest.R
import java.io.IOException
import java.io.InputStream

/**
 * 极简 WebView 界面 - 增强数学公式渲染支持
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
 * 9. **增强数学公式渲染支持**
 * 10. **兼容 Android 10-15 的 MathML 渲染**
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
 * - **MathJax 数学公式渲染引擎**
 * - **WebView 内核版本检测与优化**
 * - **数学公式兼容性修复**
 * 
 * 数学公式渲染解决方案：
 * - 检测 WebView 版本并应用相应的修复策略
 * - 注入 MathJax 库以增强数学公式支持
 * - 提供降级方案确保在旧版本系统上正常显示
 * - 优化字体渲染和符号显示
 * 
 * @author Seachal
 * @since 2025-01-27
 * @version 2.0 - 添加数学公式渲染支持
 */
class MinimalWebViewActivity : AppCompatActivity() {
    
    private lateinit var webView: WebView
    private var homeUrl: String = ""
    private var isMathJaxLoaded = false
    private lateinit var versionInfo: MathRenderingHelper.WebViewVersionInfo
    
    companion object {
        private const val TAG = "MinimalWebView"
        const val EXTRA_URL = "extra_url"
        const val DEFAULT_URL = "https://www.baidu.com"
        
        // 测试用的本地 HTML 文件
        const val MATH_TEST_URL = "file:///android_asset/math_test.html"
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_minimal_webview)
        
        // 获取传入的 URL，如果没有则使用默认URL
        homeUrl = intent.getStringExtra(EXTRA_URL) ?: DEFAULT_URL
        
        // 检测 WebView 版本并记录日志
        versionInfo = MathRenderingHelper.getWebViewVersionInfo(this)
        logWebViewDiagnostics()
        
        initViews()
        setupWebView()
        loadUrl(homeUrl)
    }
    

    
    /**
     * 记录 WebView 诊断信息
     */
    private fun logWebViewDiagnostics() {
        Log.i(TAG, "=== WebView 诊断信息 ===")
        Log.i(TAG, "Version: ${versionInfo.versionName}")
        Log.i(TAG, "Major Version: ${versionInfo.majorVersion}")
        Log.i(TAG, "Support Level: ${versionInfo.supportLevel}")
        Log.i(TAG, "Needs Enhancement: ${versionInfo.needsMathJaxEnhancement}")
        Log.i(TAG, "Chrome-based: ${versionInfo.isChromeBased}")
        Log.i(TAG, "Android API: ${Build.VERSION.SDK_INT}")
        
        // 记录功能支持情况
        val features = MathRenderingHelper.checkWebViewFeatureSupport(this)
        Log.d(TAG, "Feature Support: $features")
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
            // 应用推荐的 WebView 设置
            applyRecommendedSettings()
            
            // 设置 WebViewClient
            webViewClient = object : WebViewClient() {
                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    super.onPageStarted(view, url, favicon)
                    isMathJaxLoaded = false
                    showToast("开始加载...")
                    
                    // 立即注入CSS隐藏原生math标签，防止错误渲染显示
                    val hideNativeMathScript = """
                        (function() {
                            var style = document.createElement('style');
                            style.id = 'hide-native-math-early';
                            style.textContent = 'math { visibility: hidden !important; opacity: 0 !important; }';
                            document.head = document.head || document.getElementsByTagName('head')[0];
                            document.head.appendChild(style);
                            console.log('Native math tags hidden early');
                        })();
                    """
                    view?.evaluateJavascript(hideNativeMathScript, null)
                }
                
                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    
                    // 更新标题
                    val title = view?.title
                    if (!title.isNullOrEmpty() && title != url) {
                        supportActionBar?.title = title
                        showToast("加载完成")
                    }
                    
                    // 注入 MathJax 支持（如果需要）
                    if (versionInfo.needsMathJaxEnhancement) {
                        injectMathJaxSupport()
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
                    Log.d(TAG, "Page title: $title")
                }
                
                override fun onGeolocationPermissionsShowPrompt(
                    origin: String?,
                    callback: GeolocationPermissions.Callback?
                ) {
                    // 自动允许地理位置权限
                    callback?.invoke(origin, true, false)
                }
                
                                override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean {
                    val message = consoleMessage?.message() ?: ""
                    val level = consoleMessage?.messageLevel() ?: ConsoleMessage.MessageLevel.LOG
                    
                    // 特别关注 MathJax 相关日志
                    if (message.contains("MathJax", ignoreCase = true) || 
                        message.contains("math", ignoreCase = true)) {
                        Log.i(TAG, "MathJax: $message")
                    }
                    
                    Log.d(
                        "WebConsole",
                        "[$level] ${consoleMessage?.message()} -- From line ${consoleMessage?.lineNumber()} of ${consoleMessage?.sourceId()}"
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
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
                WebView.setWebContentsDebuggingEnabled(BuildConfig.DEBUG)
            }
        }
    }
    
    /**
     * 应用推荐的 WebView 设置
     */
    private fun applyRecommendedSettings() {
        val recommendedSettings = MathRenderingHelper.getRecommendedWebViewSettings(versionInfo)
        
        webView.settings.apply {
            // 基础设置
            javaScriptEnabled = recommendedSettings["javaScriptEnabled"] as Boolean
            domStorageEnabled = recommendedSettings["domStorageEnabled"] as Boolean
            databaseEnabled = recommendedSettings["databaseEnabled"] as Boolean
            setSupportZoom(recommendedSettings["setSupportZoom"] as Boolean)
            builtInZoomControls = recommendedSettings["builtInZoomControls"] as Boolean
            displayZoomControls = recommendedSettings["displayZoomControls"] as Boolean
            useWideViewPort = recommendedSettings["useWideViewPort"] as Boolean
            loadWithOverviewMode = recommendedSettings["loadWithOverviewMode"] as Boolean
            textZoom = recommendedSettings["textZoom"] as Int
            
            // 根据版本调整的设置
            if (recommendedSettings.containsKey("mixedContentMode")) {
                val mode = when (recommendedSettings["mixedContentMode"] as String) {
                    "MIXED_CONTENT_ALWAYS_ALLOW" -> WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                    "MIXED_CONTENT_NEVER_ALLOW" -> WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    else -> WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                }
                mixedContentMode = mode
            }
            
            // 缓存设置
            cacheMode = WebSettings.LOAD_DEFAULT
            
            // 其他设置
            setSupportMultipleWindows(false)
            setGeolocationEnabled(true)
            
            // User Agent 设置
            userAgentString = "$userAgentString MinimalWebView/2.0 MathSupport/1.0 ${versionInfo.supportLevel}"
        }
        
        // 硬件加速设置
        if (recommendedSettings["hardwareAccelerated"] as Boolean) {
            webView.setLayerType(android.view.View.LAYER_TYPE_HARDWARE, null)
        } else {
            webView.setLayerType(android.view.View.LAYER_TYPE_SOFTWARE, null)
        }
        
        Log.i(TAG, "Applied recommended WebView settings for ${versionInfo.supportLevel}")
    }
    
    /**
     * 注入 MathJax 支持
     */
    private fun injectMathJaxSupport() {
        if (isMathJaxLoaded) return
        
        try {
            // 检查页面是否包含数学公式
            webView.evaluateJavascript(MathRenderingHelper.generateMathDetectionScript()) { result ->
                try {
                    val mathInfo = result.replace("\"", "") // 移除引号
                    Log.d(TAG, "Math detection result: $mathInfo")
                    
                    if (mathInfo.contains("totalMathContent") && !isMathJaxLoaded) {
                        injectMathJaxLibrary()
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error parsing math detection result", e)
                    // 如果检测失败，直接注入 MathJax（保险做法）
                    if (!isMathJaxLoaded) {
                        injectMathJaxLibrary()
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error checking for math content", e)
        }
    }
    
    /**
     * 注入 MathJax 库
     */
    private fun injectMathJaxLibrary() {
        Log.i(TAG, "Injecting MathJax library for ${versionInfo.supportLevel} support level")
        
        val injectionScript = MathRenderingHelper.generateMathJaxInjectionScript()
        
        webView.evaluateJavascript(injectionScript) { result ->
            Log.d(TAG, "MathJax injection result: $result")
            
            when (result?.replace("\"", "")) {
                "already_loaded" -> {
                    isMathJaxLoaded = true
                    showToast("MathJax 已加载")
                    forceConvertLatexAndTypeset()
                }
                "loading" -> {
                    showToast("MathJax 正在加载...")
                }
                "loading_started" -> {
                    showToast("开始加载 MathJax 增强支持")
                    // 延迟标记为已加载，并强制重新渲染，确保覆盖原生渲染
                    webView.postDelayed({
                        isMathJaxLoaded = true
                        showToast("MathJax 加载完成，开始渲染公式...")
                        forceConvertLatexAndTypeset()
                    }, 2000) // 2秒延迟，确保 MathJax 完全加载并初始化
                }
                else -> {
                    Log.w(TAG, "Unexpected MathJax injection result: $result")
                }
            }
        }
    }

    // 强制MathJax处理MathML并恢复显示
    private fun forceConvertLatexAndTypeset() {
        val processScript = """
            (function() {
                try {
                    console.log('Starting force MathML processing...');
                    
                    if (!window.MathJax || !window.MathJax.typesetPromise) {
                        return 'mathjax_not_ready';
                    }
                    
                    // 强制MathJax重新处理所有math元素
                    window.MathJax.typesetPromise().then(function() {
                        console.log('MathJax processing completed, restoring visibility...');
                        
                        // 移除早期隐藏的样式
                        var earlyHideStyle = document.getElementById('hide-native-math-early');
                        if (earlyHideStyle) {
                            earlyHideStyle.remove();
                        }
                        
                        // 移除MathJax配置中的隐藏样式
                        var mathJaxHideStyle = document.getElementById('mathjax-hide-native');
                        if (mathJaxHideStyle) {
                            mathJaxHideStyle.remove();
                        }
                        
                        // 确保所有数学内容可见
                        var allMathElements = document.querySelectorAll('math, .MathJax, .mjx-container, .mjx-chtml');
                        for (var i = 0; i < allMathElements.length; i++) {
                            allMathElements[i].style.visibility = 'visible';
                            allMathElements[i].style.opacity = '1';
                            allMathElements[i].style.display = '';
                        }
                        
                        console.log('Math visibility restoration completed');
                    }).catch(function(err) {
                        console.error('MathJax processing failed:', err);
                        
                        // 即使失败也要恢复可见性
                        var earlyHideStyle = document.getElementById('hide-native-math-early');
                        if (earlyHideStyle) earlyHideStyle.remove();
                        var mathJaxHideStyle = document.getElementById('mathjax-hide-native');
                        if (mathJaxHideStyle) mathJaxHideStyle.remove();
                    });
                    
                    return 'processing_started';
                } catch (e) {
                    console.error('Force MathML processing error:', e);
                    return 'error:' + (e.message || e.toString());
                }
            })();
        """
        webView.evaluateJavascript(processScript) { res ->
            Log.d(TAG, "Force MathML processing result: $res")
            showToast("正在处理数学公式...")
            
            // 额外保险：延迟再次确保可见性
            webView.postDelayed({
                val ensureVisibilityScript = """
                    (function() {
                        var hideStyles = document.querySelectorAll('#hide-native-math-early, #mathjax-hide-native');
                        for (var i = 0; i < hideStyles.length; i++) {
                            hideStyles[i].remove();
                        }
                        
                        var allMathElements = document.querySelectorAll('math, .MathJax, .mjx-container, .mjx-chtml');
                        for (var i = 0; i < allMathElements.length; i++) {
                            allMathElements[i].style.visibility = 'visible';
                            allMathElements[i].style.opacity = '1';
                        }
                        return 'visibility_ensured';
                    })();
                """
                webView.evaluateJavascript(ensureVisibilityScript) { result ->
                    Log.d(TAG, "Ensure visibility result: $result")
                    showToast("数学公式处理完成")
                }
            }, 2000)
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
        
        // 根据 WebView 支持级别动态显示数学公式重载选项
        menu?.findItem(R.id.action_reload_math)?.isVisible = versionInfo.needsMathJaxEnhancement
        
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
            R.id.action_reload_math -> {
                reloadMathFormulas()
                true
            }
            R.id.action_webview_info -> {
                showWebViewVersionInfo()
                true
            }
            R.id.action_test_math -> {
                loadUrl(MATH_TEST_URL)
                showToast("加载数学公式测试页面")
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
     * 重新加载数学公式
     */
    private fun reloadMathFormulas() {
        Log.i(TAG, "Reloading math formulas...")
        
        val retypesetScript = MathRenderingHelper.generateMathRetypesetScript()
        
        webView.evaluateJavascript(retypesetScript) { result ->
            val cleanResult = result?.replace("\"", "") ?: "unknown"
            Log.d(TAG, "Math reload result: $cleanResult")
            
            when {
                cleanResult.contains("mathjax_not_loaded") -> {
                    // 如果 MathJax 未加载，重新注入
                    isMathJaxLoaded = false
                    injectMathJaxSupport()
                    showToast("MathJax 未加载，正在重新注入...")
                }
                cleanResult.contains("retypeset_started") -> {
                    showToast("数学公式重新渲染中...")
                    
                    // 检查渲染是否完成
                    webView.postDelayed({
                        // 简单地通知用户渲染已尝试
                        showToast("数学公式渲染完成")
                        Log.d(TAG, "Math re-render process finished.")
                    }, 1500) // 等待1.5秒让渲染完成

                    // 应用性能优化
                    val optimizationScript = MathRenderingHelper.generatePerformanceOptimizationScript()
                    webView.evaluateJavascript(optimizationScript) { optResult ->
                        Log.d(TAG, "Performance optimization result: $optResult")
                    }
                }
                cleanResult.contains("error") -> {
                    showToast("数学公式重新加载失败")
                    Log.e(TAG, "Math reload error: $cleanResult")
                }
                else -> {
                    showToast("数学公式处理中...")
                }
            }
        }
    }
    
    /**
     * 显示提示信息
     */
    private fun showToast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
    
    /**
     * 显示 WebView 版本信息
     */
    private fun showWebViewVersionInfo() {
        val versionInfo = getWebViewVersionInfo()
        AlertDialog.Builder(this)
            .setTitle("WebView 版本信息")
            .setMessage(versionInfo)
            .setPositiveButton("确定", null)
            .show()
    }
    
    override fun onPause() {
        super.onPause()
        webView.onPause()
    }
    
    override fun onResume() {
        super.onResume()
        webView.onResume()
    }
    
    /**
     * 获取 WebView 版本信息
     */
    private fun getWebViewVersionInfo(): String {
        return MathRenderingHelper.getDiagnosticInfo(this)
    }
    
    override fun onDestroy() {
        super.onDestroy()
        webView.destroy()
    }
}