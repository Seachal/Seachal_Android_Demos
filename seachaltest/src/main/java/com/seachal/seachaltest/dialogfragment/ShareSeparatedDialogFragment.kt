package com.seachal.seachaltest.dialogfragment

import android.app.Dialog
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.cardview.widget.CardView
import androidx.fragment.app.DialogFragment
import com.seachal.seachaltest.R

/**
 * 分享弹窗 DialogFragment - 分离式设计
 * 
 * 功能特点：
 * 1. 弹窗包含三个独立的白色区域（资料卡片、二维码、分享操作）
 * 2. 点击灰色背景区域可以关闭弹窗
 * 3. 点击白色内容区域不会关闭弹窗
 * 4. 使用 Dialog 自带的灰色背景实现点击关闭功能
 * 
 * 实现原理：
 * - 设置 dialog_root (FrameLayout) 为可点击，点击时关闭弹窗
 * - 设置内容区域的 CardView 为可点击，阻止事件向上传递
 * - 这样点击 CardView 不会触发 dialog_root 的点击事件
 * - 点击 CardView 外的灰色区域会触发 dialog_root 的点击事件，从而关闭弹窗
 * 
 * @author Seachal
 * @date 2025-11-12
 */
class ShareSeparatedDialogFragment : DialogFragment() {

    private lateinit var dialogRoot: View
    private lateinit var cardContent: CardView
    private lateinit var bottomActionContainer: View
    private lateinit var tvTitle: TextView
    private lateinit var tvDeadline: TextView
    private lateinit var ivQrcode: ImageView
    private lateinit var dialogCancel: TextView
    private lateinit var wechatLL: View
    private lateinit var qqLL: View
    private lateinit var copyLinkLL: View

    /**
     * 资料信息
     */
    data class MaterialInfo(
        val title: String,
        val deadline: String,
        val qrCodeResId: Int = R.mipmap.ic_launcher
    )

    private var materialInfo: MaterialInfo? = null

    companion object {
        private const val TAG = "ShareSeparatedDialog"
        private const val ARG_TITLE = "title"
        private const val ARG_DEADLINE = "deadline"
        private const val ARG_QRCODE_RES_ID = "qrcode_res_id"

        /**
         * 创建 DialogFragment 实例
         * @param title 资料标题
         * @param deadline 截止日期
         * @param qrCodeResId 二维码图片资源ID
         */
        fun newInstance(
            title: String,
            deadline: String,
            qrCodeResId: Int = R.mipmap.ic_launcher
        ): ShareSeparatedDialogFragment {
            return ShareSeparatedDialogFragment().apply {
                arguments = Bundle().apply {
                    putString(ARG_TITLE, title)
                    putString(ARG_DEADLINE, deadline)
                    putInt(ARG_QRCODE_RES_ID, qrCodeResId)
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 设置弹窗样式：全屏、无标题、透明背景
        setStyle(STYLE_NO_TITLE, android.R.style.Theme_Black_NoTitleBar_Fullscreen)

        // 解析参数
        arguments?.let {
            val title = it.getString(ARG_TITLE, "")
            val deadline = it.getString(ARG_DEADLINE, "")
            val qrCodeResId = it.getInt(ARG_QRCODE_RES_ID, R.mipmap.ic_launcher)
            materialInfo = MaterialInfo(title, deadline, qrCodeResId)
        }
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val dialog = super.onCreateDialog(savedInstanceState)
        
        // 设置对话框窗口属性
        dialog.window?.let { window ->
            // 设置背景为半透明灰色
            window.setBackgroundDrawable(ColorDrawable(Color.parseColor("#80000000")))
            
            // 设置窗口大小为全屏
            window.setLayout(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT
            )
            
            // 设置窗口位置居中
            window.setGravity(Gravity.CENTER)
            
            // 允许点击外部区域关闭对话框（这是关键设置）
            // 但实际关闭逻辑由我们自己的点击事件处理
        }
        
        // 点击外部区域可以关闭
        dialog.setCanceledOnTouchOutside(true)
        
        return dialog
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.dialog_share_separated, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        initViews(view)
        setupClickListeners()
        updateUI()
    }

    /**
     * 初始化视图
     */
    private fun initViews(view: View) {
        dialogRoot = view.findViewById(R.id.dialog_root)
        cardContent = view.findViewById(R.id.card_content)
        bottomActionContainer = view.findViewById(R.id.bottom_action_container)
        tvTitle = view.findViewById(R.id.tv_title)
        tvDeadline = view.findViewById(R.id.tv_deadline)
        ivQrcode = view.findViewById(R.id.iv_qrcode)
        dialogCancel = view.findViewById(R.id.dialog_cancel)
        wechatLL = view.findViewById(R.id.wechat_LL)
        qqLL = view.findViewById(R.id.QQ_LL)
        copyLinkLL = view.findViewById(R.id.copy_link_LL)
    }

    /**
     * 设置点击事件监听器
     */
    private fun setupClickListeners() {
        // 1. 根布局点击事件 - 点击灰色区域关闭弹窗
        dialogRoot.setOnClickListener {
            Toast.makeText(context, "点击了灰色背景区域，关闭弹窗", Toast.LENGTH_SHORT).show()
            dismiss()
        }

        // 2. 资料卡片点击事件 - 阻止事件向上传递（不关闭弹窗）
        cardContent.setOnClickListener {
            Toast.makeText(context, "点击了图片区域（不关闭）", Toast.LENGTH_SHORT).show()
            // 不做任何操作，只是消费掉点击事件，防止向上传递到 dialogRoot
        }

        // 3. 底部操作区域点击事件 - 阻止事件向上传递（不关闭弹窗）
        bottomActionContainer.setOnClickListener {
            Toast.makeText(context, "点击了底部操作区域（不关闭）", Toast.LENGTH_SHORT).show()
            // 不做任何操作，只是消费掉点击事件
        }

        // 4. 取消按钮点击事件
        dialogCancel.setOnClickListener {
            Toast.makeText(context, "点击了取消按钮", Toast.LENGTH_SHORT).show()
            dismiss()
        }

        // 5. 微信分享按钮点击事件
        wechatLL.setOnClickListener {
            Toast.makeText(context, "点击了微信分享", Toast.LENGTH_SHORT).show()
            // 这里可以添加实际的分享逻辑
        }

        // 6. QQ分享按钮点击事件
        qqLL.setOnClickListener {
            Toast.makeText(context, "点击了QQ分享", Toast.LENGTH_SHORT).show()
            // 这里可以添加QQ分享逻辑
        }

        // 7. 保存图片按钮点击事件
        copyLinkLL.setOnClickListener {
            Toast.makeText(context, "点击了保存图片", Toast.LENGTH_SHORT).show()
            // 这里可以添加保存图片逻辑
        }
    }

    /**
     * 更新UI内容
     */
    private fun updateUI() {
        materialInfo?.let { info ->
            tvTitle.text = info.title
            tvDeadline.text = "截止日期：${info.deadline}"
            ivQrcode.setImageResource(info.qrCodeResId)
        }
    }

    override fun onStart() {
        super.onStart()
        
        // 确保对话框窗口属性正确
        dialog?.window?.let { window ->
            window.setLayout(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT
            )
            
            // 设置半透明灰色背景
            window.setBackgroundDrawable(ColorDrawable(Color.parseColor("#80000000")))
        }
    }
}

