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
 * - 默认允许横竖屏自动切换
 * - 拍照页会强制锁竖屏，离开后恢复
 * - 与前端通过 JS Bridge 协同，真实相机取景 + 重力感应
 */
class DynamicCaptureWebViewActivity : AppCompatActivity() {

    companion object {
        private const val TAG = "DynamicCaptureWeb"

        /** Intent 传入的目标 URL */
        const val EXTRA_URL = "extra_url"

        /** 拍照页 URL 关键字（用于兜底判断，防止前端漏调用） */
        const val EXTRA_CAMERA_KEYWORDS = "extra_camera_keywords"

        /** 默认加载的演示页面：包含介绍/拍照/结果三个状态 */
        private const val DEFAULT_URL = "file:///android_asset/camera_capture.html"

        /** JS Bridge 名称：H5 通过 window.AndroidCaptureBridge 访问原生接口 */
        private const val JS_BRIDGE_NAME = "AndroidCaptureBridge"

        /** 运行时权限请求码 */
        private const val PERMISSION_REQUEST_CODE = 0xCA01
    }

    /** 拍照所需权限集合 */
    private val requiredPermissions = arrayOf(
        Manifest.permission.CAMERA,
        Manifest.permission.RECORD_AUDIO,
        Manifest.permission.MODIFY_AUDIO_SETTINGS
    )

    private lateinit var webView: WebView
    private lateinit var progressBar: ProgressBar

    /** WebRTC 权限请求暂存（等待系统权限通过后再授权给 WebView） */
    private var pendingPermissionRequest: PermissionRequest? = null
    /** 标记当前是否处于拍照模式 */
    private var cameraModeActive = false
    /** 记录当前是否锁定屏幕方向 */
    private var isOrientationLocked = false
    /** 当前锁定的方向 */
    private var currentLockedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED

    /** 拍照页 URL 关键字列表，用于兜底判定 */
    private lateinit var cameraUrlKeywords: List<String>

    /**
     * 生命周期入口：初始化关键字段、配置 WebView、检查权限并加载目标页面。
     */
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

    /**
     * 根据 Intent 传入的关键字构造拍照页识别列表。
     * 如果没有传入，使用默认关键字集合。
     */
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

    /**
     * 配置标题栏：显示返回按钮和标题文本。
     */
    private fun setupActionBar() {
        supportActionBar?.apply {
            title = "动态屏幕方向控制浏览器"
            setDisplayHomeAsUpEnabled(true)
            setDisplayShowHomeEnabled(true)
        }
    }

    /**
     * 绑定布局中的 WebView 与 ProgressBar 控件。
     */
    private fun initViews() {
        webView = findViewById(R.id.webview_dynamic_capture)
        progressBar = findViewById(R.id.progress_bar_dynamic_capture)
    }

    /**
     * 配置 WebView：开启调试、启用 JS/DOM、放开文件访问、配置 WebViewClient 和 WebChromeClient。
     * 注意：调试开关仅建议在开发环境使用。
     */
    @SuppressLint("SetJavaScriptEnabled")
    private fun setupWebView() {
        WebView.setWebContentsDebuggingEnabled(true)

        webView.settings.apply {
            // 基础能力
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            allowFileAccess = true
            allowContentAccess = true
            allowFileAccessFromFileURLs = true
            allowUniversalAccessFromFileURLs = true

            // mediaPlaybackRequiresUserGesture 是一个控制媒体播放行为的重要属性，当将其设置为 false 时，主要作用是允许网页中的媒体（如音频、视频）在不需要用户手动触发（如点击）的情况下自动播放。
//            mediaPlaybackRequiresUserGesture = false

            // 视觉呈现
            useWideViewPort = true
            loadWithOverviewMode = true
            userAgentString = "$userAgentString DynamicCaptureWebView/1.0"
            builtInZoomControls = false
            displayZoomControls = false
            cacheMode = WebSettings.LOAD_DEFAULT
        }

        // 注册 JS Bridge，供 H5 调用原生能力
        webView.addJavascriptInterface(CaptureJsBridge(), JS_BRIDGE_NAME)

        // 监听页面生命周期，适配锁屏逻辑和进度条展示
        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                // 全部在 WebView 内部加载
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

        // WebChromeClient：处理加载进度、Console 日志、WebRTC 权限申请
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

    /**
     * 根据 Intent 传入的 URL 加载目标页面；若为空则加载默认演示页。
     */
    private fun loadTargetUrl() {
        val targetUrl = intent.getStringExtra(EXTRA_URL)?.takeIf { it.isNotBlank() } ?: DEFAULT_URL
        Log.d(TAG, "Loading url: $targetUrl")
        if (targetUrl == DEFAULT_URL) {
            loadCapturePage()
        } else {
            webView.loadUrl(targetUrl)
        }
    }

    /**
     * 显式加载默认演示页面（介绍 → 拍照 → 结果）。
     */
    private fun loadCapturePage() {
        webView.loadUrl(DEFAULT_URL)
    }

    /**
     * 根据当前 URL 判断是否进入拍照页，作为锁屏兜底逻辑。
     */
    private fun evaluateUrlForOrientation(url: String) {
        Log.d(TAG, "[URL检测] 开始检测URL: $url")
        val normalized = url.toLowerCase(Locale.ROOT)
        val hit = cameraUrlKeywords.any { normalized.contains(it) }
        Log.d(TAG, "[URL检测] 关键字列表: $cameraUrlKeywords, 匹配结果: $hit")
        if (hit) {
            Log.d(TAG, "[URL检测] 命中拍照页关键字，准备锁定竖屏")
            lockOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT, reason = "url-match")
            cameraModeActive = true
        } else if (cameraModeActive && isOrientationLocked) {
            Log.d(TAG, "[URL检测] 离开拍照页，准备解锁屏幕方向")
            unlockOrientation(reason = "leave-camera-url")
            cameraModeActive = false
        } else {
            Log.d(TAG, "[URL检测] 无需操作 - cameraModeActive=$cameraModeActive, isOrientationLocked=$isOrientationLocked")
        }
    }

