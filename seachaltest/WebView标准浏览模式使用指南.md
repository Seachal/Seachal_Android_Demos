# WebView 标准浏览模式使用指南

## 概述 🖥️

**标准浏览模式** 提供了保留系统UI的完整网页浏览体验，与全屏模式形成互补。该模式保留了Android的状态栏和导航栏，同时提供了丰富的浏览工具栏和地址栏功能，适合日常网页浏览使用。

## 🎯 功能特点

### 界面布局特色
- **保留系统UI**: 完整保留状态栏和导航栏
- **标准AppBar**: 显示网页标题和操作菜单
- **地址栏**: 实时显示和编辑网址
- **工具栏**: 提供后退、前进、刷新、首页按钮
- **进度条**: 顶部显示加载进度

### 核心功能
- **完整WebView功能**: JavaScript、缓存、地理位置等
- **智能导航**: 后退优先处理网页历史
- **地址栏编辑**: 直接在地址栏输入新网址
- **工具栏控制**: 一键式网页操作
- **菜单功能**: 分享、复制、外部浏览器等

### 用户体验
- **熟悉的界面**: 类似桌面浏览器的布局
- **操作便捷**: 工具栏提供快捷操作
- **状态显示**: 实时显示加载状态和网页信息
- **错误处理**: 友好的错误提示和重试机制

---

## 🛠️ 技术实现

### 1. **界面架构设计**

#### 垂直布局结构
```xml
LinearLayout (主容器)
├── LinearLayout (地址栏区域)
│   ├── EditText (URL输入框)
│   └── Button (跳转按钮)
├── LinearLayout (工具栏区域)
│   ├── ImageButton (后退)
│   ├── ImageButton (前进)
│   ├── ImageButton (刷新)
│   ├── ImageButton (首页)
│   └── TextView (状态文本)
├── ProgressBar (进度条)
└── FrameLayout (WebView容器)
    ├── WebView (主要浏览器)
    ├── LinearLayout (加载提示)
    └── LinearLayout (错误提示)
```

#### 关键视图组件
```kotlin
private lateinit var webView: WebView                // 主WebView
private lateinit var progressBar: ProgressBar        // 进度条
private lateinit var etUrl: EditText                 // 地址栏
private lateinit var btnGo: Button                   // 跳转按钮
private lateinit var btnBack: ImageButton            // 后退按钮
private lateinit var btnForward: ImageButton         // 前进按钮
private lateinit var btnRefresh: ImageButton         // 刷新按钮
private lateinit var btnHome: ImageButton            // 首页按钮
```

### 2. **WebView 高级配置**

#### 完整设置配置
```kotlin
@SuppressLint("SetJavaScriptEnabled")
private fun setupWebView() {
    webView.apply {
        settings.apply {
            // 功能启用
            javaScriptEnabled = true              // JavaScript支持
            setSupportZoom(true)                  // 缩放支持
            builtInZoomControls = true           // 内置缩放控件
            displayZoomControls = false          // 隐藏缩放按钮
            
            // 存储和缓存
            domStorageEnabled = true             // DOM存储
            databaseEnabled = true               // 数据库支持
            cacheMode = WebSettings.LOAD_DEFAULT // 缓存策略
            
            // 显示优化
            useWideViewPort = true               // 宽视口
            loadWithOverviewMode = true          // 概览模式
            textZoom = 100                       // 字体缩放
            
            // 安全和兼容性
            setGeolocationEnabled(true)          // 地理位置
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            
            // 自定义User Agent
            userAgentString = "$userAgentString StandardWebView/1.0"
        }
    }
}
```

### 3. **智能导航系统**

#### 工具栏按钮控制
```kotlin
private fun updateNavigationButtons() {
    btnBack.isEnabled = webView.canGoBack()
    btnForward.isEnabled = webView.canGoForward()
    
    // 视觉反馈：透明度表示可用状态
    btnBack.alpha = if (webView.canGoBack()) 1.0f else 0.5f
    btnForward.alpha = if (webView.canGoForward()) 1.0f else 0.5f
}

// 按钮事件处理
btnBack.setOnClickListener {
    if (webView.canGoBack()) {
        webView.goBack()
        showToast("后退")
    } else {
        showToast("无法后退")
    }
}
```

