
# 锁定 Activity 与网页重力感应实现说明

> 文档目的：记录 Android 原生与前端网页在动态拍照场景中，如何协同实现“Activity 锁定竖屏 + 网页取景框重力感应”的技术细节，便于团队成员快速理解和调试。

## 1. WebView 调试模式

- 在 `DynamicCaptureWebViewActivity` 的 `setupWebView()` 中调用 `WebView.setWebContentsDebuggingEnabled(true)`，即可在开发环境下通过 Chrome DevTools 检查 WebView 内部页面。
- 使用步骤：
  1. 手机通过 USB 连接电脑，并开启「开发者选项→USB 调试」。
  2. 在桌面 Chrome 地址栏输入 `chrome://inspect`。
  3. 选择对应设备与 WebView 页面，即可打开 DevTools 查看 DOM、Console、Network 等信息。
- 仅建议在测试/开发环境启用，生产环境需关闭该开关。

## 2. Activity 层的屏幕方向控制

- 原生入口：`DynamicCaptureWebViewActivity`。
- 核心属性：`requestedOrientation`。通过设置为 `ActivityInfo.SCREEN_ORIENTATION_PORTRAIT` 或 `SCREEN_ORIENTATION_UNSPECIFIED`，控制 Activity 锁定或解锁方向。
- 触发时机：
  - **进入拍照页**：`enterCameraMode()` -> `lockOrientation()` -> Activity 锁竖屏。
  - **离开拍照页/跳到结果页**：`exitCameraMode()`/`notifyPageState('result')` -> `unlockOrientation()` -> Activity 恢复自动旋转。
- 兜底策略：
  - 在 `evaluateUrlForOrientation()` 中匹配拍照页关键字，确保即使前端漏调用 JS 也能锁屏。
  - 在 `onBackPressed()`、`onDestroy()` 等生命周期中统一解除锁屏，避免残留。

## 3. 网页端重力感应实现

### 3.1 原生 → 网页回调

- 原生方法 `dispatchOrientationToWeb()` 会执行以下脚本：
  ```javascript
  (function() {
      if (window.AndroidCaptureClient && typeof window.AndroidCaptureClient.onOrientationChanged === 'function') {
          window.AndroidCaptureClient.onOrientationChanged(orientation, locked, lockedOrientation);
      } else if (typeof window.onOrientationChanged === 'function') {
          window.onOrientationChanged(orientation, locked);
      }
  })();
  ```
- 参数说明：
  - `orientation`：1=竖屏，2=横屏
  - `locked`：是否被原生锁定
  - `lockedOrientation`：锁定方向
- 前端在 `camera_capture.html` 中实现：
  ```javascript
  window.AndroidCaptureClient = {
      onOrientationChanged(orientation, locked, lockedOrientation) {
          // 根据 orientation 更新取景框 transform、提示文案
      }
  };
  ```
- 效果：当用户旋转设备或原生锁定方向变化时，前端会收到回调并调整 UI。

### 3.2 网页重力传感兜底

- 若原生回调存在延迟或未触发，网页通过浏览器 `deviceorientation` 事件自行感知：
  ```javascript
  window.addEventListener('deviceorientation', event => {
      if (!cameraMode) return;
      const portrait = Math.abs(event.beta) > Math.abs(event.gamma);
      const orientation = portrait ? 1 : 2;
      // 主动调用 AndroidCaptureClient.onOrientationChanged 更新 UI
  });
  ```
- 优点：即使原生层未回调（如离线调试 H5），取景框仍能随设备旋转调整。

## 4. 前端取景框更新逻辑

- 取景框 DOM：
  ```html
  <div class="camera-frame" id="cameraFrame"></div>
  <div class="orientation-info" id="orientationInfo">方向: 未知</div>
  ```
- 回调中根据方向调整样式：
  ```javascript
  if (orientation === 2) {
      cameraFrame.style.transform = 'translate(-50%, -50%) scale(0.8)';
      orientationInfo.innerText = locked ? '方向: 横屏 (锁定)' : '方向: 横屏';
  } else {
      cameraFrame.style.transform = 'translate(-50%, -50%) scale(1)';
      orientationInfo.innerText = locked ? '方向: 竖屏 (锁定)' : '方向: 竖屏';
  }
  ```
- 同时更新状态卡片（`屏幕方向状态 / 当前方向 / 锁定方向`），方便调试与演示。

## 5. JS Bridge 交互流程

| 场景 | H5 调用 | 原生响应 | 说明 |
|------|---------|----------|------|
| 进入拍照页 | `AndroidCaptureBridge.enterCameraMode()` | `lockOrientation()` | 锁定竖屏，启动相机 |
| 拍照完成 | `AndroidCaptureBridge.notifyPageState('result')` | `unlockOrientation()` | 跳结果页并恢复自动旋转 |
| 退出拍照 | `AndroidCaptureBridge.exitCameraMode()` | `unlockOrientation()` | 退出到介绍页 |
| 前端兜底 | `notifyPageState('camera'/'default')` | `lock/unlockOrientation()` | 防止遗漏调用 |

## 6. 调试建议

1. **观察屏幕方向变化**：使用 Logcat 过滤 `DynamicCaptureWeb`，查看 `Lock orientation` / `Unlock orientation` 日志。
2. **验证 Web 回调**：在 Chrome DevTools Console 中打印 `window.lastOrientation` 或在 `onOrientationChanged` 内加日志。
3. **重力感应模拟**：DevTools 中可通过 Sensors 工具模拟设备方向，验证取景框缩放动画。
4. **权限链路**：确保系统权限（CAMERA / RECORD_AUDIO）以及 WebRTC 权限（WebChromeClient.onPermissionRequest）均正确授予。

---

如需扩展横屏拍照模式，可在 JS Bridge 中新增 `enterLandscapeMode()`，对应调用 `lockOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE)`，网页端根据返回的 `lockedOrientation` 调整 UI。 

