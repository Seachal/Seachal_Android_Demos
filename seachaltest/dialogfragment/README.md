# DialogFragment 示例模块

## 📦 模块概述

本模块包含各种 DialogFragment 的示例实现，展示了 Android 中对话框的最佳实践。

## 📁 文件结构

```
dialogfragment/
├── DialogFragmentTestActivity.kt              # 基础 DialogFragment 测试
├── ShareSeparatedDialogFragment.kt           # ⭐ 分离式分享弹窗（新增）
├── ShareSeparatedDialogTestActivity.kt       # ⭐ 分享弹窗测试入口（新增）
└── README.md                                  # 本文件
```

## 🎯 示例列表

### 1. DialogFragmentTestActivity
**功能**: 基础 DialogFragment 功能演示  
**特点**: 展示基本的对话框创建和使用

### 2. ShareSeparatedDialogFragment ⭐ 新增
**功能**: 分离式设计的分享弹窗  
**特点**: 
- 多个独立白色区域（资料卡片、二维码、分享操作）
- 点击灰色背景关闭弹窗
- 点击白色内容区域不关闭
- 使用 Dialog 自带灰色背景

**使用方法**:
```kotlin
val dialog = ShareSeparatedDialogFragment.newInstance(
    title = "资料标题",
    deadline = "2025.12.16"
)
dialog.show(supportFragmentManager, "ShareDialog")
```

**测试入口**: ShareSeparatedDialogTestActivity

**相关文档**:
- 详细指南: `../ShareSeparatedDialog使用指南.md`
- 项目总结: `../ShareSeparatedDialog项目完成总结.md`
- 快速参考: `../ShareSeparatedDialog快速参考.md`

## 🚀 快速开始

### 运行示例

1. 启动主应用
2. 导航到 "弹窗和对话框" 分类
3. 选择对应的示例项目

### 测试分享弹窗

1. 主菜单 → "弹窗和对话框"
2. 点击 "分享弹窗测试（分离式设计）"
3. 点击按钮查看不同示例

## 📊 功能对比

| 示例 | 点击外部关闭 | 多区域设计 | 自定义样式 | 推荐程度 |
|------|------------|-----------|-----------|---------|
| DialogFragmentTestActivity | ✅ | ❌ | ⚠️ | ⭐⭐⭐ |
| ShareSeparatedDialogFragment | ✅ | ✅ | ✅ | ⭐⭐⭐⭐⭐ |

## 💡 技术要点

### DialogFragment vs Dialog

**推荐使用 DialogFragment**:
- ✅ 自动管理生命周期
- ✅ 配置变化自动恢复
- ✅ 支持 Fragment 事务
- ✅ 更好的内存管理

**不推荐使用 Dialog**:
- ❌ 需手动管理生命周期
- ❌ 配置变化需手动处理
- ❌ 容易造成内存泄漏

### 关键实现技巧

#### 1. 点击外部关闭
```kotlin
dialog.setCanceledOnTouchOutside(true)
```

#### 2. 自定义背景
```kotlin
window.setBackgroundDrawable(ColorDrawable(Color.parseColor("#80000000")))
```

#### 3. 事件拦截
```kotlin
// 根布局消费点击事件 → 关闭
dialogRoot.setOnClickListener { dismiss() }

// 内容区域消费点击事件 → 不关闭
contentView.setOnClickListener { /* 拦截事件 */ }
```

## 🎨 设计规范

### Material Design 对话框规范

1. **圆角**: 建议 16dp
2. **阴影**: 建议 8dp
3. **背景**: 半透明黑色 (#80000000)
4. **边距**: 屏幕边缘 48dp

### 最佳实践

- ✅ 使用 CardView 实现圆角和阴影
- ✅ 合理设置 `clickable` 和 `focusable`
- ✅ 避免过度嵌套布局
- ✅ 及时释放资源防止内存泄漏

## 📚 学习资源

### 官方文档
- [DialogFragment 官方文档](https://developer.android.com/reference/androidx/fragment/app/DialogFragment)
- [Material Design - Dialogs](https://material.io/components/dialogs)

### 相关文章
- Android 事件分发机制详解
- DialogFragment 生命周期管理
- Material Design 实践指南

## 🔧 扩展功能

### 建议扩展方向

1. **动画效果**
   - 自定义进入/退出动画
   - 内容加载动画

2. **主题切换**
   - 日间/夜间模式
   - 自定义主题色

3. **回调接口**
   - 确认/取消回调
   - 自定义事件监听

4. **网络功能**
   - 加载网络图片
   - 分享到社交平台

## 📝 开发日志

| 日期 | 版本 | 更新内容 |
|------|------|---------|
| 2025-11-12 | v1.0 | 新增 ShareSeparatedDialogFragment |
| 2025-11-12 | v1.0 | 新增详细使用文档 |
| 2025-11-12 | v1.0 | 集成到主菜单 |

## 👨‍💻 作者信息

- **作者**: Seachal
- **项目**: Seachal_Android_Demos
- **模块**: DialogFragment 示例

---

**最后更新**: 2025-11-12