    /**
     * 检查系统相机/麦克风权限是否已经授予。
     */
    private fun checkPermissions(): Boolean {
        return requiredPermissions.all { permission ->
            ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED
        }
    }

    /**
     * 请求相机/麦克风权限，如需展示解释弹窗则先给予说明。
     */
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

    /**
     * 授权结果回调：全部通过则加载目标页面，并向 WebView 授权 WebRTC；否则提示用户。
     */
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

    /**
     * 锁定屏幕方向，记录状态并通知前端。
     */
    private fun lockOrientation(orientation: Int, reason: String = "") {
        Log.d(TAG, "[锁定方向] 调用锁定 - 目标方向: ${orientationName(orientation)}, 原因: $reason")
        Log.d(TAG, "[锁定方向] 当前状态 - 已锁定: $isOrientationLocked, 锁定方向: ${orientationName(currentLockedOrientation)}")
        if (isOrientationLocked && currentLockedOrientation == orientation) {
            Log.d(TAG, "[锁定方向] 跳过 - 已经锁定为目标方向")
            return
        }
        requestedOrientation = orientation
        isOrientationLocked = true
        currentLockedOrientation = orientation
        Log.d(TAG, "[锁定方向] ✓ 成功锁定 -> ${orientationName(orientation)}, 原因: $reason")
        dispatchOrientationToWeb()
    }

    /**
     * 解锁屏幕方向，恢复自动旋转能力。
     */
    private fun unlockOrientation(reason: String = "") {
        Log.d(TAG, "[解锁方向] 调用解锁 - 原因: $reason")
        Log.d(TAG, "[解锁方向] 当前状态 - 已锁定: $isOrientationLocked")
        if (!isOrientationLocked) {
            Log.d(TAG, "[解锁方向] 跳过 - 当前未锁定")
            return
        }
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        isOrientationLocked = false
        currentLockedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        Log.d(TAG, "[解锁方向] ✓ 成功解锁 - 原因: $reason, 恢复自动旋转")
        dispatchOrientationToWeb()
    }

    /** 将方向常量转换成可读字符串，仅用于日志。 */
    private fun orientationName(orientation: Int): String = when (orientation) {
        ActivityInfo.SCREEN_ORIENTATION_PORTRAIT -> "PORTRAIT"
        ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE -> "LANDSCAPE"
        else -> "UNSPECIFIED"
    }

    /** 获取当前屏幕方向（1=竖屏，2=横屏，0=未知）。 */
    private fun getCurrentOrientation(): Int {
        return when (resources.configuration.orientation) {
            Configuration.ORIENTATION_PORTRAIT -> 1
            Configuration.ORIENTATION_LANDSCAPE -> 2
            else -> 0
        }
    }

