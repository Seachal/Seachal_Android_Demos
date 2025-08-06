package com.seachal.seachaltest.webview

import android.content.Intent
import android.os.Bundle
import android.view.MenuItem
import android.widget.Button
import android.widget.EditText
import android.widget.RadioButton
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.seachal.seachaltest.R

/**
 * URL 输入界面
 * 
 * 本活动提供一个简洁的输入界面，用户可以：
 * 1. 输入想要访问的网址
 * 2. 提供常用网站的快捷按钮
 * 3. 验证 URL 格式
 * 4. 跳转到全屏 WebView 界面
 * 
 * 功能特点：
 * - 智能 URL 补全（自动添加 http/https 前缀）
 * - 输入验证（检查 URL 格式合法性）
 * - 历史记录支持（记住最近访问的网址）
 * - 快捷网站按钮（预设常用网站）
 * - Material Design 界面设计
 * 
 * @author Seachal
 * @since 2025-01-27
 */
class UrlInputActivity : AppCompatActivity() {
    
    private lateinit var etUrl: EditText
    private lateinit var btnGo: Button
    private lateinit var btnBaidu: Button
    private lateinit var btnGoogle: Button
    private lateinit var btnGithub: Button
    private lateinit var btnStackOverflow: Button
    private lateinit var radioFullScreen: RadioButton
    private lateinit var radioStandard: RadioButton
    private lateinit var radioMinimal: RadioButton
    
    companion object {
        const val EXTRA_URL = "extra_url"
        
        // 预设的常用网站
        private const val URL_BAIDU = "https://www.baidu.com"
        private const val URL_GOOGLE = "https://www.google.com"
        private const val URL_GITHUB = "https://www.github.com"
        private const val URL_STACKOVERFLOW = "https://stackoverflow.com"
        
        // URL 正则表达式
        private val URL_PATTERN = Regex(
            "^(https?://)?" +
            "((([a-z\\d]([a-z\\d-]*[a-z\\d])*)\\.)*[a-z]{2,}|" +
            "((\\d{1,3}\\.){3}\\d{1,3}))" +
            "(:\\d+)?(/[-a-z\\d%_.~+]*)*" +
            "(\\?[;&a-z\\d%_.~+=-]*)?" +
            "(#[-a-z\\d_]*)?$",
            RegexOption.IGNORE_CASE
        )
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_url_input)
        