#### 返回键智能处理
```kotlin
override fun onBackPressed() {
    when {
        webView.canGoBack() -> {
            webView.goBack()    // 优先网页后退
            showToast("后退")
        }
        else -> {
            super.onBackPressed() // 退出Activity
        }
    }
}
```

### 4. **地址栏实时更新**

#### WebViewClient 事件处理
```kotlin
webViewClient = object : WebViewClient() {
    override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
        super.onPageStarted(view, url, favicon)
        progressBar.visibility = View.VISIBLE
        updateNavigationButtons()
        
        // 实时更新地址栏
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
}
```

### 5. **高级菜单功能**

#### 分享功能
```kotlin
private fun shareCurrentPage() {
    val url = webView.url
    val title = webView.title
    if (!url.isNullOrEmpty()) {
        val shareIntent = Intent().apply {
            action = Intent.ACTION_SEND
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "$title\n$url")
            putExtra(Intent.EXTRA_SUBJECT, title)
        }
        startActivity(Intent.createChooser(shareIntent, "分享网页"))
    }
}
```

#### 复制URL功能
```kotlin
private fun copyCurrentUrl() {
    val url = webView.url
    if (!url.isNullOrEmpty()) {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText("URL", url)
        clipboard.setPrimaryClip(clip)
        showToast("URL已复制到剪贴板")
    }
}
```

#### 外部浏览器打开
```kotlin
private fun openInExternalBrowser() {
    val url = webView.url
    if (!url.isNullOrEmpty()) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        if (intent.resolveActivity(packageManager) != null) {
            startActivity(intent)
        } else {
            showToast("没有找到可用的浏览器")
        }
    }
}
```

---

## 📱 用户使用流程

### 第一种使用方式：从菜单直接进入

#### 1. 菜单选择
```
WebView示例菜单 → "输入链接标准浏览"
```

#### 2. 直接浏览
```
自动加载默认网址(百度) → 开始标准模式浏览
```

### 第二种使用方式：从URL输入界面进入

#### 1. 选择浏览模式
```
WebView示例菜单 → "输入链接全屏浏览" → 选择"标准模式"
```

#### 2. 输入网址
```
输入网址 or 点击快捷按钮 → 自动跳转到标准浏览界面
```

### 浏览过程中的操作

#### 地址栏操作
```
1. 点击地址栏 → 编辑网址
2. 输入新网址 → 点击"跳转"按钮
3. 按回车键 → 自动跳转
```

#### 工具栏操作
```
- 后退按钮：返回上一页
- 前进按钮：前进到下一页  
- 刷新按钮：重新加载当前页面
- 首页按钮：返回默认首页
```

#### 菜单操作
```
- 分享：分享当前网页标题和链接
- 复制链接：复制当前网页URL到剪贴板
- 外部浏览器：在系统默认浏览器中打开
- WebView设置：查看当前WebView配置信息
```

---

## 🎨 界面设计详解

### 1. **地址栏设计**

#### 视觉特色
```xml
<!-- 焦点状态：橙色边框 -->
<item android:state_focused="true">
    <shape android:shape="rectangle">
        <solid android:color="@color/white" />
        <stroke android:width="2dp" android:color="@color/orange_main" />
        <corners android:radius="6dp" />
    </shape>
</item>

<!-- 普通状态：灰色边框 -->
<item>
    <shape android:shape="rectangle">
        <solid android:color="@color/white" />
        <stroke android:width="1dp" android:color="@color/gray_300" />
        <corners android:radius="6dp" />
    </shape>
</item>
```

#### 交互特色
- **实时URL显示**: 页面跳转时自动更新显示
- **编辑便捷**: 点击即可编辑，支持回车快捷跳转
- **智能提示**: 显示"输入网址或搜索"提示文字

### 2. **工具栏设计**

