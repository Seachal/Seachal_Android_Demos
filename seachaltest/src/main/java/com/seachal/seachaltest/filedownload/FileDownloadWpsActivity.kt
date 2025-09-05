package com.seachal.seachaltest.filedownload

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.seachal.seachaltest.R
import kotlinx.coroutines.launch

/**
 * 文件下载和 WPS 打开功能演示 Activity
 * 
 * 功能包括：
 * 1. 从 Assets 模拟下载压缩文件到外部存储
 * 2. 使用 WPS 应用打开压缩文件
 * 3. 检查 WPS 应用安装情况
 * 4. 文件管理（删除、清空等）
 * 
 * @author Seachal
 * @date 2024-12-19
 */
class FileDownloadWpsActivity : AppCompatActivity() {
    
    companion object {
        private const val TAG = "FileDownloadWpsActivity"
        private const val PERMISSION_REQUEST_CODE = 1001
        
        // 测试文件名
        private const val TEST_FILE_NAME = "北京师范大学实验华夏女子中学2024-2025学年八年级上学期学业评价数学试卷.zip"
    }
    
    // UI 组件
    private lateinit var tvTitle: TextView
    private lateinit var tvFileInfo: TextView
    private lateinit var tvWpsStatus: TextView
    private lateinit var tvDownloadStatus: TextView
    private lateinit var progressBar: ProgressBar
    private lateinit var btnCheckWps: Button
    private lateinit var btnDownload: Button
    private lateinit var btnOpenWithWps: Button
    private lateinit var btnOpenWithSystem: Button
    private lateinit var btnOpenWithChooser: Button
    private lateinit var btnDeleteFile: Button
    private lateinit var btnClearDirectory: Button
    private lateinit var spinnerWpsApps: Spinner
    private lateinit var scrollView: ScrollView
    
    // 功能组件
    private lateinit var fileDownloadManager: FileDownloadManager
    private lateinit var wpsAppLauncher: WpsAppLauncher
    