    /**
     * 向前端发送方向变化事件。
     * 如果前端实现了新版本接口 (AndroidCaptureClient)，优先调用；否则回退到旧回调。
     */
    private fun dispatchOrientationToWeb() {
        if (!::webView.isInitialized) {
            Log.d(TAG, "[通知前端] WebView未初始化，跳过")
            return
        }
        val orientation = getCurrentOrientation()
        val locked = if (isOrientationLocked) "true" else "false"
        val lockedOrientation = when (currentLockedOrientation) {
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT -> 1
            ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE -> 2
            else -> 0
        }

        Log.d(TAG, "[通知前端] 准备发送方向变化事件")
        Log.d(TAG, "[通知前端] 参数 - 当前方向: ${orientationName(orientation)}($orientation), 是否锁定: $locked, 锁定方向: $lockedOrientation")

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
            Log.d(TAG, "[通知前端] ✓ JS脚本已执行")
        }
    }

    /**
     * 系统方向变化时同步通知前端。
     *   在锁定竖屏的情况下， 屏幕旋转，  onConfigurationChanged并不会被执行。
     */
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val newOrientation = when (newConfig.orientation) {
            Configuration.ORIENTATION_PORTRAIT -> "竖屏"
            Configuration.ORIENTATION_LANDSCAPE -> "横屏"
            else -> "未知"
        }
        Log.d(TAG, "[系统回调] onConfigurationChanged - 新方向: $newOrientation")
        Log.d(TAG, "[系统回调] 当前锁定状态 - 已锁定: $isOrientationLocked, 锁定方向: ${orientationName(currentLockedOrientation)}")
//
//        dispatchOrientationToWeb()
    }

    /** ActionBar 返回键事件，与物理返回键保持一致。 */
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
     * 物理返回键处理：优先网页后退，若栈为空则先解除锁屏再退出 Activity。
     */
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

    /**
     * 清理 WebView、撤销权限、解除锁屏，避免内存泄漏和状态残留。
     */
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

        /** 进入拍照模式：锁竖屏 + 更新 UI 提示 */
        @JavascriptInterface
        fun enterCameraMode() {
            Log.d(TAG, "[JS调用] enterCameraMode - 前端请求进入拍照模式")
            runOnUiThread {
                cameraModeActive = true
                lockOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT, reason = "js-enter-camera")
                Toast.makeText(this@DynamicCaptureWebViewActivity, "已进入拍照模式，屏幕锁定竖屏", Toast.LENGTH_SHORT).show()
                Log.d(TAG, "[JS调用] enterCameraMode - 处理完成")
            }
        }

        /** 退出拍照模式：解锁屏幕并提示用户 */
        @JavascriptInterface
        fun exitCameraMode() {
            Log.d(TAG, "[JS调用] exitCameraMode - 前端请求退出拍照模式")
            runOnUiThread {
                cameraModeActive = false
                unlockOrientation("js-exit-camera")
                Toast.makeText(this@DynamicCaptureWebViewActivity, "已退出拍照模式，恢复自动旋转", Toast.LENGTH_SHORT).show()
                Log.d(TAG, "[JS调用] exitCameraMode - 处理完成")
            }
        }

        /** 告知原生当前页面状态，作为锁屏/解锁兜底 */
        @JavascriptInterface
        fun notifyPageState(state: String?) {
            Log.d(TAG, "[JS调用] notifyPageState - 前端通知页面状态: $state")
            val pageState = state?.toLowerCase(Locale.ROOT) ?: return
            runOnUiThread {
                when (pageState) {
                    "camera", "capture", "shoot" -> {
                        Log.d(TAG, "[JS调用] notifyPageState - 识别为拍照状态，准备锁定")
                        cameraModeActive = true
                        lockOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT, reason = "js-page-state")
                    }
                    "result", "review", "list", "default" -> {
                        Log.d(TAG, "[JS调用] notifyPageState - 识别为非拍照状态，准备解锁")
                        cameraModeActive = false
                        unlockOrientation("js-page-state")
                    }
                    else -> {
                        Log.d(TAG, "[JS调用] notifyPageState - 未识别的状态: $pageState")
                    }
                }
            }
        }

        /** 获取当前屏幕方向 */
        @JavascriptInterface
        fun getCurrentOrientation(): Int = this@DynamicCaptureWebViewActivity.getCurrentOrientation()

        /** 查询是否锁屏 */
        @JavascriptInterface
        fun isOrientationLocked(): Boolean = isOrientationLocked

        /** 获取锁定方向 */
        @JavascriptInterface
        fun getLockedOrientation(): Int = when (currentLockedOrientation) {
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT -> 1
            ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE -> 2
            else -> 0
        }

        /** 输出调试日志 */
        @JavascriptInterface
        fun log(message: String?) {
            Log.d(TAG, "WebLog: ${message.orEmpty()}")
        }

        /** 显示原生 Toast */
        @JavascriptInterface
        fun showToast(message: String?) {
            runOnUiThread {
                Toast.makeText(this@DynamicCaptureWebViewActivity, message.orEmpty(), Toast.LENGTH_SHORT).show()
            }
        }
    }
}

