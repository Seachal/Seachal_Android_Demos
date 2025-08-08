package com.seachal.seachaltest.tablet

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.util.DisplayMetrics
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.seachal.seachaltest.R
import kotlin.math.roundToInt

/**
 * 简化的平板适配测试页面
 * 
 * 功能说明:
 * 1. 快速验证平板横屏适配是否生效
 * 2. 显示基本的设备信息和适配状态
 * 3. 测试基本的UI组件适配效果
 * 
 * 使用说明:
 * - 在平板横屏模式下运行查看适配效果
 * - 对比手机竖屏模式下的显示差异
 * - 验证设计稿转换比例是否正确
 * 
 * @author Seachal
 * @since 2025-01-22
 */
class SimpleTabletTestActivity : AppCompatActivity() {

    companion object {
        /**
         * 启动简化测试页面
         * @param context 上下文
         */
        fun start(context: Context) {
            val intent = Intent(context, SimpleTabletTestActivity::class.java)
            context.startActivity(intent)
        }
    }

    private lateinit var tvTitle: TextView
    private lateinit var tvDeviceInfo: TextView
    private lateinit var tvAdaptationStatus: TextView
    private lateinit var btnTest1: Button
    private lateinit var btnTest2: Button
    private lateinit var btnBack: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_simple_tablet_test)
        
        initViews()
        setupContent()
        setupButtons()
    }

    /**
     * 初始化视图
     */
    private fun initViews() {
        tvTitle = findViewById(R.id.tv_title)
        tvDeviceInfo = findViewById(R.id.tv_device_info)
        tvAdaptationStatus = findViewById(R.id.tv_adaptation_status)
        btnTest1 = findViewById(R.id.btn_test_1)
        btnTest2 = findViewById(R.id.btn_test_2)
        btnBack = findViewById(R.id.btn_back)
    }

    /**
     * 设置内容
     */
    private fun setupContent() {
        val displayMetrics = resources.displayMetrics
        val configuration = resources.configuration
        
        val screenWidth = displayMetrics.widthPixels
        val screenHeight = displayMetrics.heightPixels
        val density = displayMetrics.density
        val widthDp = (screenWidth / density).roundToInt()
        val heightDp = (screenHeight / density).roundToInt()
        val smallestWidthDp = configuration.smallestScreenWidthDp
        val orientation = if (configuration.orientation == Configuration.ORIENTATION_LANDSCAPE) "横屏" else "竖屏"
        
        // 设置标题
        tvTitle.text = "平板适配测试"
        
        // 设置设备信息
        val deviceInfo = """
            屏幕: ${screenWidth}×${screenHeight}px
            逻辑: ${widthDp}×${heightDp}dp
            密度: ${density}x
            最小宽度: ${smallestWidthDp}dp
            方向: $orientation
        """.trimIndent()
        tvDeviceInfo.text = deviceInfo
        
        // 设置适配状态
        val isTabletLandscape = smallestWidthDp >= 1366 && configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val statusText = if (isTabletLandscape) {
            "✓ 平板横屏适配已启用\n设计稿: 2732px → 1366dp"
        } else {
            "✗ 平板横屏适配未启用\n当前使用默认适配方案"
        }
        tvAdaptationStatus.text = statusText
        
        // 设置状态颜色
        val statusColor = if (isTabletLandscape) {
            resources.getColor(android.R.color.holo_green_dark, null)
        } else {
            resources.getColor(android.R.color.holo_orange_dark, null)
        }
        tvAdaptationStatus.setTextColor(statusColor)
    }

    /**
     * 设置按钮事件
     */
    private fun setupButtons() {
        btnTest1.setOnClickListener {
            Toast.makeText(this, "测试按钮1 - 适配尺寸生效", Toast.LENGTH_SHORT).show()
        }
        
        btnTest2.setOnClickListener {
            Toast.makeText(this, "测试按钮2 - 查看文字大小适配", Toast.LENGTH_SHORT).show()
        }
        
        btnBack.setOnClickListener {
            finish()
        }
    }
}