    // 数据
    private var downloadedFilePath: String? = null
    private var wpsApps: List<WpsAppLauncher.WpsAppInfo> = emptyList()
    private var selectedWpsPackage: String? = null
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_file_download_wps)
        
        initViews()
        initComponents()
        initListeners()
        checkPermissions()
    }
    
    /**
     * 初始化视图组件
     */
    private fun initViews() {
        tvTitle = findViewById(R.id.tv_title)
        tvFileInfo = findViewById(R.id.tv_file_info)
        tvWpsStatus = findViewById(R.id.tv_wps_status)
        tvDownloadStatus = findViewById(R.id.tv_download_status)
        progressBar = findViewById(R.id.progress_bar)
        btnCheckWps = findViewById(R.id.btn_check_wps)
        btnDownload = findViewById(R.id.btn_download)
        btnOpenWithWps = findViewById(R.id.btn_open_with_wps)
        btnOpenWithSystem = findViewById(R.id.btn_open_with_system)
        btnOpenWithChooser = findViewById(R.id.btn_open_with_chooser)
        btnDeleteFile = findViewById(R.id.btn_delete_file)
        btnClearDirectory = findViewById(R.id.btn_clear_directory)
        spinnerWpsApps = findViewById(R.id.spinner_wps_apps)
        scrollView = findViewById(R.id.scroll_view)
        
        // 设置文件信息
        tvFileInfo.text = "测试文件: $TEST_FILE_NAME"
    }
    
    /**
     * 初始化功能组件
     */
    private fun initComponents() {
        fileDownloadManager = FileDownloadManager(this)
        wpsAppLauncher = WpsAppLauncher(this)
    }
    
    /**
     * 初始化监听器
     */
    private fun initListeners() {
        btnCheckWps.setOnClickListener { checkWpsApps() }
        btnDownload.setOnClickListener { downloadFile() }
        btnOpenWithWps.setOnClickListener { openWithWps() }
        btnOpenWithSystem.setOnClickListener { openWithSystem() }
        btnOpenWithChooser.setOnClickListener { openWithChooser() }
        btnDeleteFile.setOnClickListener { deleteFile() }
        btnClearDirectory.setOnClickListener { clearDirectory() }
        
        // Spinner 选择监听
        spinnerWpsApps.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: android.view.View?, position: Int, id: Long) {
                if (wpsApps.isNotEmpty() && position < wpsApps.size) {
                    selectedWpsPackage = wpsApps[position].packageName
                }
            }
            
            override fun onNothingSelected(parent: AdapterView<*>?) {
                selectedWpsPackage = null
            }
        }
    }
    
    /**
     * 检查权限
     */
    private fun checkPermissions() {
        val permissions = arrayOf(
            Manifest.permission.WRITE_EXTERNAL_STORAGE,
            Manifest.permission.READ_EXTERNAL_STORAGE
        )
        
        val needRequestPermissions = permissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        
        if (needRequestPermissions.isNotEmpty()) {
            ActivityCompat.requestPermissions(
                this,
                needRequestPermissions.toTypedArray(),
                PERMISSION_REQUEST_CODE
            )
        } else {
            onPermissionsGranted()
        }
    }
    
    /**
     * 权限授予后的处理
     */
    private fun onPermissionsGranted() {
        // 检查 WPS 应用
        checkWpsApps()
        
        // 检查文件是否已下载
        checkDownloadedFile()
    }
    
    /**
     * 检查 WPS 应用安装情况
     */
    private fun checkWpsApps() {
        wpsApps = wpsAppLauncher.checkWpsAppsInstallation()
        
        val installedApps = wpsApps.filter { it.isInstalled }
        val statusText = if (installedApps.isNotEmpty()) {
            "✅ 检测到 ${installedApps.size} 个 WPS 应用:\n" +
                    installedApps.joinToString("\n") { "• ${it.appName}" }
        } else {
            "❌ 未检测到 WPS 应用\n\n支持的 WPS 应用包名:\n" +
                    wpsApps.joinToString("\n") { "• ${it.packageName}" }
        }
        
        tvWpsStatus.text = statusText
        
        // 更新 Spinner
        updateWpsSpinner()
        
        // 更新按钮状态
        updateButtonStates()
    }
    
    /**
     * 更新 WPS 应用选择器
     */
    private fun updateWpsSpinner() {
        val installedApps = wpsApps.filter { it.isInstalled }
        
        if (installedApps.isNotEmpty()) {
            val adapter = ArrayAdapter(
                this,
                android.R.layout.simple_spinner_item,
                installedApps.map { it.appName }
            )
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            spinnerWpsApps.adapter = adapter
            spinnerWpsApps.visibility = android.view.View.VISIBLE
            
            // 默认选择第一个
            if (installedApps.isNotEmpty()) {
                selectedWpsPackage = installedApps[0].packageName
            }
        } else {
            spinnerWpsApps.visibility = android.view.View.GONE
        }
    }
    
    /**
     * 检查文件是否已下载
     */
    private fun checkDownloadedFile() {
        downloadedFilePath = fileDownloadManager.getDownloadedFilePath(TEST_FILE_NAME)
        updateDownloadStatus()
        updateButtonStates()
    }
    
    /**
     * 更新下载状态显示
     */
    private fun updateDownloadStatus() {
        val statusText = if (downloadedFilePath != null) {
            "✅ 文件已下载\n路径: $downloadedFilePath"
        } else {
            "⏳ 文件尚未下载\n下载目录: ${fileDownloadManager.getDownloadDirectoryPath()}"
        }
        
        tvDownloadStatus.text = statusText
    }
    
    /**
     * 更新按钮状态
     */
    private fun updateButtonStates() {
        val hasDownloadedFile = downloadedFilePath != null
        val hasWpsApps = wpsApps.any { it.isInstalled }
        
        btnOpenWithWps.isEnabled = hasDownloadedFile && hasWpsApps
        btnOpenWithSystem.isEnabled = hasDownloadedFile
        btnOpenWithChooser.isEnabled = hasDownloadedFile
        btnDeleteFile.isEnabled = hasDownloadedFile
    }
    
    /**
     * 下载文件
     */
    private fun downloadFile() {
        btnDownload.isEnabled = false
        progressBar.visibility = android.view.View.VISIBLE
        progressBar.progress = 0
        
        lifecycleScope.launch {
            try {
                val filePath = fileDownloadManager.downloadFileFromAssets(
                    TEST_FILE_NAME,
                    object : FileDownloadManager.DownloadListener {
                        override fun onDownloadStart() {
                            runOnUiThread {
                                tvDownloadStatus.text = "🚀 开始下载..."
                            }
                        }
                        
                        override fun onDownloadProgress(progress: Int) {
                            runOnUiThread {
                                progressBar.progress = progress
                                tvDownloadStatus.text = "📥 下载中... $progress%"
                            }
                        }
                        
                        override fun onDownloadSuccess(filePath: String) {
                            runOnUiThread {
                                downloadedFilePath = filePath
                                updateDownloadStatus()
                                updateButtonStates()
                                progressBar.visibility = android.view.View.GONE
                                btnDownload.isEnabled = true
                                
                                Toast.makeText(
                                    this@FileDownloadWpsActivity,
                                    "下载完成！",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                        
                        override fun onDownloadError(error: String) {
                            runOnUiThread {
                                tvDownloadStatus.text = "❌ 下载失败: $error"
                                progressBar.visibility = android.view.View.GONE
                                btnDownload.isEnabled = true
                                
                                Toast.makeText(
                                    this@FileDownloadWpsActivity,
                                    "下载失败: $error",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    }
                )
            } catch (e: Exception) {
                runOnUiThread {
                    tvDownloadStatus.text = "❌ 下载异常: ${e.message}"
                    progressBar.visibility = android.view.View.GONE
                    btnDownload.isEnabled = true
                    
                    Toast.makeText(
                        this@FileDownloadWpsActivity,
                        "下载异常: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }
    
    /**
     * 使用 WPS 打开文件
     */
    private fun openWithWps() {
        downloadedFilePath?.let { filePath ->
            val success = wpsAppLauncher.openFileWithWps(filePath, selectedWpsPackage)
            if (success) {
                Toast.makeText(this, "正在启动 WPS...", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "启动 WPS 失败", Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    /**
     * 使用系统默认应用打开文件
     */
    private fun openWithSystem() {
        downloadedFilePath?.let { filePath ->
            val success = wpsAppLauncher.openFileWithSystemDefault(filePath)
            if (success) {
                Toast.makeText(this, "正在打开文件...", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "打开文件失败", Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    /**
     * 显示应用选择器打开文件
     */
    private fun openWithChooser() {
        downloadedFilePath?.let { filePath ->
            val success = wpsAppLauncher.openFileWithChooser(filePath, "选择应用打开压缩文件")
            if (!success) {
                Toast.makeText(this, "打开文件失败", Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    /**
     * 删除文件
     */
    private fun deleteFile() {
        val success = fileDownloadManager.deleteDownloadedFile(TEST_FILE_NAME)
        if (success) {
            downloadedFilePath = null
            updateDownloadStatus()
            updateButtonStates()
            Toast.makeText(this, "文件已删除", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "删除文件失败", Toast.LENGTH_SHORT).show()
        }
    }
    
    /**
     * 清空下载目录
     */
    private fun clearDirectory() {
        val success = fileDownloadManager.clearDownloadDirectory()
        if (success) {
            downloadedFilePath = null
            updateDownloadStatus()
            updateButtonStates()
            Toast.makeText(this, "下载目录已清空", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "清空目录失败", Toast.LENGTH_SHORT).show()
        }
    }
    
    /**
     * 权限请求结果处理
     */
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        
        if (requestCode == PERMISSION_REQUEST_CODE) {
            val allGranted = grantResults.all { it == PackageManager.PERMISSION_GRANTED }
            if (allGranted) {
                onPermissionsGranted()
                Toast.makeText(this, "权限已获取", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "需要存储权限才能使用此功能", Toast.LENGTH_LONG).show()
            }
        }
    }
}


