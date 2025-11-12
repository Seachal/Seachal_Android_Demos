package com.seachal.seachaltest.dialogfragment

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Scaffold
import androidx.compose.material.Text
import androidx.compose.material.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seachal.seachaltest.R

/**
 * 分享弹窗 Compose 测试 Activity
 * 
 * 用于测试 ShareSeparatedComposeDialog 的功能：
 * 1. 点击按钮显示 Compose 分享弹窗
 * 2. 验证点击灰色区域可以关闭弹窗
 * 3. 验证点击白色内容区域不会关闭弹窗
 * 4. 验证分享按钮的点击事件
 * 
 * @author Seachal
 * @date 2025-11-12
 */
class ShareSeparatedComposeTestActivity : ComponentActivity() {
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        setContent {
            MaterialTheme {
                ShareSeparatedComposeTestScreen()
            }
        }
    }
}

/**
 * 测试界面主屏幕
 */
@Composable
fun ShareSeparatedComposeTestScreen() {
    var showDialog1 by remember { mutableStateOf(false) }
    var showDialog2 by remember { mutableStateOf(false) }
    var showDialog3 by remember { mutableStateOf(false) }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("分享弹窗测试 (Compose)") },
                backgroundColor = Color(0xFFFF6B00),
                contentColor = Color.White
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.White)
                .padding(paddingValues)
                .padding(24.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 标题说明
            Text(
                text = "分享弹窗测试说明",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1A1A1A),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // 测试要点
            TestPointsSection()
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // 分割线
            androidx.compose.material.Divider(
                color = Color(0xFFE0E0E0),
                thickness = 1.dp
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // 测试按钮说明
            Text(
                text = "点击按钮测试弹窗：",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF333333)
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // 按钮1：默认示例
            TestButton(
                text = "显示示例1：默认弹窗",
                onClick = { showDialog1 = true }
            )
            
            // 按钮2：自定义标题
            TestButton(
                text = "显示示例2：自定义标题",
                onClick = { showDialog2 = true }
            )
            
            // 按钮3：长标题测试
            TestButton(
                text = "显示示例3：长标题测试",
                onClick = { showDialog3 = true }
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // 提示信息
            InfoBox()
        }
    }
    
    // 显示对应的弹窗
    if (showDialog1) {
        ShareSeparatedComposeDialog(
            materialInfo = MaterialInfo(
                title = "内蒙古四子王旗宽高实验学校等校联考高一上学期期中考试语文试题",
                deadline = "2025.12.16",
                qrCodeResId = R.mipmap.ic_launcher
            ),
            onDismiss = { showDialog1 = false }
        )
    }
    
    if (showDialog2) {
        ShareSeparatedComposeDialog(
            materialInfo = MaterialInfo(
                title = "浙江省嘉兴市八校联盟2025-2026学年高一上学期期中联考数学试题",
                deadline = "2025.11.30",
                qrCodeResId = R.mipmap.ic_launcher
            ),
            onDismiss = { showDialog2 = false }
        )
    }
    
    if (showDialog3) {
        ShareSeparatedComposeDialog(
            materialInfo = MaterialInfo(
                title = "这是一个超级超级超级长的标题，用于测试标题文本的换行和省略号显示效果，看看在实际使用中会不会出现问题",
                deadline = "2025.12.31",
                qrCodeResId = R.mipmap.ic_launcher
            ),
            onDismiss = { showDialog3 = false }
        )
    }
}

/**
 * 测试要点说明区域
 */
@Composable
private fun TestPointsSection() {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "测试要点：",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF333333)
        )
        
        TestPointItem("1. 弹窗使用 Jetpack Compose 实现")
        TestPointItem("2. 上方显示图片区域（垂直居中）")
        TestPointItem("3. 下方操作区域对齐屏幕底部")
        TestPointItem("4. 点击灰色背景区域可以关闭弹窗")
        TestPointItem("5. 点击白色内容区域不会关闭弹窗")
        TestPointItem("6. 点击取消按钮可以关闭弹窗")
    }
}

/**
 * 单个测试要点
 */
@Composable
private fun TestPointItem(text: String) {
    Text(
        text = text,
        fontSize = 14.sp,
        color = Color(0xFF666666),
        lineHeight = 20.sp
    )
}

/**
 * 测试按钮
 */
@Composable
private fun TestButton(
    text: String,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp),
        colors = ButtonDefaults.buttonColors(
            backgroundColor = Color(0xFFFF6B00),
            contentColor = Color.Black
        ),
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = text,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

/**
 * 提示信息框
 */
@Composable
private fun InfoBox() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = Color(0xFFFFF5F0),
                shape = RoundedCornerShape(8.dp)
            )
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = "💡 提示：",
            fontSize = 13.sp,
            color = Color(0xFFFF6B00),
            fontWeight = FontWeight.Bold
        )
        
        Text(
            text = "点击后会显示不同的弹窗示例，每个示例都会有 Toast 提示，帮助您理解点击事件的处理。",
            fontSize = 13.sp,
            color = Color(0xFFFF6B00),
            lineHeight = 18.sp
        )
        
        Spacer(modifier = Modifier.height(4.dp))
        
        Text(
            text = "🎨 技术特点：",
            fontSize = 13.sp,
            color = Color(0xFFFF6B00),
            fontWeight = FontWeight.Bold
        )
        
        Text(
            text = "• 使用 Jetpack Compose 声明式 UI\n• Material Design 风格\n• 响应式布局\n• 流畅的动画效果",
            fontSize = 13.sp,
            color = Color(0xFFFF6B00),
            lineHeight = 18.sp
        )
    }
}

/**
 * 预览
 */
@Preview(showBackground = true)
@Composable
fun ShareSeparatedComposeTestScreenPreview() {
    MaterialTheme {
        ShareSeparatedComposeTestScreen()
    }
}

