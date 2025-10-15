# 动态屏幕方向控制 WebView 使用指南

## 📋 概述

`DynamicOrientationWebViewActivity` 是一个专为拍照功能设计的 WebView 容器，支持网页通过 JavaScript 接口动态控制屏幕方向。主要特点：

- **默认状态**：支持横竖屏自动切换
- **拍照模式**：锁定竖屏显示，拍照框支持重力感应
- **智能切换**：拍照完成后可自动恢复横竖屏切换
- **完整功能**：保留所有 WebView 标准功能

## 🎯 核心功能

### 1. 屏幕方向控制
```mermaid
flowchart TD
    A[WebView 启动] --> B[默认支持横竖屏切换]
    B --> C{网页调用拍照功能?}
    C -->|是| D[锁定竖屏方向]
    C -->|否| B
    D --> E[显示拍照界面]
    E --> F[拍照框支持重力感应]
    F --> G{拍照完成?}
    G -->|是| H[解锁屏幕方向]
    G -->|否| E
    H --> I[恢复横竖屏切换]
    I --> B
```

### 2. JavaScript 接口

| 方法名 | 功能描述 | 返回值 |
|--------|----------|--------|
| `lockPortraitOrientation()` | 锁定屏幕为竖屏方向 | 无 |
| `lockLandscapeOrientation()` | 锁定屏幕为横屏方向 | 无 |
| `unlockOrientation()` | 解锁屏幕方向，恢复自动切换 | 无 |
| `getCurrentOrientation()` | 获取当前屏幕方向 | 1-竖屏，2-横屏，0-未指定 |
| `isOrientationLocked()` | 获取屏幕方向锁定状态 | true-已锁定，false-未锁定 |
| `getLockedOrientation()` | 获取当前锁定的方向 | 1-竖屏，2-横屏，0-未锁定 |
| `log(message)` | 输出日志到 Android 控制台 | 无 |
| `showToast(message)` | 显示 Toast 提示信息 | 无 |

## 🚀 使用方法

### 1. 在 WebView 菜单中启动

1. 运行 Android 应用
2. 进入 "WebView示例菜单"
3. 选择 "🔄 动态屏幕方向控制浏览器"
4. 系统会自动加载演示页面

### 2. 通过 Intent 启动

```kotlin
val intent = Intent(this, DynamicOrientationWebViewActivity::class.java)
intent.putExtra("url", "your_webpage_url") // 可选，默认加载演示页面
startActivity(intent)
```

### 3. 网页端 JavaScript 调用示例

```javascript
// 进入拍照模式
function enterCameraMode() {
    if (typeof window.AndroidInterface !== 'undefined') {
        // 锁定竖屏
        window.AndroidInterface.lockPortraitOrientation();
        window.AndroidInterface.showToast('已进入拍照模式');
        
        // 更新UI状态
        updateCameraUI();
    }
}

// 退出拍照模式
function exitCameraMode() {
    if (typeof window.AndroidInterface !== 'undefined') {
        // 解锁屏幕方向
        window.AndroidInterface.unlockOrientation();
        window.AndroidInterface.showToast('已退出拍照模式');
        
        // 恢复正常UI
        restoreNormalUI();
    }
}

// 检查当前状态
function checkOrientationStatus() {
    if (typeof window.AndroidInterface !== 'undefined') {
        const isLocked = window.AndroidInterface.isOrientationLocked();
        const currentOrientation = window.AndroidInterface.getCurrentOrientation();
        
        console.log('屏幕锁定状态:', isLocked);
        console.log('当前方向:', currentOrientation);
    }
}

// 监听屏幕方向变化（由原生回调）
window.onOrientationChanged = function(orientation) {
    console.log('屏幕方向已改变:', orientation);
    // 更新拍照框的重力感应效果
    updateCameraFrameOrientation(orientation);
};
```

## 📱 拍照功能实现流程

### 1. 标准拍照流程
```mermaid
sequenceDiagram
    participant W as 网页
    participant A as Android Interface
    participant S as 系统
    
    W->>A: 调用 lockPortraitOrientation()
    A->>S: 设置屏幕方向为竖屏
    S->>W: 屏幕锁定完成
    W->>W: 显示拍照界面
    W->>W: 用户进行拍照操作
    W->>A: 调用 unlockOrientation()
    A->>S: 恢复屏幕方向自动切换
    S->>W: 屏幕解锁完成
```

### 2. 重力感应支持

拍照框和文案支持重力感应的实现方式：

