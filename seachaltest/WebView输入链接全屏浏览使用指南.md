# WebView 输入链接全屏浏览使用指南

## 概述 🌐

本案例演示了一个完整的网页浏览流程：用户在第一个界面输入网址，然后在第二个界面以全屏模式浏览网页。这是一个典型的两步式 WebView 使用场景。

## 🎯 功能特点

### 第一个界面：URL 输入界面 (`UrlInputActivity`)

#### 核心功能
- **智能 URL 补全**: 自动为输入的地址添加 `https://` 前缀
- **实时格式验证**: 检查输入的 URL 格式是否合法
- **快捷网站按钮**: 提供常用网站的一键访问
- **历史记录**: 记住最后访问的网址
- **Material Design**: 现代化的界面设计

#### 快捷网站
```kotlin
- 百度: https://www.baidu.com
- Google: https://www.google.com
- GitHub: https://www.github.com
- Stack Overflow: https://stackoverflow.com
```

#### 智能输入处理
```kotlin
输入: www.example.com
处理后: https://www.example.com

输入: example.com  
处理后: https://example.com

输入: https://example.com
处理后: https://example.com (保持不变)
```

### 第二个界面：全屏 WebView 界面 (`FullScreenWebViewActivity`)

#### 沉浸式体验
- **完全全屏**: 隐藏状态栏、导航栏和标题栏
- **沉浸式导航**: 自动隐藏系统 UI，专注浏览内容
- **智能恢复**: 窗口重新获得焦点时自动恢复全屏

#### 网页功能
- **完整 WebView 支持**: JavaScript、缓存、地理位置等
- **进度显示**: 顶部进度条显示加载进度
- **导航控制**: 支持前进、后退、刷新
- **错误处理**: 友好的错误提示和重试选项

#### 交互体验
- **返回控制**: 返回键优先处理网页后退
- **长按菜单**: 长按屏幕显示操作菜单
- **退出确认**: 确认对话框防止误操作

---

## 🛠️ 技术实现

### 1. **URL 输入界面设计**

#### 布局结构
```xml
LinearLayout (主容器)
├── TextView (页面标题)
├── MaterialCardView (URL输入区域)
│   ├── EditText (网址输入框)
│   └── Button (开始浏览按钮)
├── MaterialCardView (快捷访问区域)
│   └── LinearLayout (快捷按钮网格)
└── TextView (使用说明)
```

#### 关键实现
```kotlin
// URL 格式验证
private val URL_PATTERN = Regex(
    "^(https?://)?" +
    "((([a-z\\d]([a-z\\d-]*[a-z\\d])*)\\.)*[a-z]{2,}|" +
    "((\\d{1,3}\\.){3}\\d{1,3}))" +
    "(:\\d+)?(/[-a-z\\d%_.~+]*)*" +
    "(\\?[;&a-z\\d%_.~+=-]*)?" +
    "(#[-a-z\\d_]*)?$",
    RegexOption.IGNORE_CASE
)

// 智能 URL 处理
private fun processUrl(url: String): String {
    var processedUrl = url.trim()
    if (!processedUrl.startsWith("http://") && !processedUrl.startsWith("https://")) {
        processedUrl = "https://$processedUrl"
    }
    return processedUrl
}
```

### 2. **全屏 WebView 配置**

#### 全屏模式设置
```kotlin
private fun setupFullScreenMode() {
    window.decorView.systemUiVisibility = (
        View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
        or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
        or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
        or View.SYSTEM_UI_FLAG_FULLSCREEN
        or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
    )
    supportActionBar?.hide()
}
```

#### WebView 高级配置
```kotlin
webView.settings.apply {
    javaScriptEnabled = true                    // 启用 JavaScript
    setSupportZoom(true)                       // 支持缩放
    builtInZoomControls = true                 // 内置缩放控件
    displayZoomControls = false                // 隐藏缩放按钮
    domStorageEnabled = true                   // DOM 存储
    cacheMode = WebSettings.LOAD_DEFAULT       // 缓存策略
    useWideViewPort = true                     // 宽视口
    loadWithOverviewMode = true                // 概览模式
    setGeolocationEnabled(true)                // 地理位置
    mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
}
```

### 3. **数据传递机制**

#### Intent 数据传递
```kotlin
// UrlInputActivity 发送数据
private fun openFullScreenWebView(url: String) {
    val intent = Intent(this, FullScreenWebViewActivity::class.java).apply {
        putExtra(EXTRA_URL, url)
    }
    startActivity(intent)
}

// FullScreenWebViewActivity 接收数据
originalUrl = intent.getStringExtra(EXTRA_URL) ?: ""
```

---

## 📱 用户使用流程

### 步骤 1: 进入 URL 输入界面
```
用户点击菜单 → "输入链接全屏浏览" → 进入输入界面
```

