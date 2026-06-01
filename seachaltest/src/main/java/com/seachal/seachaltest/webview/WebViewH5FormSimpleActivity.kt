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
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.seachal.seachaltest.R

/**
 * WebView H5 表单测试 - 简洁版
 *
 * 仅保留 ActionBar 标题，内容区全屏 WebView，默认加载更换银行卡模拟页。
 * 完整版（URL 切换、一键填充等）见 [WebViewH5FormTestActivity]。
 *
 * @author Seachal
 * @since 2025-06-01
 */
class WebViewH5FormSimpleActivity : AppCompatActivity() {

    companion object {
        private const val TAG = "WebViewH5FormSimple"
        const val EXTRA_URL = "extra_url"
        private const val DEFAULT_ASSET_URL = "file:///android_asset/bank_card_change_form_test.html"
    }

    private lateinit var webView: WebView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_webview_h5_form_simple)

        supportActionBar?.apply {
            title = "更换银行卡"
            setDisplayHomeAsUpEnabled(true)
            setDisplayShowHomeEnabled(true)
        }

        webView = findViewById(R.id.webview_h5_form_simple)
        setupWebView()
        webView.loadUrl(intent.getStringExtra(EXTRA_URL) ?: DEFAULT_ASSET_URL)
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun setupWebView() {
        webView.apply {
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                allowFileAccess = true
                allowContentAccess = true
                useWideViewPort = true
                loadWithOverviewMode = true
                @Suppress("DEPRECATION")
                allowFileAccessFromFileURLs = true
                @Suppress("DEPRECATION")
                allowUniversalAccessFromFileURLs = true
            }

            addJavascriptInterface(FormTestJsInterface(this@WebViewH5FormSimpleActivity), "FormTestAPI")

            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    Log.d(TAG, "页面加载完成: $url")
                }
            }

            webChromeClient = object : WebChromeClient() {
                override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean {
                    consoleMessage?.let {
                        Log.d(TAG, "JS: ${it.message()}")
                    }
                    return true
                }

                override fun onJsAlert(
                    view: WebView?,
                    url: String?,
                    message: String?,
                    result: JsResult?
                ): Boolean {
                    result?.confirm()
                    return true
                }
            }
        }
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
        if (item.itemId == android.R.id.home) {
            finish()
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    inner class FormTestJsInterface(private val context: Context) {

        @JavascriptInterface
        fun onFormSubmit(json: String) {
            Log.d(TAG, "onFormSubmit: $json")
            runOnUiThread {
                Toast.makeText(context, "表单已提交", Toast.LENGTH_SHORT).show()
            }
        }

        @JavascriptInterface
        fun showToast(message: String) {
            runOnUiThread {
                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            }
        }
    }
}