```css
/* 拍照框重力感应样式 */
.camera-frame {
    transition: transform 0.3s ease;
}

/* 根据屏幕方向调整 */
@media (orientation: landscape) {
    .camera-frame {
        transform: translate(-50%, -50%) scale(0.8);
    }
}

@media (orientation: portrait) {
    .camera-frame {
        transform: translate(-50%, -50%) scale(1);
    }
}
```

```javascript
// JavaScript 重力感应处理
window.onOrientationChanged = function(orientation) {
    const cameraFrame = document.querySelector('.camera-frame');
    const orientationText = document.querySelector('.orientation-text');
    
    if (orientation === 2) { // 横屏
        cameraFrame.style.transform = 'translate(-50%, -50%) scale(0.8)';
        orientationText.textContent = '请横屏拍照';
    } else { // 竖屏
        cameraFrame.style.transform = 'translate(-50%, -50%) scale(1)';
        orientationText.textContent = '请竖屏拍照';
    }
};
```

## ⚙️ Activity 配置说明

### AndroidManifest.xml 配置

```xml
<activity
    android:name=".webview.DynamicOrientationWebViewActivity"
    android:exported="false"
    android:label="🔄 动态屏幕方向控制浏览器"
    android:configChanges="orientation|screenSize|keyboardHidden|screenLayout|uiMode"
    android:screenOrientation="unspecified"
    android:theme="@style/AppTheme" />
```

**关键配置说明：**
- `android:screenOrientation="unspecified"`：默认支持横竖屏切换
- `android:configChanges`：处理配置变化，避免 Activity 重建
- `android:theme="@style/AppTheme"`：使用标准主题，保留标题栏

## 🔧 技术实现细节

### 1. 屏幕方向控制机制

```kotlin
// 锁定竖屏
@JavascriptInterface
fun lockPortraitOrientation() {
    runOnUiThread {
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        isOrientationLocked = true
        currentLockedOrientation = ORIENTATION_PORTRAIT
    }
}

// 解锁屏幕方向
@JavascriptInterface
fun unlockOrientation() {
    runOnUiThread {
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        isOrientationLocked = false
        currentLockedOrientation = ORIENTATION_UNSPECIFIED
    }
}
```

### 2. 配置变化处理

```kotlin
override fun onConfigurationChanged(newConfig: Configuration) {
    super.onConfigurationChanged(newConfig)
    
    // 通知网页屏幕方向已改变
    webView.evaluateJavascript(
        "if (typeof window.onOrientationChanged === 'function') { " +
        "window.onOrientationChanged(${getCurrentOrientation()}); }",
        null
    )
}
```

### 3. 生命周期管理

```kotlin
override fun onDestroy() {
    super.onDestroy()
    
    // 清理 WebView
    webView.apply {
        stopLoading()
        webViewClient = null
        webChromeClient = null
        removeAllViews()
        destroy()
    }
    
    // 解锁屏幕方向
    if (isOrientationLocked) {
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    }
}
```

## 🎨 UI 设计特点

### 1. 拍照界面设计

- **拍照框**：居中显示，支持重力感应缩放
- **方向指示器**：实时显示当前屏幕方向和锁定状态
- **操作按钮**：进入/退出拍照模式，模拟拍照功能
- **状态信息**：显示屏幕方向锁定状态和当前方向

### 2. 交互体验

- **平滑过渡**：屏幕方向切换时有平滑动画效果
- **即时反馈**：操作后立即显示 Toast 提示信息
- **状态同步**：界面状态与实际屏幕方向保持同步

## 📋 测试用例

### 1. 基础功能测试

| 测试项 | 操作步骤 | 预期结果 |
|--------|----------|----------|
| 默认状态 | 启动 Activity | 支持横竖屏自动切换 |
| 锁定竖屏 | 点击"进入拍照模式" | 屏幕锁定为竖屏 |
| 解锁屏幕 | 点击"退出拍照模式" | 恢复横竖屏切换 |
| 状态显示 | 查看状态信息 | 正确显示当前状态 |

### 2. 重力感应测试

| 测试项 | 操作步骤 | 预期结果 |
|--------|----------|----------|
| 竖屏拍照框 | 竖屏状态下进入拍照模式 | 拍照框正常大小显示 |
| 横屏拍照框 | 横屏状态下旋转设备 | 拍照框缩放适应屏幕 |
| 方向指示 | 旋转设备 | 方向指示器实时更新 |

### 3. 页面跳转测试

