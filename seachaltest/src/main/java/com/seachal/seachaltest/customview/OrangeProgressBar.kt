package com.seachal.seachaltest.customview

import android.content.Context
import android.content.res.TypedArray
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import com.seachal.seachaltest.R

/**
 * 自定义橙色进度条
 * 包含渐变效果和圆形指示器
 * 支持完全自定义颜色配置
 * 
 * @author Seachal
 * @date 2025-01-27
 */
class OrangeProgressBar @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    // 可配置的属性
    private var progressBarHeight: Float = 16f // 进度条高度 (px)
    
    // 指示器尺寸属性
    private var thumbSize: Float = 32f          // 整体指示器大小（包含投影）(px)
    private var thumbInnerRadius: Float = 6f    // 内圆半径 (px)
    private var thumbRingWidth: Float = 3f      // 白色圆环宽度 (px)
    private var thumbShadowRadius: Float = 8f   // 投影/光晕半径 (px)
    
    private var progress: Int = 0 // 当前进度
    private var maxProgress: Int = 100 // 最大进度
    
    // 进度条颜色属性
    private var progressColor: Int = Color.parseColor("#FF8A50") // 进度色（单色模式）
    private var progressStartColor: Int = 0 // 渐变起始色
    private var progressEndColor: Int = 0 // 渐变结束色
    private var progressBackgroundColor: Int = Color.parseColor("#EEEEEE") // 背景色
    
    // 指示器颜色属性
    private var thumbColor: Int = Color.parseColor("#FF5722") // 内圆颜色（单色模式）
    private var thumbStartColor: Int = 0  // 内圆渐变起始颜色
    private var thumbEndColor: Int = 0    // 内圆渐变结束颜色
    private var thumbRingColor: Int = Color.parseColor("#FFFFFF") // 白色圆环颜色
    private var thumbShadowColor: Int = Color.parseColor("#FFB366") // 投影/光晕颜色
    
    // 渐变模式标志
    private var useGradientMode: Boolean = false
    private var useThumbGradientMode: Boolean = false
    
    // 画笔
    private val backgroundPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    
    // 指示器画笔（三层结构）
    private val thumbShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG)  // 投影/光晕画笔
    private val thumbRingPaint = Paint(Paint.ANTI_ALIAS_FLAG)    // 白色圆环画笔
    private val thumbInnerPaint = Paint(Paint.ANTI_ALIAS_FLAG)   // 内圆画笔
    
    // 渐变着色器
    private var progressGradient: LinearGradient? = null
    private var thumbGradient: LinearGradient? = null  // 改为线性渐变
    
    init {
        // 读取自定义属性
        if (attrs != null) {
            val typedArray = context.obtainStyledAttributes(attrs, R.styleable.OrangeProgressBar)
            try {
                progressBarHeight = typedArray.getDimension(R.styleable.OrangeProgressBar_progressBarHeight, 16f)
                thumbSize = typedArray.getDimension(R.styleable.OrangeProgressBar_thumbSize, 32f)
                thumbInnerRadius = typedArray.getDimension(R.styleable.OrangeProgressBar_thumbInnerRadius, 6f)
                thumbRingWidth = typedArray.getDimension(R.styleable.OrangeProgressBar_thumbRingWidth, 3f)
                thumbShadowRadius = typedArray.getDimension(R.styleable.OrangeProgressBar_thumbShadowRadius, 8f)
                
                progress = typedArray.getInt(R.styleable.OrangeProgressBar_orangeProgress, 0)
                maxProgress = typedArray.getInt(R.styleable.OrangeProgressBar_orangeMaxProgress, 100)
                progressColor = typedArray.getColor(R.styleable.OrangeProgressBar_progressColor, Color.parseColor("#FF8A50"))
                progressStartColor = typedArray.getColor(R.styleable.OrangeProgressBar_progressStartColor, 0)
                progressEndColor = typedArray.getColor(R.styleable.OrangeProgressBar_progressEndColor, 0)
                progressBackgroundColor = typedArray.getColor(R.styleable.OrangeProgressBar_progressBackgroundColor, Color.parseColor("#EEEEEE"))
                
                thumbColor = typedArray.getColor(R.styleable.OrangeProgressBar_thumbColor, Color.parseColor("#FF5722"))
                thumbStartColor = typedArray.getColor(R.styleable.OrangeProgressBar_thumbStartColor, 0)
                thumbEndColor = typedArray.getColor(R.styleable.OrangeProgressBar_thumbEndColor, 0)
                thumbRingColor = typedArray.getColor(R.styleable.OrangeProgressBar_thumbRingColor, Color.parseColor("#FFFFFF"))
                thumbShadowColor = typedArray.getColor(R.styleable.OrangeProgressBar_thumbShadowColor, Color.parseColor("#FFB366"))
                
                // 判断是否使用渐变模式
                useGradientMode = progressStartColor != 0 && progressEndColor != 0
                useThumbGradientMode = thumbStartColor != 0 && thumbEndColor != 0
            } finally {
                typedArray.recycle()
            }
        }
        
        initPaints()
        
        // 设置图层类型以支持阴影
        setLayerType(LAYER_TYPE_SOFTWARE, null)
    }
    
    private fun initPaints() {
        // 背景画笔
        backgroundPaint.apply {
            color = progressBackgroundColor
            style = Paint.Style.FILL
        }
        
        // 进度画笔
        progressPaint.apply {
            style = Paint.Style.FILL
        }
        
        // 指示器阴影画笔
        thumbShadowPaint.apply {
            color = thumbShadowColor
            style = Paint.Style.FILL
            maskFilter = BlurMaskFilter(thumbShadowRadius, BlurMaskFilter.Blur.NORMAL)
        }
        
        // 指示器白色圆环画笔
        thumbRingPaint.apply {
            color = thumbRingColor
            style = Paint.Style.FILL
        }
        
        // 指示器内圆画笔
        thumbInnerPaint.apply {
            color = thumbColor
            style = Paint.Style.FILL
        }
    }
    
    /**
     * 创建进度条渐变效果
     * 支持两种模式：
     * 1. 渐变模式：使用 progressStartColor 和 progressEndColor
     * 2. 单色模式：基于 progressColor 自动生成渐变
     */
    private fun createProgressGradient(width: Float) {
        if (width > 0) {
            if (useGradientMode) {
                // 渐变模式：使用设计师提供的精确颜色
                progressGradient = LinearGradient(
                    0f, 0f, width, 0f,
                    intArrayOf(progressStartColor, progressEndColor),
                    null,
                    Shader.TileMode.CLAMP
                )
            } else {
                // 单色模式：基于 progressColor 自动生成渐变
                val baseColor = progressColor
                val startColor = adjustColorBrightness(baseColor, 1.1f) // 稍微亮一点
                val endColor = adjustColorBrightness(baseColor, 0.8f) // 稍微暗一点
                
                progressGradient = LinearGradient(
                    0f, 0f, width, 0f,
                    intArrayOf(startColor, baseColor, endColor),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            progressPaint.shader = progressGradient
        }
    }
    
    /**
     * 创建指示器渐变效果（线性渐变：从左到右）
     * 支持两种模式：
     * 1. 渐变模式：使用 thumbStartColor 和 thumbEndColor
     * 2. 单色模式：基于 thumbColor 自动生成渐变
     */
    private fun createThumbGradient(centerX: Float, centerY: Float) {
        val thumbRadius = thumbSize / 2
        if (thumbRadius > 0) {
            if (useThumbGradientMode) {
                // 渐变模式：使用设计师提供的精确颜色，从左到右线性渐变
                // 渐变范围覆盖整个指示器宽度
                thumbGradient = LinearGradient(
                    centerX - thumbRadius, centerY, centerX + thumbRadius, centerY,
                    intArrayOf(thumbStartColor, thumbEndColor),
                    null,
                    Shader.TileMode.CLAMP
                )
            } else {
                // 单色模式：基于 thumbColor 自动生成渐变（实际上是纯色）
                thumbGradient = LinearGradient(
                    centerX - thumbRadius, centerY, centerX + thumbRadius, centerY,
                    intArrayOf(thumbColor, thumbColor), // 两个相同的颜色
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            thumbInnerPaint.shader = thumbGradient
        }
    }
    
    /**
     * 调整颜色亮度
     * @param color 原始颜色
     * @param factor 亮度因子 (>1 变亮, <1 变暗)
     */
    private fun adjustColorBrightness(color: Int, factor: Float): Int {
        val hsv = FloatArray(3)
        Color.colorToHSV(color, hsv)
        hsv[2] = Math.min(1.0f, hsv[2] * factor) // 调整亮度
        return Color.HSVToColor(hsv)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        
        // 创建进度条渐变效果
        createProgressGradient(w.toFloat())
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        
        drawProgressBar(canvas)
        drawThumb(canvas)
    }
    
    private fun drawProgressBar(canvas: Canvas) {
        val centerY = height / 2f
        val barTop = centerY - progressBarHeight / 2
        val barBottom = centerY + progressBarHeight / 2
        val barLeft = paddingLeft.toFloat()
        val barRight = (width - paddingRight).toFloat()
        val cornerRadius = progressBarHeight / 2
        
        // 调试日志
        android.util.Log.d("OrangeProgressBar", "drawProgressBar - progressBarHeight: $progressBarHeight, thumbSize: $thumbSize")
        
        // 绘制背景
        val backgroundRect = RectF(barLeft, barTop, barRight, barBottom)
        canvas.drawRoundRect(backgroundRect, cornerRadius, cornerRadius, backgroundPaint)
        
        // 绘制进度
        if (progress > 0 && maxProgress > 0) {
            val progressRatio = progress.toFloat() / maxProgress.toFloat()
            val progressRight = barLeft + (barRight - barLeft) * progressRatio
            
            val progressRect = RectF(barLeft, barTop, progressRight, barBottom)
            canvas.drawRoundRect(progressRect, cornerRadius, cornerRadius, progressPaint)
        }
    }
    
    private fun drawThumb(canvas: Canvas) {
        if (progress <= 0 || maxProgress <= 0) return
        
        // 计算进度比例和指示器位置
        val progressRatio = progress.toFloat() / maxProgress.toFloat()
        val barWidth = width - paddingLeft - paddingRight
        val thumbX = paddingLeft + barWidth * progressRatio
        val thumbY = height / 2f
        
        // 创建指示器渐变效果
        createThumbGradient(thumbX, thumbY)
        
        // 第一层：绘制投影/光晕（最大半径，带模糊效果）
        if (thumbShadowRadius > 0) {
            canvas.drawCircle(thumbX, thumbY, thumbShadowRadius, thumbShadowPaint)
        }
        
        // 第二层：绘制白色圆环（中等半径）
        val ringOuterRadius = thumbInnerRadius + thumbRingWidth
        if (thumbRingWidth > 0) {
            canvas.drawCircle(thumbX, thumbY, ringOuterRadius, thumbRingPaint)
        }
        
        // 第三层：绘制内圆（最小半径，带渐变）
        canvas.drawCircle(thumbX, thumbY, thumbInnerRadius, thumbInnerPaint)
    }
    
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val desiredHeight = Math.max(progressBarHeight, thumbSize).toInt() + paddingTop + paddingBottom + 8 // 8px额外间距
        
        val widthMode = MeasureSpec.getMode(widthMeasureSpec)
        val widthSize = MeasureSpec.getSize(widthMeasureSpec)
        val heightMode = MeasureSpec.getMode(heightMeasureSpec)
        val heightSize = MeasureSpec.getSize(heightMeasureSpec)
        
        val width = when (widthMode) {
            MeasureSpec.EXACTLY -> widthSize
            MeasureSpec.AT_MOST -> Math.min(300, widthSize) // 默认最大宽度300dp
            else -> 300
        }
        
        val height = when (heightMode) {
            MeasureSpec.EXACTLY -> heightSize
            MeasureSpec.AT_MOST -> Math.min(desiredHeight, heightSize)
            else -> desiredHeight
        }
        
        setMeasuredDimension(width, height)
    }
    
    // 公开方法
    
    /**
     * 设置进度
     * @param progress 进度值 (0 到 maxProgress)
     */
    fun setProgress(progress: Int) {
        this.progress = Math.max(0, Math.min(progress, maxProgress))
        invalidate()
    }
    
    /**
     * 获取当前进度
     */
    fun getProgress(): Int = progress
    
    /**
     * 设置最大进度
     * @param maxProgress 最大进度值
     */
    fun setMaxProgress(maxProgress: Int) {
        this.maxProgress = Math.max(1, maxProgress)
        this.progress = Math.min(this.progress, this.maxProgress)
        invalidate()
    }
    
    /**
     * 获取最大进度
     */
    fun getMaxProgress(): Int = maxProgress
    
    /**
     * 设置进度条高度 (px)
     * @param height 高度值
     */
    fun setProgressBarHeight(height: Float) {
        this.progressBarHeight = Math.max(1f, height)
        requestLayout()
    }
    
    /**
     * 设置指示器大小 (px)
     * @param size 大小值
     */
    fun setThumbSize(size: Float) {
        this.thumbSize = Math.max(1f, size)
        requestLayout()
    }
    
    /**
     * 设置指示器内圆半径 (px)
     * @param radius 半径值
     */
    fun setThumbInnerRadius(radius: Float) {
        this.thumbInnerRadius = Math.max(1f, radius)
        invalidate()
    }
    
    /**
     * 获取指示器内圆半径
     */
    fun getThumbInnerRadius(): Float = thumbInnerRadius
    
    /**
     * 设置指示器圆环宽度 (px)
     * @param width 宽度值
     */
    fun setThumbRingWidth(width: Float) {
        this.thumbRingWidth = Math.max(0f, width)
        invalidate()
    }
    
    /**
     * 获取指示器圆环宽度
     */
    fun getThumbRingWidth(): Float = thumbRingWidth
    
    /**
     * 设置指示器投影半径 (px)
     * @param radius 半径值
     */
    fun setThumbShadowRadius(radius: Float) {
        this.thumbShadowRadius = Math.max(0f, radius)
        invalidate()
    }
    
    /**
     * 获取指示器投影半径
     */
    fun getThumbShadowRadius(): Float = thumbShadowRadius
    
    /**
     * 设置进度颜色
     * @param color 颜色值
     */
    fun setProgressColor(color: Int) {
        this.progressColor = color
        this.useGradientMode = false // 切换到单色模式
        // 重新创建渐变效果
        createProgressGradient(width.toFloat())
        invalidate()
    }
    
    /**
     * 获取进度颜色
     */
    fun getProgressColor(): Int = progressColor
    
    /**
     * 设置进度渐变颜色（精确设计模式）
     * @param startColor 起始颜色
     * @param endColor 结束颜色
     */
    fun setProgressGradientColors(startColor: Int, endColor: Int) {
        this.progressStartColor = startColor
        this.progressEndColor = endColor
        this.useGradientMode = true // 切换到渐变模式
        // 重新创建渐变效果
        createProgressGradient(width.toFloat())
        invalidate()
    }
    
    /**
     * 获取进度渐变起始颜色
     */
    fun getProgressStartColor(): Int = progressStartColor
    
    /**
     * 获取进度渐变结束颜色  
     */
    fun getProgressEndColor(): Int = progressEndColor
    
    /**
     * 判断是否为渐变模式
     */
    fun isGradientMode(): Boolean = useGradientMode
    
    /**
     * 设置进度条背景颜色
     * @param color 颜色值
     */
    fun setProgressBackgroundColor(color: Int) {
        this.progressBackgroundColor = color
        backgroundPaint.color = color
        invalidate()
    }
    
    /**
     * 获取进度条背景颜色
     */
    fun getProgressBackgroundColor(): Int = progressBackgroundColor
    
    /**
     * 设置指示器颜色（单色模式）
     * @param color 颜色值
     */
    fun setThumbColor(color: Int) {
        this.thumbColor = color
        this.useThumbGradientMode = false // 切换到单色模式
        // 重新创建渐变效果
        createThumbGradient(width.toFloat() / 2, height.toFloat() / 2) // 重新计算中心点
        invalidate()
    }
    
    /**
     * 获取指示器颜色
     */
    fun getThumbColor(): Int = thumbColor
    
    /**
     * 设置指示器渐变颜色（精确设计模式）
     * @param startColor 起始颜色
     * @param endColor 结束颜色
     */
    fun setThumbGradientColors(startColor: Int, endColor: Int) {
        this.thumbStartColor = startColor
        this.thumbEndColor = endColor
        this.useThumbGradientMode = true // 切换到渐变模式
        // 重新创建渐变效果
        createThumbGradient(width.toFloat() / 2, height.toFloat() / 2)
        invalidate()
    }
    
    /**
     * 获取指示器渐变起始颜色
     */
    fun getThumbStartColor(): Int = thumbStartColor
    
    /**
     * 获取指示器渐变结束颜色
     */
    fun getThumbEndColor(): Int = thumbEndColor
    
    /**
     * 检查指示器是否使用渐变模式
     */
    fun isThumbGradientMode(): Boolean = useThumbGradientMode
    
    /**
     * 设置指示器圆环颜色
     * @param color 颜色值
     */
    fun setThumbRingColor(color: Int) {
        this.thumbRingColor = color
        thumbRingPaint.color = color
        invalidate()
    }
    
    /**
     * 获取指示器圆环颜色
     */
    fun getThumbRingColor(): Int = thumbRingColor
    
    /**
     * 设置指示器投影颜色
     * @param color 颜色值
     */
    fun setThumbShadowColor(color: Int) {
        this.thumbShadowColor = color
        thumbShadowPaint.color = color
        invalidate()
    }
    
    /**
     * 获取指示器投影颜色
     */
    fun getThumbShadowColor(): Int = thumbShadowColor
    
    /**
     * 同时设置三个主要颜色
     * @param progressColor 进度颜色
     * @param backgroundColor 背景颜色
     * @param thumbColor 指示器颜色
     */
    fun setColors(progressColor: Int, backgroundColor: Int, thumbColor: Int) {
        this.progressColor = progressColor
        this.progressBackgroundColor = backgroundColor
        this.thumbColor = thumbColor
        
        // 更新画笔
        backgroundPaint.color = progressBackgroundColor
        thumbInnerPaint.color = thumbColor
        
        // 重新创建渐变效果
        createProgressGradient(width.toFloat())
        createThumbGradient(width.toFloat() / 2, height.toFloat() / 2)
        
        invalidate()
    }
    
    /**
     * 带动画设置进度
     * @param targetProgress 目标进度
     * @param duration 动画时长 (毫秒)
     */
    fun setProgressWithAnimation(targetProgress: Int, duration: Long = 500) {
        val startProgress = this.progress
        val endProgress = Math.max(0, Math.min(targetProgress, maxProgress))
        
        val animator = android.animation.ValueAnimator.ofInt(startProgress, endProgress)
        animator.duration = duration
        animator.interpolator = android.view.animation.DecelerateInterpolator()
        animator.addUpdateListener { animation ->
            setProgress(animation.animatedValue as Int)
        }
        animator.start()
    }
} 