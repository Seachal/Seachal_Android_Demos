# ShareSeparatedDialog 快速参考

## 🚀 快速开始

### 运行测试

1. 启动应用
2. 主菜单 → "弹窗和对话框" → "分享弹窗测试（分离式设计）"
3. 点击任意按钮查看效果

### 基本使用

```kotlin
val dialog = ShareSeparatedDialogFragment.newInstance(
    title = "内蒙古四子王旗宽高实验学校等校联考高一上学期期中考试语文试题",
    deadline = "2025.12.16"
)
dialog.show(supportFragmentManager, "ShareDialog")
```

## 📁 核心文件

| 文件 | 说明 |
|------|------|
| `ShareSeparatedDialogFragment.kt` | 核心实现 |
| `ShareSeparatedDialogTestActivity.kt` | 测试入口 |
| `dialog_share_separated.xml` | 弹窗布局 |
| `ShareSeparatedDialog使用指南.md` | 详细文档 |

## 💡 关键点

### 点击行为

- ✅ **灰色背景** → 关闭弹窗
- ✅ **白色卡片** → 不关闭
- ✅ **取消按钮** → 关闭弹窗

### 实现原理

```kotlin
// 根布局点击 → 关闭
dialogRoot.setOnClickListener { dismiss() }

// 白色卡片点击 → 消费事件，不关闭
cardContent.setOnClickListener { /* 消费事件 */ }
```

## 🎨 设计规范

- **背景色**: #80000000 (80% 不透明黑色)
- **圆角**: 16dp
- **阴影**: 8dp
- **间距**: 32dp
- **二维码**: 220dp × 220dp

## 🔧 自定义

### 自定义标题

```kotlin
ShareSeparatedDialogFragment.newInstance(
    title = "你的标题",
    deadline = "2025.12.31"
)
```

### 自定义二维码

```kotlin
ShareSeparatedDialogFragment.newInstance(
    title = "你的标题",
    deadline = "2025.12.31",
    qrCodeResId = R.drawable.your_qrcode
)
```

## 📊 测试场景

| 测试项 | 预期结果 | 状态 |
|--------|----------|------|
| 点击灰色区域 | 弹窗关闭 | ✅ |
| 点击白色卡片 | 弹窗不关闭 | ✅ |
| 点击分享按钮 | 显示 Toast | ✅ |

## 📚 相关文档

- **详细指南**: `ShareSeparatedDialog使用指南.md`
- **项目总结**: `ShareSeparatedDialog项目完成总结.md`

## ⚡ 常见问题

**Q: 如何改变背景透明度？**

A: 修改 `onCreateDialog()` 中的颜色值：
```kotlin
window.setBackgroundDrawable(ColorDrawable(Color.parseColor("#60000000"))) // 60% 不透明
```

**Q: 如何添加分享回调？**

A: 在 `ShareSeparatedDialogFragment` 中添加接口：
```kotlin
interface ShareListener {
    fun onShareToWechat()
    fun onSaveImage()
}
```

---

**作者**: Seachal | **日期**: 2025-11-12 | **版本**: v1.0.0