| 测试项 | 操作步骤 | 预期结果 |
|--------|----------|----------|
| 拍照模式跳转 | 拍照模式下点击"其他页面" | 自动解锁后跳转 |
| 正常模式跳转 | 非拍照模式下页面跳转 | 直接跳转，保持状态 |
| 返回按键 | 按返回键 | 网页后退或退出应用 |

## 🐛 常见问题与解决方案

### 1. JavaScript 接口不可用

**问题**：网页中调用 `window.AndroidInterface` 提示未定义

**解决方案**：
```javascript
// 检查接口可用性
function checkAndroidInterface() {
    if (typeof window.AndroidInterface === 'undefined') {
        console.error('Android接口不可用，请在Android WebView中运行');
        return false;
    }
    return true;
}

// 使用前检查
if (checkAndroidInterface()) {
    window.AndroidInterface.lockPortraitOrientation();
}
```

### 2. 屏幕方向锁定失效

**问题**：调用锁定方法后屏幕仍可旋转

**解决方案**：
- 检查 AndroidManifest.xml 中的 `configChanges` 配置
- 确保没有其他代码重置了 `requestedOrientation`
- 查看 Android 日志确认方法是否被正确调用

### 3. 重力感应效果不明显

**问题**：拍照框的重力感应效果不够明显

**解决方案**：
```css
.camera-frame {
    transition: all 0.5s cubic-bezier(0.25, 0.46, 0.45, 0.94);
}

/* 增强横屏效果 */
@media (orientation: landscape) {
    .camera-frame {
        transform: translate(-50%, -50%) scale(0.7) rotate(1deg);
        border-color: #ff6b6b;
    }
}
```

### 4. Activity 重建问题

**问题**：屏幕旋转时 Activity 被重建，状态丢失

**解决方案**：
- 确保 AndroidManifest.xml 中正确配置了 `configChanges`
- 在 `onSaveInstanceState` 中保存状态
- 在 `onCreate` 中恢复状态

## 📚 扩展功能建议

### 1. 多种拍照模式

```javascript
// 扩展拍照模式
const CAMERA_MODES = {
    PORTRAIT: 'portrait',      // 竖屏拍照
    LANDSCAPE: 'landscape',    // 横屏拍照
    SQUARE: 'square',         // 方形拍照
    PANORAMA: 'panorama'      // 全景拍照
};

function setCameraMode(mode) {
    switch(mode) {
        case CAMERA_MODES.PORTRAIT:
            window.AndroidInterface.lockPortraitOrientation();
            break;
        case CAMERA_MODES.LANDSCAPE:
            window.AndroidInterface.lockLandscapeOrientation();
            break;
        // ... 其他模式
    }
}
```

### 2. 拍照参数配置

```javascript
// 拍照参数配置
const cameraConfig = {
    quality: 0.8,           // 图片质量
    maxWidth: 1920,         // 最大宽度
    maxHeight: 1080,        // 最大高度
    format: 'jpeg',         // 图片格式
    orientationLock: true   // 是否锁定方向
};

function configureCameraSettings(config) {
    window.AndroidInterface.setCameraConfig(JSON.stringify(config));
}
```

### 3. 批量拍照功能

```javascript
// 批量拍照
let captureCount = 0;
const maxCaptures = 5;

function startBatchCapture() {
    window.AndroidInterface.lockPortraitOrientation();
    window.AndroidInterface.startBatchMode(maxCaptures);
}

function captureNext() {
    if (captureCount < maxCaptures) {
        window.AndroidInterface.capture();
        captureCount++;
    } else {
        finishBatchCapture();
    }
}

function finishBatchCapture() {
    window.AndroidInterface.unlockOrientation();
    window.AndroidInterface.endBatchMode();
    captureCount = 0;
}
```

## 📄 相关文档

- [WebView 相机功能使用指南](./WebView相机功能使用指南.md)
- [WebView 标准浏览模式使用指南](./WebView标准浏览模式使用指南.md)
- [WebView JavascriptInterface 接口文档](./WebView%20JavascriptInterface%20接口文档.md)

## 🔄 版本更新日志

### v1.0.0 (2025-01-27)
- ✨ 初始版本发布
- 🎯 实现基础屏幕方向控制功能
- 📱 支持拍照模式的竖屏锁定
- 🔄 支持重力感应的拍照框效果
- 📋 完整的 JavaScript 接口文档
- 🎨 美观的演示界面设计

---

**作者**: Seachal  
**创建时间**: 2025-01-27  
**最后更新**: 2025-01-27