### 步骤 2: 输入网址
```
方式 1: 手动输入网址 (如: www.google.com)
方式 2: 点击快捷按钮 (如: "百度" 按钮)
```

### 步骤 3: 开始浏览
```
点击 "🚀 开始浏览" 按钮 → 自动跳转到全屏界面
```

### 步骤 4: 全屏浏览体验
```
- 网页以全屏模式显示
- 顶部显示加载进度
- 支持正常的网页交互
```

### 步骤 5: 导航和控制
```
- 返回键: 网页后退/退出
- 长按屏幕: 显示操作菜单
- 菜单选项: 刷新、前进、首页、退出
```

---

## 🎨 界面设计

### URL 输入界面设计
```
┌─────────────────────────────────┐
│           输入网址               │
│   输入您想要访问的网址，将在      │
│       全屏模式下打开             │
│                                 │
│  ┌───────────────────────────┐  │
│  │ 🌐 网址输入             │  │
│  │ ┌─────────────────────┐   │  │
│  │ │ www.example.com     │   │  │
│  │ └─────────────────────┘   │  │
│  │ [🚀 开始浏览]           │  │
│  └───────────────────────────┘  │
│                                 │
│  ┌───────────────────────────┐  │
│  │ ⚡ 快捷访问             │  │
│  │ [百度]    [Google]        │  │
│  │ [GitHub]  [Stack Overflow] │  │
│  └───────────────────────────┘  │
│                                 │
│  💡 使用说明:                   │
│  • 输入网址会自动添加 https://   │
│  • 支持格式: www.example.com     │
└─────────────────────────────────┘
```

### 全屏 WebView 界面设计
```
┌─────────────────────────────────┐
│ ████████████████████████  85%   │ ← 进度条
├─────────────────────────────────┤
│                                 │
│         网页内容区域             │
│      (完全全屏显示)              │
│                                 │
│                                 │
│                                 │
│                                 │
│                                 │
│                                 │
│                                 │
│    💡 长按屏幕显示菜单           │ ← 提示文字
└─────────────────────────────────┘
```

---

## 🔧 自定义配置

### 1. **修改快捷网站**

#### 添加新的快捷网站
```kotlin
// 在 UrlInputActivity 中添加
companion object {
    private const val URL_YOUTUBE = "https://www.youtube.com"
    private const val URL_FACEBOOK = "https://www.facebook.com"
}

// 在布局中添加对应按钮
<Button
    android:id="@+id/btn_youtube"
    android:text="YouTube"
    android:backgroundTint="@color/red_600" />
```

#### 设置按钮事件
```kotlin
btnYoutube.setOnClickListener { 
    openFullScreenWebView(URL_YOUTUBE) 
}
```

### 2. **自定义 WebView 设置**

#### 禁用 JavaScript (提高安全性)
```kotlin
webView.settings.javaScriptEnabled = false
```

#### 设置自定义 User Agent
```kotlin
webView.settings.userAgentString = "MyApp/1.0 Mobile Browser"
```

#### 启用调试模式
```kotlin
if (BuildConfig.DEBUG) {
    WebView.setWebContentsDebuggingEnabled(true)
}
```

### 3. **自定义全屏行为**

#### 保留状态栏
```kotlin
window.decorView.systemUiVisibility = (
    View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
    or View.SYSTEM_UI_FLAG_FULLSCREEN
    or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
)
// 移除 SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
```

#### 添加底部导航栏
```xml
<!-- 在布局中添加 -->
<LinearLayout
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:layout_gravity="bottom"
    android:orientation="horizontal"
    android:background="#AA000000">
    
    <Button android:text="后退" />
    <Button android:text="前进" />
    <Button android:text="刷新" />
    
</LinearLayout>
```

---

## 💡 高级功能

### 1. **URL 历史记录**

#### 保存浏览历史
```kotlin
private fun saveBrowsingHistory(url: String) {
    val sharedPref = getSharedPreferences("webview_history", MODE_PRIVATE)
    val historySet = sharedPref.getStringSet("url_history", mutableSetOf()) ?: mutableSetOf()
    historySet.add(url)
    
    // 限制历史记录数量
    if (historySet.size > 10) {
        val historyList = historySet.toMutableList()
        historySet.clear()
        historySet.addAll(historyList.takeLast(10))
    }
    
    sharedPref.edit().putStringSet("url_history", historySet).apply()
}
```

#### 显示历史记录下拉列表
```kotlin
private fun setupAutoComplete() {
    val sharedPref = getSharedPreferences("webview_history", MODE_PRIVATE)
    val historySet = sharedPref.getStringSet("url_history", setOf()) ?: setOf()
    
    val adapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, historySet.toList())
    (etUrl as? AutoCompleteTextView)?.setAdapter(adapter)
}
```

### 2. **网页截图功能**

