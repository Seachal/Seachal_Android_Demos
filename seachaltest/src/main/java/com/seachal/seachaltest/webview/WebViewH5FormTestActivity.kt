package com.seachal.seachaltest.webview

import android.annotation.SuppressLint
import android.content.Context
import android.os.Bundle
import android.util.Log
import android.view.MenuItem
import android.webkit.ConsoleMessage
import android.webkit.JavascriptInterface
import android.webkit.JsResult
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.EditText
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.seachal.seachaltest.R

/**
 * WebView H5 网页表单人工测试
 *
 * 默认加载 assets 中「更换银行卡」模拟页，支持切换远程 URL。
 * 原生侧提供一键填充、状态检查、模拟提交，便于手工 QA。
 *
 * @author Seachal
 * @since 2025-06-01
 */
class WebViewH5FormTestActivity : AppCompatActivity() {

    companion object {
        private const val TAG = "WebViewH5FormTest"
        private const val LOCAL_ASSET_URL = "file:///android_asset/bank_card_change_form_test.html"
    }

    private lateinit var webView: WebView
    private lateinit var etRemoteUrl: EditText
    private lateinit var rgLoadMode: RadioGroup
    private lateinit var rbLocal: RadioButton
    private lateinit var rbRemote: RadioButton
    private lateinit var tvTestResult: TextView