#### 按钮状态设计
```xml
<!-- 按下效果 -->
<item android:state_pressed="true">
    <shape android:shape="oval">
        <solid android:color="@color/gray_300" />
    </shape>
</item>

<!-- 禁用状态 -->
<item android:state_enabled="false">
    <shape android:shape="oval">
        <solid android:color="@color/gray_100" />
    </shape>
</item>

<!-- 普通状态 -->
<item>
    <shape android:shape="oval">
        <solid android:color="@color/gray_200" />
    </shape>
</item>
```

#### 视觉反馈
- **透明度控制**: 可用按钮透明度1.0，不可用按钮透明度0.5
- **圆形背景**: 统一的圆形按钮背景设计
- **图标统一**: 使用系统标准图标保证一致性

### 3. **进度条设计**

#### 进度显示
```xml
<ProgressBar
    style="@style/Widget.AppCompat.ProgressBar.Horizontal"
    android:layout_width="match_parent"
    android:layout_height="3dp"
    android:progressTint="@color/orange_main"
    android:progressBackgroundTint="@color/gray_200"
    android:indeterminate="false"
    android:max="100" />
```

#### 显示逻辑
- **加载开始**: 显示进度条，进度0%
- **加载过程**: 实时更新进度百分比
- **加载完成**: 自动隐藏进度条

---

## 🔧 高级定制

### 1. **自定义默认网址**

#### 修改默认首页
```kotlin
companion object {
    const val DEFAULT_URL = "https://www.google.com"  // 自定义默认网址
}
```

#### 支持从Intent传递URL
```kotlin
// 在调用Activity时传递URL
val intent = Intent(this, StandardWebViewActivity::class.java).apply {
    putExtra(StandardWebViewActivity.EXTRA_URL, "https://example.com")
}
startActivity(intent)
```

### 2. **工具栏按钮定制**

#### 添加新按钮
```xml
<!-- 在工具栏LinearLayout中添加 -->
<ImageButton
    android:id="@+id/btn_bookmark"
    android:layout_width="44dp"
    android:layout_height="44dp"
    android:layout_marginEnd="8dp"
    android:background="@drawable/nav_button_bg"
    android:src="@android:drawable/ic_menu_add"
    android:contentDescription="书签"
    android:scaleType="centerInside" />
```

#### 对应事件处理
```kotlin
btnBookmark.setOnClickListener {
    addBookmark()
    showToast("已添加书签")
}

private fun addBookmark() {
    val url = webView.url
    val title = webView.title
    // 实现书签保存逻辑
}
```

### 3. **菜单功能扩展**

#### 添加新菜单项
```xml
<!-- 在menu_standard_webview.xml中添加 -->
<item
    android:id="@+id/action_print"
    android:title="打印网页"
    android:icon="@android:drawable/ic_menu_edit"
    app:showAsAction="never" />
    
<item
    android:id="@+id/action_save_page"
    android:title="保存网页"
    android:icon="@android:drawable/ic_menu_save"
    app:showAsAction="never" />
```

#### 菜单事件处理
```kotlin
override fun onOptionsItemSelected(item: MenuItem): Boolean {
    return when (item.itemId) {
        R.id.action_print -> {
            printCurrentPage()
            true
        }
        R.id.action_save_page -> {
            saveCurrentPage()
            true
        }
        // ... 其他菜单项
        else -> super.onOptionsItemSelected(item)
    }
}
```

### 4. **WebView 功能定制**

#### 禁用特定功能
```kotlin
webView.settings.apply {
    javaScriptEnabled = false          // 禁用JavaScript
    setGeolocationEnabled(false)       // 禁用地理位置
    setSupportZoom(false)              // 禁用缩放
}
```

#### 自定义错误页面
```kotlin
override fun onReceivedError(
    view: WebView?,
    request: WebResourceRequest?,
    error: WebResourceError?
) {
    super.onReceivedError(view, request, error)
    
    // 加载自定义错误页面
    val errorHtml = """
        <html><body>
        <h1>页面加载失败</h1>
        <p>错误信息: ${error?.description}</p>
        <button onclick="window.location.reload()">重新加载</button>
        </body></html>
    """.trimIndent()
    
    view?.loadDataWithBaseURL(null, errorHtml, "text/html", "UTF-8", null)
}
```

---

