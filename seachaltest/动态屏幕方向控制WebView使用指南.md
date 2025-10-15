# 动态屏幕方向控制 WebView 使用指南

## 📋 概述

`DynamicCaptureWebViewActivity` 是一个专为网页拍照场景设计的 WebView 容器，满足以下需求：

- Activity 默认支持横竖屏自动切换
- 网页进入拍照页时自动锁定竖屏，离开后解除锁定
- 原生通过 JavaScript 接口与网页协作，实时通知屏幕方向变化
- 示范网页包含真实相机取景（基于 getUserMedia）与重力感应示例
- 完整保留 WebView 常规能力（权限处理、生命周期、安全设置等）

## 🎯 核心功能

### 1. 屏幕方向控制
```mermaid
flowchart TD
    A[WebView 启动] --> B[默认支持横竖屏]
    B --> C{进入拍照页?}
    C -->|是| D[锁定竖屏]
    C -->|否| B
    D --> E[前端显示真实取景]
    E --> F[收到重力感应事件]
    F --> G{页面退出拍照模式?}
    G -->|是| H[解除锁定]
    G -->|否| E
    H --> B
```

### 2. JavaScript 接口

> 所有接口挂载在 `window.AndroidCaptureBridge`（兼容旧接口 `AndroidInterface`）。

| 方法名 | 功能描述 | 返回值 |
|--------|----------|--------|
| `enterCameraMode()` | 通知原生进入拍照模式并锁定竖屏 | 无 |
| `exitCameraMode()` | 通知原生退出拍照模式，恢复自动旋转 | 无 |
| `notifyPageState(state)` | 显式声明当前页面状态：`camera` / `result` / `default` 等 | 无 |
| `getCurrentOrientation()` | 当前屏幕方向 (`1`=竖屏、`2`=横屏、`0`=未知) | Int |
| `isOrientationLocked()` | 是否处于锁定状态 | Boolean |
| `getLockedOrientation()` | 已锁定的方向（与上同） | Int |
| `log(message)` | 输出日志到 Logcat | 无 |
| `showToast(message)` | 显示原生 Toast 提示 | 无 |

前端还可以通过 `window.AndroidCaptureClient.onOrientationChanged(orientation, locked, lockedOrientation)` 接收方向变化事件以更新 UI。

## 🚀 使用方法

### 网页流程概览
1. **介绍页**：`camera_capture.html` 首屏展示操作说明，不触发锁屏。
2. **拍照页**：点击“开始体验/重新拍摄”进入，原生锁定竖屏、启动相机，取景框实时响应重力感应。
3. **结果页**：拍照按钮完成后自动跳转，显示上一页面捕获的图片并自动解锁屏幕。用户可返回介绍页或重新拍摄。

### 前端交互示意
```javascript
function gotoCapturePage() {
  AndroidCaptureBridge.enterCameraMode?.(); // 原生锁竖屏
  AndroidCaptureBridge.notifyPageState?.('camera');
}

function capturePhoto() {
  // 拍照并展示结果
  AndroidCaptureBridge.exitCameraMode?.();
  AndroidCaptureBridge.notifyPageState?.('result');
}
```

## 📱 拍照功能实现流程
```mermaid
sequenceDiagram
    participant Intro as 介绍页
    participant Capture as 拍照页
    participant Native as 原生桥接
    participant Result as 结果页

    Intro->>Capture: 用户点击开始体验
    Capture->>Native: enterCameraMode + notifyPageState('camera')
    Native->>Capture: Activity 锁竖屏、开启相机
    Capture->>Capture: 用户拍照
    Capture->>Native: exitCameraMode + notifyPageState('result')
    Native->>Result: 解锁屏幕，跳转展示照片
    Result->>Capture: 重新拍摄
    Result->>Intro: 返回介绍
```

## 🎨 前端示例页面要点
- **介绍页 (`sectionIntro`)**：简单说明，调用 `gotoCapturePage()` 进入拍照页。
- **拍照页 (`sectionCapture`)**：
  - `enterCameraMode()` + `notifyPageState('camera')`
  - `startCamera()` 打开 `getUserMedia`
  - `capturePhoto()` 将视频帧绘制到 canvas 并跳转结果页
  - `deviceorientation` + `AndroidCaptureClient.onOrientationChanged` 更新取景框
