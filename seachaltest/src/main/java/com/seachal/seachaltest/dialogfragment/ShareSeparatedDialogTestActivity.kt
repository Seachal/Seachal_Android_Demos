package com.seachal.seachaltest.dialogfragment

import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.seachal.seachaltest.R

/**
 * 分享弹窗测试 Activity
 * 
 * 用于测试 ShareSeparatedDialogFragment 的功能：
 * 1. 点击按钮显示分享弹窗
 * 2. 验证点击灰色区域可以关闭弹窗
 * 3. 验证点击白色内容区域不会关闭弹窗
 * 4. 验证多个独立白色区域的点击事件处理
 * 
 * @author Seachal
 * @date 2025-11-12
 */
class ShareSeparatedDialogTestActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_share_separated_dialog_test)

        // 设置标题
        supportActionBar?.title = "分享弹窗测试"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        setupClickListeners()
    }

    /**
     * 设置点击事件
     */
    private fun setupClickListeners() {
        // 按钮1：显示默认示例弹窗
        findViewById<Button>(R.id.btn_show_dialog_1)?.setOnClickListener {
            showDialog1()
        }

        // 按钮2：显示自定义标题弹窗
        findViewById<Button>(R.id.btn_show_dialog_2)?.setOnClickListener {
            showDialog2()
        }

        // 按钮3：显示长标题弹窗
        findViewById<Button>(R.id.btn_show_dialog_3)?.setOnClickListener {
            showDialog3()
        }
    }

    /**
     * 显示默认示例弹窗
     */
    private fun showDialog1() {
        val dialog = ShareSeparatedDialogFragment.newInstance(
            title = "内蒙古四子王旗宽高实验学校等校联考高一上学期期中考试语文试题",
            deadline = "2025.12.16"
        )
        dialog.show(supportFragmentManager, "ShareDialog1")
    }

    /**
     * 显示自定义标题弹窗
     */
    private fun showDialog2() {
        val dialog = ShareSeparatedDialogFragment.newInstance(
            title = "浙江省嘉兴市八校联盟2025-2026学年高一上学期期中联考数学试题",
            deadline = "2025.11.30"
        )
        dialog.show(supportFragmentManager, "ShareDialog2")
    }

    /**
     * 显示长标题弹窗
     */
    private fun showDialog3() {
        val dialog = ShareSeparatedDialogFragment.newInstance(
            title = "这是一个超级超级超级长的标题，用于测试标题文本的换行和省略号显示效果，看看在实际使用中会不会出现问题",
            deadline = "2025.12.31"
        )
        dialog.show(supportFragmentManager, "ShareDialog3")
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}

