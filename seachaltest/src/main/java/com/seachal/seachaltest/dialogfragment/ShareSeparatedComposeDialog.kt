package com.seachal.seachaltest.dialogfragment

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Card
import androidx.compose.material.Divider
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.material.ripple.rememberRipple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.seachal.seachaltest.R

/**
 * 分享弹窗 Compose 版本
 * 
 * 功能特点：
 * 1. 使用 Jetpack Compose 实现
 * 2. 上方图片区域（资料卡片 + 二维码）
 * 3. 底部对齐的操作区域
 * 4. 点击灰色背景关闭弹窗
 * 5. 点击内容区域不关闭
 * 
 * @author Seachal
 * @date 2025-11-12
 */

/**
 * 资料信息数据类
 */
data class MaterialInfo(
    val title: String,
    val deadline: String,
    val qrCodeResId: Int = R.mipmap.ic_launcher
)

/**
 * 分享弹窗主函数
 * 
 * @param materialInfo 资料信息
 * @param onDismiss 关闭回调
 * @param onWechatShare 微信分享回调
 * @param onQQShare QQ分享回调
 * @param onSaveImage 保存图片回调
 */
@Composable
fun ShareSeparatedComposeDialog(
    materialInfo: MaterialInfo,
    onDismiss: () -> Unit,
    onWechatShare: (() -> Unit)? = null,
    onQQShare: (() -> Unit)? = null,
    onSaveImage: (() -> Unit)? = null
) {
    val context = LocalContext.current
    
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            usePlatformDefaultWidth = false
        )
    ) {
        // 全屏容器 - 半透明灰色背景
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x80000000))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {
                        Toast.makeText(context, "点击了灰色背景区域，关闭弹窗", Toast.LENGTH_SHORT).show()
                        onDismiss()
                    }
                )
        ) {
            // 上方图片区域 - 垂直居中
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 48.dp, vertical = 100.dp)
            ) {
                ShareContentCard(
                    materialInfo = materialInfo,
                    onCardClick = {
                        Toast.makeText(context, "点击了图片区域（不关闭）", Toast.LENGTH_SHORT).show()
                    }
                )
            }
            
            // 底部操作区域 - 对齐底部
            ShareBottomActions(
                onWechatClick = {
                    Toast.makeText(context, "点击了微信分享", Toast.LENGTH_SHORT).show()
                    onWechatShare?.invoke()
                },
                onQQClick = {
                    Toast.makeText(context, "点击了QQ分享", Toast.LENGTH_SHORT).show()
                    onQQShare?.invoke()
                },
                onSaveImageClick = {
                    Toast.makeText(context, "点击了保存图片", Toast.LENGTH_SHORT).show()
                    onSaveImage?.invoke()
                },
                onCancelClick = {
                    Toast.makeText(context, "点击了取消按钮", Toast.LENGTH_SHORT).show()
                    onDismiss()
                },
                onBottomAreaClick = {
                    Toast.makeText(context, "点击了底部操作区域（不关闭）", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}

/**
 * 资料卡片内容区域
 */
@Composable
private fun ShareContentCard(
    materialInfo: MaterialInfo,
    onCardClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onCardClick
            ),
        shape = RoundedCornerShape(16.dp),
        elevation = 8.dp,
        backgroundColor = Color.White
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Logo 和标题行
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Logo
                Image(
                    painter = painterResource(id = R.mipmap.ic_launcher),
                    contentDescription = "Logo",
                    modifier = Modifier.size(48.dp)
                )
                
                Spacer(modifier = Modifier.width(16.dp))
                
                // 竖线分隔符
                Divider(
                    modifier = Modifier
                        .width(1.dp)
                        .height(24.dp),
                    color = Color(0xFFBABABA)
                )
                
                Spacer(modifier = Modifier.width(16.dp))
                
                // 作业标题
                Text(
                    text = "作业",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1A1A1A)
                )
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            // 资料标题
            Text(
                text = materialInfo.title,
                fontSize = 18.sp,
                color = Color(0xFF1A1A1A),
                lineHeight = 24.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
            
            Spacer(modifier = Modifier.height(24.dp))
            
            // 二维码
            Image(
                painter = painterResource(id = materialInfo.qrCodeResId),
                contentDescription = "二维码",
                modifier = Modifier.size(220.dp)
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // 提示文字
            Text(
                text = "扫码或长按识别，查看作业",
                fontSize = 14.sp,
                color = Color.Black
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // 截止日期
            Text(
                text = "截止日期：${materialInfo.deadline}",
                fontSize = 14.sp,
                color = Color(0xFF7E7E7E),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/**
 * 底部操作区域
 */
@Composable
private fun ShareBottomActions(
    onWechatClick: () -> Unit,
    onQQClick: () -> Unit,
    onSaveImageClick: () -> Unit,
    onCancelClick: () -> Unit,
    onBottomAreaClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(171.dp)
            .background(Color(0xFFF0F0F0))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onBottomAreaClick
            )
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            // 分享选项行
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 22.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                // 微信分享
                ShareActionItem(
                    iconRes = R.drawable.icon_wechat_share,
                    text = "微信",
                    onClick = onWechatClick
                )
                
                // QQ分享
                ShareActionItem(
                    iconRes = R.drawable.icon_qq_share,
                    text = "QQ",
                    onClick = onQQClick
                )
                
                // 保存图片
                ShareActionItem(
                    iconRes = R.drawable.t_icon_save_image,
                    text = "保存图片",
                    onClick = onSaveImageClick
                )
            }
            
            Spacer(modifier = Modifier.height(15.dp))
            
            // 取消按钮
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 13.dp)
                    .height(40.dp)
                    .background(
                        color = Color.White,
                        shape = RoundedCornerShape(20.dp)
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = rememberRipple(),
                        onClick = onCancelClick
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "取消",
                    fontSize = 14.sp,
                    color = Color(0xFF333333)
                )
            }
        }
    }
}

/**
 * 单个分享操作项
 */
@Composable
private fun ShareActionItem(
    iconRes: Int,
    text: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = rememberRipple(bounded = false, radius = 40.dp),
                onClick = onClick
            )
            .padding(8.dp)
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = text,
            modifier = Modifier.size(54.dp),
            tint = Color.Unspecified // 保持原始颜色
        )
        
        Spacer(modifier = Modifier.height(8.dp))
        
        Text(
            text = text,
            fontSize = 12.sp,
            color = Color(0xFF333333)
        )
    }
}

/**
 * 预览
 */
@Preview(showBackground = true)
@Composable
fun ShareSeparatedComposeDialogPreview() {
    ShareSeparatedComposeDialog(
        materialInfo = MaterialInfo(
            title = "内蒙古四子王旗宽高实验学校等校联考高一上学期期中考试语文试题",
            deadline = "2025.12.16"
        ),
        onDismiss = {}
    )
}