        setupActionBar()
        initViews()
        setupListeners()
        loadLastUrl()
    }
    
    /**
     * 设置标题栏
     */
    private fun setupActionBar() {
        supportActionBar?.apply {
            title = "输入网址"
            subtitle = "输入要访问的网址，点击浏览按钮进入全屏模式"
            setDisplayHomeAsUpEnabled(true)
            setDisplayShowHomeEnabled(true)
        }
    }
    
    /**
     * 初始化视图
     */
    private fun initViews() {
        etUrl = findViewById(R.id.et_url)
        btnGo = findViewById(R.id.btn_go)
        btnBaidu = findViewById(R.id.btn_baidu)
        btnGoogle = findViewById(R.id.btn_google)
        btnGithub = findViewById(R.id.btn_github)
        btnStackOverflow = findViewById(R.id.btn_stackoverflow)
        radioFullScreen = findViewById(R.id.radio_fullscreen)
        radioStandard = findViewById(R.id.radio_standard)
        radioMinimal = findViewById(R.id.radio_minimal)
        
        // 设置默认的提示文本
        etUrl.hint = "请输入网址，如: www.example.com"
        
        // 设置默认选择极简模式
        radioMinimal.isChecked = true
    }
    
    /**
     * 设置事件监听器
     */
    private fun setupListeners() {
        // 浏览按钮点击事件
        btnGo.setOnClickListener {
            val inputUrl = etUrl.text.toString().trim()
            if (inputUrl.isEmpty()) {
                showToast("请输入网址")
                etUrl.requestFocus()
                return@setOnClickListener
            }
            
            val finalUrl = processUrl(inputUrl)
            if (isValidUrl(finalUrl)) {
                saveLastUrl(finalUrl)
                openWebView(finalUrl)
            } else {
                showToast("请输入有效的网址")
                etUrl.selectAll()
            }
        }
        
        // 快捷网站按钮事件
        btnBaidu.setOnClickListener { openWebView(URL_BAIDU) }
        btnGoogle.setOnClickListener { openWebView(URL_GOOGLE) }
        btnGithub.setOnClickListener { openWebView(URL_GITHUB) }
        btnStackOverflow.setOnClickListener { openWebView(URL_STACKOVERFLOW) }
        
        // EditText 监听器 - 按回车键自动浏览
        etUrl.setOnEditorActionListener { _, _, _ ->
            btnGo.performClick()
            true
        }
        
        // EditText 文本变化监听 - 实时验证
        etUrl.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: android.text.Editable?) {
                val text = s.toString().trim()
                btnGo.isEnabled = text.isNotEmpty()
                
                // 实时显示处理后的 URL 预览
                if (text.isNotEmpty()) {
                    val processedUrl = processUrl(text)
                    if (processedUrl != text) {
                        etUrl.hint = "将访问: $processedUrl"
                    } else {
                        etUrl.hint = "请输入网址，如: www.example.com"
                    }
                }
            }
        })
    }
    
    /**
     * 处理 URL - 自动添加协议前缀
     */
    private fun processUrl(url: String): String {
        var processedUrl = url.trim()
        
        // 如果没有协议前缀，自动添加 https://
        if (!processedUrl.startsWith("http://") && !processedUrl.startsWith("https://")) {
            processedUrl = "https://$processedUrl"
        }
        
        return processedUrl
    }
    
    /**
     * 验证 URL 格式
     */
    private fun isValidUrl(url: String): Boolean {
        return URL_PATTERN.matches(url)
    }
    
    /**
     * 根据选择的模式打开 WebView
     */
    private fun openWebView(url: String) {
        when {
            radioFullScreen.isChecked -> openFullScreenWebView(url)
            radioStandard.isChecked -> openStandardWebView(url)
            radioMinimal.isChecked -> openMinimalWebView(url)
            else -> openMinimalWebView(url) // 默认使用极简模式
        }
    }
    
    /**
     * 打开全屏 WebView
     */
    private fun openFullScreenWebView(url: String) {
        val intent = Intent(this, FullScreenWebViewActivity::class.java).apply {
            putExtra(EXTRA_URL, url)
        }
        startActivity(intent)
    }
    
    /**
     * 打开标准 WebView
     */
    private fun openStandardWebView(url: String) {
        val intent = Intent(this, StandardWebViewActivity::class.java).apply {
            putExtra(EXTRA_URL, url)
        }
        startActivity(intent)
    }
    
    /**
     * 打开极简 WebView
     */
    private fun openMinimalWebView(url: String) {
        val intent = Intent(this, MinimalWebViewActivity::class.java).apply {
            putExtra(EXTRA_URL, url)
        }
        startActivity(intent)
    }
    
    /**
     * 保存最后访问的 URL
     */
    private fun saveLastUrl(url: String) {
        val sharedPref = getSharedPreferences("webview_prefs", MODE_PRIVATE)
        sharedPref.edit().putString("last_url", url).apply()
    }
    
    /**
     * 加载最后访问的 URL
     */
    private fun loadLastUrl() {
        val sharedPref = getSharedPreferences("webview_prefs", MODE_PRIVATE)
        val lastUrl = sharedPref.getString("last_url", "")
        if (!lastUrl.isNullOrEmpty()) {
            etUrl.setText(lastUrl)
            etUrl.setSelection(lastUrl.length) // 将光标移到末尾
        }
    }
    
    /**
     * 显示提示信息
     */
    private fun showToast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
    
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                onBackPressed()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
    
    override fun onResume() {
        super.onResume()
        // 回到界面时，聚焦到输入框
        etUrl.requestFocus()
    }
}