## 💡 使用技巧

### 1. **快捷操作技巧**

#### 键盘快捷操作
- **地址栏回车**: 直接跳转到输入的网址
- **返回键**: 优先网页后退，无法后退时退出

#### 按钮状态提示
- **透明度变化**: 可用按钮清晰显示，不可用按钮半透明
- **Toast提示**: 每个操作都有相应的提示信息

### 2. **网址输入技巧**

#### 智能URL处理
```
输入: "google.com" → 自动处理: "https://google.com"
输入: "www.github.com" → 自动处理: "https://www.github.com"
输入: "https://stackoverflow.com" → 保持: "https://stackoverflow.com"
```

#### 搜索功能
- 地址栏支持直接输入搜索关键词
- 可以配置默认搜索引擎进行搜索

### 3. **浏览效率提升**

#### 多标签模拟
```kotlin
// 可以通过按钮打开多个StandardWebViewActivity实例
private fun openNewTab(url: String) {
    val intent = Intent(this, StandardWebViewActivity::class.java).apply {
        putExtra(EXTRA_URL, url)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    startActivity(intent)
}
```

#### 历史记录管理
```kotlin
// 保存浏览历史
private fun saveBrowsingHistory(url: String, title: String) {
    val sharedPref = getSharedPreferences("browse_history", MODE_PRIVATE)
    val historyJson = sharedPref.getString("history", "[]")
    // 实现历史记录保存逻辑
}
```

---

## 🛡️ 安全和性能

### 1. **安全配置**

#### HTTPS 优先
```kotlin
private fun processUrl(url: String): String {
    var processedUrl = url.trim()
    if (!processedUrl.startsWith("http://") && !processedUrl.startsWith("https://")) {
        processedUrl = "https://$processedUrl"  // 默认使用HTTPS
    }
    return processedUrl
}
```

#### JavaScript 安全
```kotlin
// 可选择性启用JavaScript
webView.settings.javaScriptEnabled = true

// 处理JavaScript对话框
override fun onJsAlert(
    view: WebView?,
    url: String?,
    message: String?,
    result: JsResult?
): Boolean {
    AlertDialog.Builder(this@StandardWebViewActivity)
        .setTitle("网页提示")
        .setMessage(message)
        .setPositiveButton("确定") { _, _ -> result?.confirm() }
        .setOnCancelListener { result?.cancel() }
        .show()
    return true
}
```

### 2. **性能优化**

#### 缓存策略
```kotlin
webView.settings.apply {
    cacheMode = WebSettings.LOAD_DEFAULT  // 默认缓存策略
    domStorageEnabled = true               // 启用DOM存储
    databaseEnabled = true                 // 启用数据库
}
```

#### 内存管理
```kotlin
override fun onPause() {
    super.onPause()
    webView.onPause()        // 暂停WebView
}

override fun onResume() {
    super.onResume()
    webView.onResume()       // 恢复WebView
    updateNavigationButtons()
}

override fun onDestroy() {
    super.onDestroy()
    webView.destroy()        // 销毁WebView释放内存
}
```

---

## 🌟 总结

**标准浏览模式** 提供了一个完整的、类似桌面浏览器的网页浏览体验：

### ✅ 核心优势
- **界面熟悉**: 保留系统UI，用户操作习惯友好
- **功能完整**: 地址栏、工具栏、菜单一应俱全
- **操作便捷**: 一键式操作，快捷键支持
- **扩展性强**: 易于添加新功能和自定义配置

### ✅ 适用场景
- **日常浏览**: 适合大部分网页浏览需求
- **办公应用**: 需要频繁操作的专业场景
- **学习研究**: 需要复制、分享、查看设置的场景
- **开发测试**: WebView功能测试和调试

### ✅ 技术特色
- **智能导航**: 返回键和工具栏的智能处理
- **实时更新**: 地址栏和标题的实时同步
- **状态反馈**: 加载进度和按钮状态的视觉反馈
- **错误处理**: 完善的网络错误和异常处理

与全屏模式相比，标准模式更适合需要频繁操作和交互的场景，为用户提供了熟悉而强大的网页浏览体验！🚀