package com.seachal.seachaltest.tablet

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.util.DisplayMetrics
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.seachal.seachaltest.R
import kotlin.math.roundToInt

/**
 * 平板横屏适配测试页面
 * 
 * 功能说明:
 * 1. 测试基于2732px设计稿的平板横屏适配效果
 * 2. 展示不同尺寸组件在平板上的适配情况
 * 3. 验证文字大小、间距、布局的适配效果
 * 4. 提供设备信息显示和适配参数对比
 * 
 * 设计规格:
 * - 设计稿基准: 2732px (横屏宽度)
 * - 适配目标: sw1366dp-land
 * - 转换公式: dp = px * 1366 / 2732 = px * 0.5
 * 
 * @author Seachal
 * @since 2025-01-22
 */
class TabletAdaptationTestActivity : AppCompatActivity() {

    companion object {
        /**
         * 启动平板适配测试页面
         * @param context 上下文
         */
        fun start(context: Context) {
            val intent = Intent(context, TabletAdaptationTestActivity::class.java)
            context.startActivity(intent)
        }
    }

    // UI组件
    private lateinit var tvDeviceInfo: TextView
    private lateinit var tvAdaptationInfo: TextView
    private lateinit var scrollView: ScrollView
    private lateinit var rvTestItems: RecyclerView
    private lateinit var btnTestDialog: Button
    private lateinit var btnTestToast: Button