    private var pageReady = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_webview_h5_form_test)

        setupActionBar()
        initViews()
        setupWebView()
        setupButtons()
        loadCurrentPage()
    }

    private fun setupActionBar() {
        supportActionBar?.apply {
            title = "WebView H5 表单测试"
            setDisplayHomeAsUpEnabled(true)
            setDisplayShowHomeEnabled(true)
        }
    }

    private fun initViews() {
        webView = findViewById(R.id.webview_h5_form)
        etRemoteUrl = findViewById(R.id.et_remote_url)
        rgLoadMode = findViewById(R.id.rg_load_mode)
        rbLocal = findViewById(R.id.rb_local)
        rbRemote = findViewById(R.id.rb_remote)
        tvTestResult = findViewById(R.id.tv_test_result)
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun setupWebView() {
        webView.apply {
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                allowFileAccess = true
                allowContentAccess = true
                setSupportZoom(true)
                builtInZoomControls = true
                displayZoomControls = false
                useWideViewPort = true
                loadWithOverviewMode = true
                @Suppress("DEPRECATION")
                allowFileAccessFromFileURLs = true
                @Suppress("DEPRECATION")
                allowUniversalAccessFromFileURLs = true
            }

            addJavascriptInterface(FormTestJsInterface(this@WebViewH5FormTestActivity), "FormTestAPI")

            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    pageReady = true
                    Log.d(TAG, "页面加载完成: $url")
                    appendResult("页面已加载: $url")
                }

                @Deprecated("Deprecated in Java")
                override fun onReceivedError(
                    view: WebView?,
                    errorCode: Int,
                    description: String?,
                    failingUrl: String?
                ) {
                    super.onReceivedError(view, errorCode, description, failingUrl)
                    Log.e(TAG, "加载错误: $description, $failingUrl")
                    appendResult("加载错误: $description")
                }
            }

            webChromeClient = object : WebChromeClient() {
                override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean {
                    consoleMessage?.let { msg ->
                        Log.d(TAG, "JS: ${msg.message()} (${msg.sourceId()}:${msg.lineNumber()})")
                    }
                    return true
                }

                override fun onJsAlert(
                    view: WebView?,
                    url: String?,
                    message: String?,
                    result: JsResult?
                ): Boolean {
                    appendResult("JS Alert: $message")
                    result?.confirm()
                    return true
                }
            }
        }
    }

    private fun setupButtons() {
        findViewById<Button>(R.id.btn_load).setOnClickListener { loadCurrentPage() }
        findViewById<Button>(R.id.btn_fill_mock).setOnClickListener {
            runJs("FormTestBridge.fillMockData();") { appendResult("已执行一键填充") }
        }
        findViewById<Button>(R.id.btn_check_state).setOnClickListener { checkFormState() }
        findViewById<Button>(R.id.btn_submit).setOnClickListener { simulateSubmit() }
        findViewById<Button>(R.id.btn_clear).setOnClickListener {
            runJs("FormTestBridge.clearForm();") { appendResult("已清空表单") }
        }
        rgLoadMode.setOnCheckedChangeListener { _, _ ->
            etRemoteUrl.isEnabled = rbRemote.isChecked
        }
        etRemoteUrl.isEnabled = false
    }

    private fun isLocalMode(): Boolean = rbLocal.isChecked

    private fun loadCurrentPage() {
        pageReady = false
        val url = if (isLocalMode()) {
            LOCAL_ASSET_URL
        } else {
            val input = etRemoteUrl.text.toString().trim()
            if (input.isEmpty()) {
                Toast.makeText(this, "请输入远程 URL", Toast.LENGTH_SHORT).show()
                etRemoteUrl.requestFocus()
                return
            }
            processUrl(input)
        }
        appendResult("开始加载: $url")
        webView.loadUrl(url)
    }

    private fun processUrl(url: String): String {
        var processed = url.trim()
        if (!processed.startsWith("http://") && !processed.startsWith("https://")) {
            processed = "https://$processed"
        }
        return processed
    }

    private fun checkFormState() {
        if (!ensureLocalBridge()) return
        runJs("FormTestBridge.getFormState();") { result ->
            val text = unwrapJsResult(result)
            appendResult("表单状态:\n$text")
        }
    }

    private fun simulateSubmit() {
        if (!ensureLocalBridge()) return
        runJs("FormTestBridge.getFormState();") { stateResult ->
            val state = unwrapJsResult(stateResult)
            if (!state.contains("\"submitEnabled\":true")) {
                appendResult("提交按钮未启用，请先填写必填项或一键填充\n$state")
                Toast.makeText(this, "提交按钮未启用", Toast.LENGTH_SHORT).show()
                return@runJs
            }
            runJs("FormTestBridge.clickSubmit();") { submitResult ->
                appendResult("模拟提交结果: ${unwrapJsResult(submitResult)}")
            }
        }
    }

    private fun ensureLocalBridge(): Boolean {
        if (!isLocalMode()) {
            Toast.makeText(this, "远程页面无 FormTestBridge，请使用本地模拟或手填测试", Toast.LENGTH_LONG).show()
            appendResult("提示: 辅助按钮仅对本地 assets 页面有效")
            return false
        }
        if (!pageReady) {
            Toast.makeText(this, "页面尚未加载完成", Toast.LENGTH_SHORT).show()
            return false
        }
        return true
    }

    private fun runJs(script: String, onDone: ((String) -> Unit)? = null) {
        if (!pageReady) {
            Toast.makeText(this, "请等待页面加载完成", Toast.LENGTH_SHORT).show()
            return
        }
        webView.evaluateJavascript(script) { result ->
            onDone?.invoke(result ?: "null")
        }
    }

    private fun unwrapJsResult(raw: String?): String {
        if (raw == null || raw == "null") return ""
        return if (raw.startsWith("\"") && raw.endsWith("\"")) {
            raw.substring(1, raw.length - 1)
                .replace("\\\"", "\"")
                .replace("\\n", "\n")
                .replace("\\\\", "\\")
        } else {
            raw
        }
    }

    fun appendResult(message: String) {
        runOnUiThread {
            val current = tvTestResult.text?.toString().orEmpty()
            val prefix = if (current == "测试结果将显示在这里" || current.isEmpty()) "" else "$current\n\n"
            tvTestResult.text = prefix + message
        }
    }

    fun onFormSubmitted(json: String) {
        Log.d(TAG, "表单提交: $json")
        appendResult("收到 H5 提交回调:\n$json")
        Toast.makeText(this, "表单已提交", Toast.LENGTH_SHORT).show()
    }

    override fun onBackPressed() {
        if (webView.canGoBack()) {
            webView.goBack()
        } else {
            super.onBackPressed()
        }
    }

    override fun onDestroy() {
        webView.destroy()
        super.onDestroy()
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                finish()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    /**
     * H5 表单与 Android 通信接口
     */
    inner class FormTestJsInterface(private val context: Context) {

        @JavascriptInterface
        fun onFormSubmit(json: String) {
            Log.d(TAG, "onFormSubmit: $json")
            (context as WebViewH5FormTestActivity).onFormSubmitted(json)
        }

        @JavascriptInterface
        fun showToast(message: String) {
            runOnUiThread {
                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            }
        }
    }
}
