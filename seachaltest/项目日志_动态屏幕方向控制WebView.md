# 项目日志 - 动态屏幕方向控制WebView

## 📋 项目概述

**项目名称**: 动态屏幕方向控制 WebView 容器  
**最新版本**: v2.0.0 (2025-01-27)  
**开发者**: Seachal  
**项目状态**: ✅ 已完成  

## 🎯 版本升级摘要

| 版本 | 日期 | 核心内容 |
|------|------|----------|
| v2.0.0 | 2025-01-27 | 新增 `DynamicCaptureWebViewActivity`，实现真实相机取景、JS 双向通信、URL 兜底锁屏、重力感应回调、示例页面升级 |
| v1.x | 2025-01-27 之前 | `DynamicOrientationWebViewActivity`，仅支持基础锁屏/解锁示例 |

## 🆕 v2.0.0 详细内容

### 1. 新增 Activity：`DynamicCaptureWebViewActivity`
- 默认允许横竖屏，进入拍照页后锁定竖屏，离开后恢复自动旋转
- 支持通过 Intent 传入 URL 以及自定义拍照页关键词
- WebView 设置强化：启用 JS、DOM、WebRTC、跨域文件访问、UA 标识等
- 权限管理：统一请求相机/麦克风权限，处理 WebRTC `PermissionRequest`
- URL 兜底：若检测到拍照页关键字，自动锁定竖屏，避免前端漏调
- 生命周期处理：`dispatchOrientationToWeb()` 实时通知网页方向变化

### 2. JavaScript Bridge 升级
- 新接口命名为 `AndroidCaptureBridge`，兼容旧接口 `AndroidInterface`
- 提供方法：`enterCameraMode`、`exitCameraMode`、`notifyPageState`、`getCurrentOrientation` 等
- JS 回调：`window.AndroidCaptureClient.onOrientationChanged` 支持实时重力感应
- 通过 `notifyPageState` 让前端主动声明场景，原生双保险兜底

### 3. 示例页面升级
- `camera_capture.html` 改造为三段式流程：
  1. **介绍页**：展示拍照说明，未锁屏
  2. **拍照页**：锁定竖屏、真实相机取景、重力感应取景框、拍照按钮
  3. **结果页**：展示刚拍摄的照片，自动解锁，可重新拍摄或返回介绍
- 新增按钮逻辑：`gotoCapturePage()`、`capturePhoto()`、`showResultPage()` 等
- 拍照后通过 `canvas.toDataURL` 生成图片并在结果页显示
- 前端 JS 调用 `enterCameraMode` / `exitCameraMode` / `notifyPageState` 保证原生状态同步

### 4. Manifest & 菜单
- `AndroidManifest.xml` 新增 Activity 配置（`configChanges` 补充 `screenLayout|uiMode`）
- WebView 菜单入口更新至新的 Activity

### 5. 文档与错误日志
- 使用指南更新为 v2.0 版（详细说明新接口与前端配合方式）
- 新增《编译错误快速解决指南》与《错误修复日志》记录

## 📁 文件结构变更

```
seachaltest/
├── src/main/java/com/seachal/seachaltest/webview/
│   ├── DynamicCaptureWebViewActivity.kt  # ✅ 全新 Activity
│   └── WebViewMenuActivity.kt            # 🔄 菜单入口更新
├── src/main/res/layout/
│   └── activity_dynamic_capture_webview.xml  # ✅ 新布局
├── src/main/assets/
│   └── camera_capture.html               # 🔄 示例页面升级
├── src/main/AndroidManifest.xml          # 🔄 新 Activity 注册
├── 动态屏幕方向控制WebView使用指南.md        # 🔄 文档更新
├── 动态屏幕方向控制WebView错误修复日志.md     # 🔄 记录新问题解决
└── 编译错误快速解决指南.md                   # ✅ 新增辅助文档
```

## 🔧 技术要点

### 原生部分
- Activity 默认 `screenOrientation="unspecified"`
- 利用 `lockOrientation` / `unlockOrientation` 管理状态
- `cameraUrlKeywords` 支持传入自定义关键字
- `dispatchOrientationToWeb()` 下发状态
- 权限流程兼顾系统权限与 WebRTC 权限请求
- 退出时确保解锁 & 清理 WebView

### 前端协作
- 新接口 `AndroidCaptureBridge` 必须在拍照页加载即刻绑定
- 调用 `enterCameraMode()` → 原生锁竖屏 → 取景框提示更新
- 调用 `exitCameraMode()` → 原生恢复自动旋转 → 适配其他页面
- 监听 `AndroidCaptureClient.onOrientationChanged` 更新 UI
- 示例页面提供可直接复用的 JS 模板

## 🧪 测试记录

| 场景 | 结果 | 说明 |
|------|------|------|
| 进入 Activity | ✅ | 默认横竖屏切换正常，权限弹窗友好 |
| 进入拍照页 | ✅ | 自动锁竖屏，取景框提示变为竖屏 |
| 旋转设备 | ✅ | JS 回调触发，取景框缩放随重力感应变化 |
| 获取相机画面 | ✅ | getUserMedia 正常打开后置摄像头 |
| 离开拍照页 | ✅ | 自动解除锁定，继续横竖屏切换 |
| 返回键 | ✅ | 若仍锁定则先解锁再退出 |
| 权限拒绝 | ✅ | 提示用户，拍照功能禁用 |
| WebRTC 权限 | ✅ | WebView 自动授权已获系统权限 |

## 🐛 已解决问题

1. **setAppCacheEnabled 已移除** → 彻底删除调用（保留现代缓存方案）
2. **Activity 重构需求** → 新建 `DynamicCaptureWebViewActivity`，废弃旧实现
3. **取景框无重力感应** → 原生回调 + 前端监听双机制完成
4. **取景框未显示真实画面** → 新增 `getUserMedia` 示例并保证权限链路

## 📚 后续建议

- 根据业务实际 URL 更新 `EXTRA_CAMERA_KEYWORDS`
- 前端整合示例代码，保持状态同步
- 若需多模式（横屏拍照等），可扩展 `notifyPageState` 枚举
- 结合实际项目接入埋点（锁屏、解锁、权限、拍照完成等）

## ✅ 总结

- 已满足“同一 WebView 容器内的拍照页锁竖屏、离开后恢复”的完整流程
- 原生与前端协作方式清晰，并提供演示页面与详细文档
- 代码质量、注释、日志及错误记录齐全，便于维护
- 当前版本可直接用于产品验收与进一步整合