#### 添加截图按钮
```kotlin
private fun captureWebView() {
    val bitmap = Bitmap.createBitmap(
        webView.width, webView.height, Bitmap.Config.ARGB_8888
    )
    val canvas = Canvas(bitmap)
    webView.draw(canvas)
    
    // 保存截图
    saveScreenshot(bitmap)
}
```

### 3. **书签功能**

#### 保存当前页面为书签
```kotlin
private fun saveBookmark() {
    val title = webView.title ?: "未知网页"
    val url = webView.url ?: return
    
    val bookmark = BookmarkItem(title, url, System.currentTimeMillis())
    BookmarkManager.saveBookmark(this, bookmark)
    
    showToast("已添加到书签")
}
```

---

## 📋 API 参考

### UrlInputActivity 方法

```kotlin
// 核心方法
private fun processUrl(url: String): String              // URL 处理
private fun isValidUrl(url: String): Boolean             // URL 验证
private fun openFullScreenWebView(url: String)           // 打开全屏浏览
private fun saveLastUrl(url: String)                     // 保存最后访问的URL
private fun loadLastUrl()                                // 加载最后访问的URL

// 事件处理
private fun setupListeners()                             // 设置事件监听器
private fun showToast(message: String)                   // 显示提示信息
```

### FullScreenWebViewActivity 方法

```kotlin
// 界面控制
private fun setupFullScreenMode()                        // 设置全屏模式
private fun setupWebView()                              // 配置WebView
private fun loadUrl()                                   // 加载URL

// 错误处理
private fun showErrorDialog(errorMsg: String)           // 显示错误对话框

// 生命周期
override fun onBackPressed()                            // 处理返回键
override fun onPause()                                  // 暂停WebView
override fun onResume()                                 // 恢复WebView
override fun onDestroy()                                // 销毁WebView
```

### Intent 数据传递常量

```kotlin
companion object {
    const val EXTRA_URL = "extra_url"                   // URL传递键
}
```

---

## 🌟 最佳实践

### 1. **安全考虑**
- ✅ 验证 URL 格式防止恶意链接
- ✅ 使用 HTTPS 优先策略
- ✅ 限制 JavaScript 权限（根据需要）
- ✅ 处理 SSL 证书错误

### 2. **性能优化**
- ✅ 启用 WebView 硬件加速
- ✅ 合理设置缓存策略
- ✅ 及时释放 WebView 资源
- ✅ 优化图片加载设置

### 3. **用户体验**
- ✅ 提供加载进度反馈
- ✅ 友好的错误处理
- ✅ 流畅的全屏切换
- ✅ 直观的操作提示

### 4. **兼容性**
- ✅ 适配不同屏幕尺寸
- ✅ 处理系统 UI 变化
- ✅ 支持横竖屏切换
- ✅ 兼容不同 Android 版本

---

## 🎯 应用场景

### 适用场景
- **内置浏览器**: App 内置的网页浏览功能
- **文档阅读**: 全屏阅读在线文档
- **新闻阅读**: 沉浸式新闻浏览体验
- **视频播放**: 全屏观看在线视频
- **演示展示**: 全屏展示网页内容

### 扩展应用
- **多标签浏览**: 支持多个网页标签
- **下载管理**: 集成文件下载功能
- **书签管理**: 完整的书签系统
- **隐私模式**: 无痕浏览功能
- **广告拦截**: 内置广告过滤

---

## 🔍 故障排除

### 常见问题

#### 1. **网页加载失败**
```
问题: 显示 "网络错误"
解决: 检查网络连接和 URL 格式
```

#### 2. **全屏模式失效**
```
问题: 状态栏仍然显示
解决: 检查 Activity 主题设置
```

#### 3. **返回键无响应**
```
问题: 返回键直接退出应用
解决: 检查 onBackPressed() 实现
```

#### 4. **进度条不显示**
```
问题: 加载进度条不可见
解决: 检查 ProgressBar 的可见性设置
```

### 调试技巧

#### 启用 WebView 调试
```kotlin
if (BuildConfig.DEBUG) {
    WebView.setWebContentsDebuggingEnabled(true)
}
```

#### 查看控制台日志
```kotlin
webView.webChromeClient = object : WebChromeClient() {
    override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean {
        Log.d("WebConsole", consoleMessage?.message() ?: "")
        return true
    }
}
```

---

## 🌟 总结

这个 **输入链接全屏浏览** 案例展示了：

- ✅ **双界面设计**: 输入界面 + 全屏浏览界面
- ✅ **智能输入处理**: URL 自动补全和验证
- ✅ **沉浸式体验**: 完全全屏的网页浏览
- ✅ **用户友好**: 直观的操作和错误处理
- ✅ **功能完整**: 涵盖输入、验证、浏览、导航全流程

通过这个案例，您可以学习到如何创建一个完整的 WebView 浏览器应用，包括用户输入处理、界面跳转、全屏控制等核心技术！🚀