- **结果页 (`sectionResult`)**：展示 `capturedDataUrl`，提供“重新拍摄/返回介绍”操作并通知原生解锁或重新锁定。

## 📱 前端重力感应与取景框

- 原生会在 `onConfigurationChanged` 时调用 `dispatchOrientationToWeb()` 下发事件
- 前端可在回调中使用 CSS 变换（`transform: scale(...)`）调整取景框
- 示例页面通过 `deviceorientation` 事件兜底，确保 UI 与物理方向一致

```javascript
window.addEventListener('deviceorientation', (event) => {
  if (Math.abs(event.beta) > Math.abs(event.gamma)) {
    // 竖屏
  } else {
    // 横屏
  }
});
```

## ⚙️ Activity 关键实现

### 1. URL 兜底逻辑
```kotlin
private fun evaluateUrlForOrientation(url: String) {
    val hit = cameraUrlKeywords.any { url.contains(it, ignoreCase = true) }
    if (hit) {
        lockOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT, "url-match")
        cameraModeActive = true
    } else if (cameraModeActive) {
        unlockOrientation("leave-camera-url")
        cameraModeActive = false
    }
}
```

### 2. JS Bridge 核心
```kotlin
@JavascriptInterface
fun enterCameraMode() {
    runOnUiThread {
        cameraModeActive = true
        lockOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT, "js-enter-camera")
    }
}

@JavascriptInterface
fun exitCameraMode() {
    runOnUiThread {
        cameraModeActive = false
        unlockOrientation("js-exit-camera")
    }
}

@JavascriptInterface
fun notifyPageState(state: String?) {
    when (state?.lowercase(Locale.ROOT)) {
        "camera", "capture" -> enterCameraMode()
        else -> exitCameraMode()
    }
}
```

### 3. Web 回调
```kotlin
private fun dispatchOrientationToWeb() {
    val orientation = getCurrentOrientation()
    val locked = isOrientationLocked
    val lockedOrientation = when (currentLockedOrientation) {
        ActivityInfo.SCREEN_ORIENTATION_PORTRAIT -> 1
        ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE -> 2
        else -> 0
    }
    webView.evaluateJavascript(
        "window.AndroidCaptureClient?.onOrientationChanged($orientation, $locked, $lockedOrientation);",
        null
    )
}
```

## 🔒 权限与安全

- Activity 首次进入时会申请 `CAMERA`、`RECORD_AUDIO`、`MODIFY_AUDIO_SETTINGS`
- 若网页通过 WebRTC 请求摄像头，`onPermissionRequest` 会把权限授予给 WebView
- 未授权时给出友好的提示与兜底处理

## 📄 Manifest 配置

```xml
<activity
    android:name=".webview.DynamicCaptureWebViewActivity"
    android:exported="false"
    android:label="🔄 动态屏幕方向控制浏览器"
    android:configChanges="orientation|screenSize|keyboardHidden|screenLayout|uiMode"
    android:screenOrientation="unspecified"
    android:theme="@style/AppTheme" />
```

## 🧪 测试建议

| 场景 | 验证点 |
|------|--------|
| 默认进入 | Activity 默认横竖屏正常、相机权限弹窗展示 |
| 跳转到拍照页 | 自动锁定竖屏、取景框提示更新 |
| 旋转设备 | 前端 UI 随重力感应切换（竖屏 ↔ 横屏） |
| 拍照完成跳其他页 | Activity 解锁方向、可继续横竖屏 |
| 返回键 | 若仍锁定，先解锁再退出 |
| 权限被拒绝 | 显示提示，功能降级 |

## 🧾 版本历史

- **v2.0 (2025-01-27)**
  - 新增 `DynamicCaptureWebViewActivity`
  - 完整实现网页锁屏/解锁 → 原生兜底 → 重力感应回调
  - 示例页面支持真实相机取景与取景框动画
  - 更新使用指南、错误日志、项目日志

- **v1.x**
  - 旧版 `DynamicOrientationWebViewActivity`
  - 仅提供锁竖屏/解锁的基础能力

## 📚 相关文档

- 《动态屏幕方向控制WebView项目完成总结》
- 《动态屏幕方向控制WebView错误修复日志》
- 《编译错误快速解决指南》