    // 测试数据
    private val testItems = mutableListOf<TestItem>()
    private lateinit var adapter: TestAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_tablet_adaptation_test)
        
        initViews()
        setupDeviceInfo()
        setupTestData()
        setupRecyclerView()
        setupButtons()
    }

    /**
     * 初始化视图组件
     */
    private fun initViews() {
        tvDeviceInfo = findViewById(R.id.tv_device_info)
        tvAdaptationInfo = findViewById(R.id.tv_adaptation_info)
        scrollView = findViewById(R.id.scroll_view)
        rvTestItems = findViewById(R.id.rv_test_items)
        btnTestDialog = findViewById(R.id.btn_test_dialog)
        btnTestToast = findViewById(R.id.btn_test_toast)
    }

    /**
     * 设置设备信息显示
     */
    private fun setupDeviceInfo() {
        val displayMetrics = resources.displayMetrics
        val configuration = resources.configuration
        
        val screenWidth = displayMetrics.widthPixels
        val screenHeight = displayMetrics.heightPixels
        val density = displayMetrics.density
        val densityDpi = displayMetrics.densityDpi
        val widthDp = (screenWidth / density).roundToInt()
        val heightDp = (screenHeight / density).roundToInt()
        val smallestWidthDp = configuration.smallestScreenWidthDp
        val orientation = if (configuration.orientation == Configuration.ORIENTATION_LANDSCAPE) "横屏" else "竖屏"
        
        val deviceInfo = """
            设备信息:
            • 屏幕尺寸: ${screenWidth}x${screenHeight} px
            • 屏幕密度: ${density}x (${densityDpi} dpi)
            • 逻辑尺寸: ${widthDp}x${heightDp} dp
            • 最小宽度: ${smallestWidthDp} dp
            • 当前方向: $orientation
            
            适配信息:
            • 设计稿基准: 2732px (横屏)
            • 适配资源: values-sw1366dp-land
            • 转换比例: 1px = 0.5dp
            • 是否匹配: ${if (smallestWidthDp >= 1366 && configuration.orientation == Configuration.ORIENTATION_LANDSCAPE) "✓ 已适配" else "✗ 未适配"}
        """.trimIndent()
        
        tvDeviceInfo.text = deviceInfo
        
        // 设置适配状态指示
        val adaptationStatus = if (smallestWidthDp >= 1366 && configuration.orientation == Configuration.ORIENTATION_LANDSCAPE) {
            "当前设备已启用平板横屏适配方案"
        } else {
            "当前设备未启用平板横屏适配 (需要 sw >= 1366dp 且横屏)"
        }
        
        tvAdaptationInfo.text = adaptationStatus
        tvAdaptationInfo.setTextColor(
            if (smallestWidthDp >= 1366 && configuration.orientation == Configuration.ORIENTATION_LANDSCAPE) {
                ContextCompat.getColor(this, android.R.color.holo_green_dark)
            } else {
                ContextCompat.getColor(this, android.R.color.holo_orange_dark)
            }
        )
    }

    /**
     * 准备测试数据
     */
    private fun setupTestData() {
        testItems.clear()
        
        // 添加不同类型的测试项目
        testItems.addAll(listOf(
            TestItem("超小组件", "4px → 2dp", TestType.COMPONENT_TINY),
            TestItem("小组件", "16px → 8dp", TestType.COMPONENT_SMALL),
            TestItem("中等组件", "32px → 16dp", TestType.COMPONENT_MEDIUM),
            TestItem("大组件", "64px → 32dp", TestType.COMPONENT_LARGE),
            TestItem("超大组件", "128px → 64dp", TestType.COMPONENT_XLARGE),
            
            TestItem("小间距", "8px → 4dp", TestType.SPACING_SMALL),
            TestItem("标准间距", "16px → 8dp", TestType.SPACING_NORMAL),
            TestItem("大间距", "32px → 16dp", TestType.SPACING_LARGE),
            TestItem("超大间距", "64px → 32dp", TestType.SPACING_XLARGE),
            
            TestItem("小文字", "24px → 12sp", TestType.TEXT_SMALL),
            TestItem("正文", "32px → 16sp", TestType.TEXT_BODY),
            TestItem("标题", "48px → 24sp", TestType.TEXT_TITLE),
            TestItem("大标题", "72px → 36sp", TestType.TEXT_LARGE),
            
            TestItem("卡片容器", "600px → 300dp", TestType.CONTAINER_CARD),
            TestItem("内容容器", "1000px → 500dp", TestType.CONTAINER_CONTENT),
            TestItem("全屏容器", "2000px → 1000dp", TestType.CONTAINER_FULLSCREEN)
        ))
    }

    /**
     * 设置RecyclerView
     */
    private fun setupRecyclerView() {
        adapter = TestAdapter(testItems)
        rvTestItems.adapter = adapter
        rvTestItems.layoutManager = GridLayoutManager(this, 2) // 平板使用2列布局
    }

    /**
     * 设置按钮事件
     */
    private fun setupButtons() {
        btnTestDialog.setOnClickListener {
            showTestDialog()
        }
        
        btnTestToast.setOnClickListener {
            Toast.makeText(this, "平板适配测试 Toast", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * 显示测试对话框
     */
    private fun showTestDialog() {
        val dialog = androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("平板适配测试对话框")
            .setMessage("这是一个测试对话框，用于验证平板横屏模式下的对话框显示效果。\n\n设计稿尺寸会按照 2732px → 1366dp 的比例进行适配。")
            .setPositiveButton("确定") { dialog, _ ->
                dialog.dismiss()
            }
            .setNegativeButton("取消") { dialog, _ ->
                dialog.dismiss()
            }
            .create()
        
        dialog.show()
        
        // 设置对话框宽度（平板适配）
        dialog.window?.setLayout(
            resources.getDimensionPixelSize(R.dimen.tablet_dialog_width),
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }
}

/**
 * 测试项目数据类
 */
data class TestItem(
    val title: String,
    val description: String,
    val type: TestType
)

/**
 * 测试类型枚举
 */
enum class TestType {
    COMPONENT_TINY,      // 超小组件
    COMPONENT_SMALL,     // 小组件
    COMPONENT_MEDIUM,    // 中等组件
    COMPONENT_LARGE,     // 大组件
    COMPONENT_XLARGE,    // 超大组件
    
    SPACING_SMALL,       // 小间距
    SPACING_NORMAL,      // 标准间距
    SPACING_LARGE,       // 大间距
    SPACING_XLARGE,      // 超大间距
    
    TEXT_SMALL,          // 小文字
    TEXT_BODY,           // 正文
    TEXT_TITLE,          // 标题
    TEXT_LARGE,          // 大标题
    
    CONTAINER_CARD,      // 卡片容器
    CONTAINER_CONTENT,   // 内容容器
    CONTAINER_FULLSCREEN // 全屏容器
}

/**
 * 测试项目适配器
 */
class TestAdapter(private val items: List<TestItem>) : RecyclerView.Adapter<TestAdapter.ViewHolder>() {

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val container: View = itemView.findViewById(R.id.container)
        val tvTitle: TextView = itemView.findViewById(R.id.tv_title)
        val tvDescription: TextView = itemView.findViewById(R.id.tv_description)
        val viewSample: View = itemView.findViewById(R.id.view_sample)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = View.inflate(parent.context, R.layout.item_tablet_test, null)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        
        holder.tvTitle.text = item.title
        holder.tvDescription.text = item.description
        
        // 根据测试类型设置示例样式
        when (item.type) {
            TestType.COMPONENT_TINY -> {
                holder.viewSample.layoutParams.width = holder.itemView.context.resources.getDimensionPixelSize(R.dimen.dp_px_4)
                holder.viewSample.layoutParams.height = holder.itemView.context.resources.getDimensionPixelSize(R.dimen.dp_px_4)
                holder.viewSample.setBackgroundColor(ContextCompat.getColor(holder.itemView.context, android.R.color.holo_red_light))
            }
            TestType.COMPONENT_SMALL -> {
                holder.viewSample.layoutParams.width = holder.itemView.context.resources.getDimensionPixelSize(R.dimen.dp_px_16)
                holder.viewSample.layoutParams.height = holder.itemView.context.resources.getDimensionPixelSize(R.dimen.dp_px_16)
                holder.viewSample.setBackgroundColor(ContextCompat.getColor(holder.itemView.context, android.R.color.holo_orange_light))
            }
            TestType.COMPONENT_MEDIUM -> {
                holder.viewSample.layoutParams.width = holder.itemView.context.resources.getDimensionPixelSize(R.dimen.dp_px_32)
                holder.viewSample.layoutParams.height = holder.itemView.context.resources.getDimensionPixelSize(R.dimen.dp_px_32)
                holder.viewSample.setBackgroundColor(ContextCompat.getColor(holder.itemView.context, android.R.color.holo_green_light))
            }
            TestType.COMPONENT_LARGE -> {
                holder.viewSample.layoutParams.width = holder.itemView.context.resources.getDimensionPixelSize(R.dimen.dp_px_64)
                holder.viewSample.layoutParams.height = holder.itemView.context.resources.getDimensionPixelSize(R.dimen.dp_px_64)
                holder.viewSample.setBackgroundColor(ContextCompat.getColor(holder.itemView.context, android.R.color.holo_blue_light))
            }
            TestType.COMPONENT_XLARGE -> {
                holder.viewSample.layoutParams.width = holder.itemView.context.resources.getDimensionPixelSize(R.dimen.dp_px_128)
                holder.viewSample.layoutParams.height = holder.itemView.context.resources.getDimensionPixelSize(R.dimen.dp_px_64)
                holder.viewSample.setBackgroundColor(ContextCompat.getColor(holder.itemView.context, android.R.color.holo_purple))
            }
            
            TestType.SPACING_SMALL -> {
                holder.container.setPadding(
                    holder.itemView.context.resources.getDimensionPixelSize(R.dimen.dp_px_8),
                    holder.itemView.context.resources.getDimensionPixelSize(R.dimen.dp_px_8),
                    holder.itemView.context.resources.getDimensionPixelSize(R.dimen.dp_px_8),
                    holder.itemView.context.resources.getDimensionPixelSize(R.dimen.dp_px_8)
                )
                holder.viewSample.layoutParams.width = holder.itemView.context.resources.getDimensionPixelSize(R.dimen.dp_px_24)
                holder.viewSample.layoutParams.height = holder.itemView.context.resources.getDimensionPixelSize(R.dimen.dp_px_24)
                holder.viewSample.setBackgroundColor(ContextCompat.getColor(holder.itemView.context, android.R.color.darker_gray))
            }
            TestType.SPACING_NORMAL -> {
                holder.container.setPadding(
                    holder.itemView.context.resources.getDimensionPixelSize(R.dimen.dp_px_16),
                    holder.itemView.context.resources.getDimensionPixelSize(R.dimen.dp_px_16),
                    holder.itemView.context.resources.getDimensionPixelSize(R.dimen.dp_px_16),
                    holder.itemView.context.resources.getDimensionPixelSize(R.dimen.dp_px_16)
                )
                holder.viewSample.layoutParams.width = holder.itemView.context.resources.getDimensionPixelSize(R.dimen.dp_px_24)
                holder.viewSample.layoutParams.height = holder.itemView.context.resources.getDimensionPixelSize(R.dimen.dp_px_24)
                holder.viewSample.setBackgroundColor(ContextCompat.getColor(holder.itemView.context, android.R.color.darker_gray))
            }
            TestType.SPACING_LARGE -> {
                holder.container.setPadding(
                    holder.itemView.context.resources.getDimensionPixelSize(R.dimen.dp_px_32),
                    holder.itemView.context.resources.getDimensionPixelSize(R.dimen.dp_px_32),
                    holder.itemView.context.resources.getDimensionPixelSize(R.dimen.dp_px_32),
                    holder.itemView.context.resources.getDimensionPixelSize(R.dimen.dp_px_32)
                )
                holder.viewSample.layoutParams.width = holder.itemView.context.resources.getDimensionPixelSize(R.dimen.dp_px_24)
                holder.viewSample.layoutParams.height = holder.itemView.context.resources.getDimensionPixelSize(R.dimen.dp_px_24)
                holder.viewSample.setBackgroundColor(ContextCompat.getColor(holder.itemView.context, android.R.color.darker_gray))
            }
            TestType.SPACING_XLARGE -> {
                holder.container.setPadding(
                    holder.itemView.context.resources.getDimensionPixelSize(R.dimen.dp_px_64),
                    holder.itemView.context.resources.getDimensionPixelSize(R.dimen.dp_px_64),
                    holder.itemView.context.resources.getDimensionPixelSize(R.dimen.dp_px_64),
                    holder.itemView.context.resources.getDimensionPixelSize(R.dimen.dp_px_64)
                )
                holder.viewSample.layoutParams.width = holder.itemView.context.resources.getDimensionPixelSize(R.dimen.dp_px_24)
                holder.viewSample.layoutParams.height = holder.itemView.context.resources.getDimensionPixelSize(R.dimen.dp_px_24)
                holder.viewSample.setBackgroundColor(ContextCompat.getColor(holder.itemView.context, android.R.color.darker_gray))
            }
            
            TestType.TEXT_SMALL -> {
                holder.tvTitle.textSize = holder.itemView.context.resources.getDimension(R.dimen.sp_px_24) / holder.itemView.context.resources.displayMetrics.scaledDensity
                holder.viewSample.visibility = View.GONE
            }
            TestType.TEXT_BODY -> {
                holder.tvTitle.textSize = holder.itemView.context.resources.getDimension(R.dimen.sp_px_32) / holder.itemView.context.resources.displayMetrics.scaledDensity
                holder.viewSample.visibility = View.GONE
            }
            TestType.TEXT_TITLE -> {
                holder.tvTitle.textSize = holder.itemView.context.resources.getDimension(R.dimen.sp_px_48) / holder.itemView.context.resources.displayMetrics.scaledDensity
                holder.viewSample.visibility = View.GONE
            }
            TestType.TEXT_LARGE -> {
                holder.tvTitle.textSize = holder.itemView.context.resources.getDimension(R.dimen.sp_px_72) / holder.itemView.context.resources.displayMetrics.scaledDensity
                holder.viewSample.visibility = View.GONE
            }
            
            TestType.CONTAINER_CARD,
            TestType.CONTAINER_CONTENT,
            TestType.CONTAINER_FULLSCREEN -> {
                holder.viewSample.layoutParams.width = holder.itemView.context.resources.getDimensionPixelSize(R.dimen.dp_px_100)
                holder.viewSample.layoutParams.height = holder.itemView.context.resources.getDimensionPixelSize(R.dimen.dp_px_60)
                holder.viewSample.setBackgroundColor(ContextCompat.getColor(holder.itemView.context, android.R.color.background_light))
            }
        }
        
        holder.viewSample.requestLayout()
    }

    override fun getItemCount(): Int = items.size
}