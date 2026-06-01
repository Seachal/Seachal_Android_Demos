# WebView H5 表单软键盘避让技术说明

> 适用页面：`WebViewH5FormSimpleActivity` + `assets/bank_card_change_form_test.html`  
> 现象：点击底部「备注」等输入框弹出软键盘后，当前输入框与「确认修改」按钮仍保持在键盘上方可见区域，未被遮挡。

---

## 1. 结论摘要

| 维度 | 是否在本项目中显式实现 | 作用 |
|------|------------------------|------|
| **Android Activity 代码** | 否 | `WebViewH5FormSimpleActivity` 未编写键盘监听、`scrollTo`、自定义 `WindowInsets` 等逻辑 |
| **AndroidManifest `windowSoftInputMode`** | 否（使用系统默认） | 未对该 Activity 单独配置，走 `adjustUnspecified` 等默认策略 |
| **H5 JavaScript** | 否 | 无 `focusin` + `scrollIntoView`、`visualViewport` 监听等键盘专用脚本 |
| **H5 布局/CSS** | 部分 | 可滚动页面、`padding-bottom`、底部 `fixed` 按钮等影响可视区域，但**不是**专门的「键盘避让 API」 |
| **WebView / Chromium 内核** | 是（内置） | 输入框获焦后，内核会将焦点元素滚入可视区域 |
| **Android 窗口 + IME 系统** | 是（默认协作） | 软键盘弹出时通常缩小 Activity 内容区（多为 `adjustResize` 效果），WebView 高度随之变化 |

**一句话**：当前效果主要来自 **Android 系统默认软键盘模式 + WebView（Chromium）内置滚入视口行为** 的分层协作；**不是** Native 与 H5 约定好的双端协议，也**不是**本 Demo 里单独写的一套避让代码。

若线上真实「学科网」H5 另有 `scrollIntoView`、`visualViewport`、flex 布局等，则会在该分层之上再叠加 **H5 业务实现**，与本 Demo 的 assets 页可能不同。

---

## 2. 本仓库代码审计

### 2.1 Android 端：`WebViewH5FormSimpleActivity.kt`

```kotlin
// 仅：setContentView → WebView 全屏 → loadUrl → 常规 WebSettings
// 无：windowSoftInputMode 代码设置
// 无：ViewTreeObserver / OnApplyWindowInsetsListener
// 无：webView.scrollTo / evaluateJavascript 在键盘弹出时滚动
```

布局 [`activity_webview_h5_form_simple.xml`](src/main/res/layout/activity_webview_h5_form_simple.xml) 根节点即为 `match_parent` 的 `WebView`，无 `ScrollView`、无 `android:fitsSystemWindows` 包裹。

### 2.2 Manifest

[`AndroidManifest.xml`](src/main/AndroidManifest.xml) 中 `WebViewH5FormSimpleActivity` 注册片段：

```xml
<activity
    android:name=".webview.WebViewH5FormSimpleActivity"
    android:exported="false"
    android:label="更换银行卡" />
```

- **未设置** `android:windowSoftInputMode`
- **未设置** `android:configChanges` 中的 `keyboardHidden`（键盘显示/隐藏会走默认 Activity 重建或 insets 流程，视系统版本而定）

应用主题为 `AppTheme`（`Theme.MaterialComponents.Light.DarkActionBar`），主题内也**未**定义 `android:windowSoftInputMode`。

因此有效配置为系统默认：

```text
stateUnspecified | adjustUnspecified
```

`adjustUnspecified` 表示：由系统根据窗口是否可滚动等内容，在 **`adjustResize`（缩小内容区）** 与 **`adjustPan`（平移窗口）** 之间自动选择。  
对本页这种 **可纵向滚动的 WebView 文档**，多数机型上会表现为 **缩小 WebView 可用高度**（类似 `adjustResize`）。

### 2.3 H5 端：`bank_card_change_form_test.html`

与软键盘相关的检索结果：

| 能力 | 是否存在 |
|------|----------|
| `scrollIntoView` / `element.focus()` 后滚动 | 否 |
| `visualViewport` / `resize` 监听键盘 | 否 |
| `interactive-widget=resizes-content`（viewport meta） | 否 |
| `position: fixed` 底部提交条 `.submit-wrap` | 是 |
| `body { padding-bottom: 80px }` | 是（主要为底部固定按钮留空，避免内容被挡，**非** IME 专用逻辑） |

表单为普通 `<input>`，依赖浏览器/WebView 默认焦点与滚动行为。

---

## 3. 机制详解：软键盘弹出时发生了什么

### 3.1 分层模型

```mermaid
sequenceDiagram
    participant User as 用户点击输入框
    participant IME as 系统输入法IME
    participant WM as WindowManager_Activity
    participant WV as WebView_Chromium
    participant DOM as H5_DOM

    User->>DOM: focus 备注 input
    DOM->>WV: 通知焦点元素
    User->>IME: 弹出软键盘
    IME->>WM: 上报 IME Insets 高度
    WM->>WM: adjustUnspecified 常表现为缩小内容区域
    WM->>WV: WebView layout 高度减小
    WV->>DOM: 布局视口/可视区域变化
    WV->>DOM: 内置逻辑 scroll focused element into view
    DOM-->>User: 输入框与底部按钮出现在键盘上方
```

### 3.2 Android / 窗口层

1. **IME 显示**：系统为输入法保留屏幕底部区域。
2. **`windowSoftInputMode` 默认行为**：Activity 的 **内容根布局**（此处为带 ActionBar 的 `AppCompatActivity` 内容区）高度被压缩，**WebView 的 `layout_height` 实际绘制区域变矮**。
3. **ActionBar**：仍占据顶部；WebView 占据剩余空间；键盘不覆盖「窗口内容区」中 WebView 分配给键盘以上的部分。

本 Demo **没有**在 Native 侧手动计算 `keyboardHeight` 再去改 WebView 的 `marginBottom`。

### 3.3 WebView（Chromium）层

Android `WebView` 基于 Chromium，对 `<input>` / `<textarea>` 获焦时通常具备：

- 与 IME 协作的 **文本输入连接**（`InputConnection`）
- 在键盘显示、可视区域变矮后，**将焦点节点滚入可见区域**（内部实现，非业务 JS 必写）

因此即使 H5 未写 `scrollIntoView`，底部「备注」获焦后页面仍常向上滚动，使光标行出现在键盘上方。

### 3.4 H5 / CSS 层（间接参与）

1. **文档可滚动**：表单字段总高度超过一屏时，`body` 可滚动，为「滚入视口」提供空间。
2. **`padding-bottom: 80px`**：为底部 `position: fixed` 的「确认修改」预留空隙，减少最后一项被 **固定底栏** 挡住的情况；键盘弹出后，底栏在移动 WebView 中往往仍贴在 **可视区域底部**（键盘上沿），与截图现象一致。
3. **无键盘专用 JS**：本 Demo **不保证**在所有机型、WebView 版本、远程 H5 上行为一致；生产页若需强一致，应在 H5 或 Native 显式加固（见第 6 节）。

---

## 4. 三种实现方式对比

| 方式 | 典型做法 | 本 Demo |
|------|----------|---------|
| **纯 Android** | `android:windowSoftInputMode="adjustResize|adjustPan"`；`WindowInsetsCompat` 监听 IME；Native 容器 `NestedScrollView` | 仅默认 `adjustUnspecified`，无额外代码 |
| **纯 H5** | `focusin` + `target.scrollIntoView({ block: 'center' })`；`visualViewport.addEventListener('resize')` | 未实现 |
| **协作** | Native 设 `adjustResize` + H5 监听 `visualViewport` 微调；或 JSBridge 传 `keyboardHeight` | **事实上的** 系统默认 + Chromium 内置，**无** 约定协议 |

当前属于：**系统 + 内核的隐式协作**，而非业务双端联调。

---

## 5. 与截图现象的对应关系

你提供的两张截图可理解为：

1. **未弹键盘**：备注框获焦（光标），页面未上推或上推较少。
2. **已弹键盘**：WebView 可视高度变小，页面内容上移，「备注」输入行与灰色「确认修改」位于键盘上方。

这与下列因素一致：

- WebView 高度随 IME **被压缩**（Android 默认 resize 路径）
- Chromium 将 **焦点输入框** 滚入可见区域
- 底部 **fixed** 提交条随 **layout/visual viewport** 落在键盘之上（移动端 WebView 常见表现）

**不能**据此推断「学科网线上页」也一定零 H5 代码；线上包可能还有 Vue/React 组件、第三方 UI 库的内置处理，需对 **真实 URL** 单独审计。

---

## 6. 风险与加固建议

### 6.1 为何默认行为不够可靠

- 不同 **厂商 ROM**、**Android 版本** 对 `adjustUnspecified` 选择不同。
- **`position: fixed`** 底栏在部分 WebView 版本上与键盘同时存在时会出现遮挡、抖动、双滚动条。
- **全屏/沉浸式**、**刘海屏**、`adjustNothing` 等会打破当前 Demo 表现。
- **远程 H5** 若自行 `height: 100vh` 或禁止滚动，可能导致无法上推。

### 6.2 推荐加固（按优先级）

**Android（Manifest，建议显式声明）**

```xml
<activity
    android:name=".webview.WebViewH5FormSimpleActivity"
    android:windowSoftInputMode="adjustResize|stateHidden"
    ... />
```

若 `adjustResize` 无效（如 `fullscreen`、特殊 Theme），可尝试 `adjustPan`，或在 Android 11+ 使用 `WindowInsetsCompat.Type.ime()` 计算 padding 后设置 `webView.setPadding`。

**H5（生产页建议）**

```javascript
document.addEventListener('focusin', function (e) {
  var el = e.target;
  if (el && (el.tagName === 'INPUT' || el.tagName === 'TEXTAREA')) {
    setTimeout(function () {
      el.scrollIntoView({ block: 'center', behavior: 'smooth' });
    }, 300);
  }
});
```

配合：

```html
<meta name="viewport" content="width=device-width, initial-scale=1.0, interactive-widget=resizes-content">
```

（`interactive-widget` 需评估对布局的影响，Chrome 108+ / 部分 WebView 支持。）

**双端协作（强一致场景）**

- Native 监听 IME inset，通过 `evaluateJavascript` 将 `keyboardHeight` 传给 H5。
- H5 用 CSS 变量抬高底部 fixed 栏：`bottom: var(--keyboard-height, 0px)`。

---

## 7. 如何验证「到底是谁在避让」

| 实验 | 操作 | 若仍不被挡 → 说明 |
|------|------|-------------------|
| A | Manifest 改为 `adjustNothing` | 仍有避让 → 主要靠 H5/内核滚动 |
| B | H5 去掉 `padding-bottom`、底栏改文档流 | 对比 fixed 底栏影响 |
| C | 在 H5 禁止 `body { overflow }` 滚动 | 若失效 → 依赖文档可滚动 |
| D | 加载无键盘脚本的纯静态长表单 | 与当前 Demo 对比 |
| E | 使用 Chrome DevTools Remote Debugging 看 `visualViewport.height` 变化 | 区分 resize 与 pan |

---

## 8. 相关文件索引

| 文件 | 说明 |
|------|------|
| [`WebViewH5FormSimpleActivity.kt`](src/main/java/com/seachal/seachaltest/webview/WebViewH5FormSimpleActivity.kt) | 简洁版容器，无键盘逻辑 |
| [`activity_webview_h5_form_simple.xml`](src/main/res/layout/activity_webview_h5_form_simple.xml) | 全屏 WebView |
| [`bank_card_change_form_test.html`](src/main/assets/bank_card_change_form_test.html) | 本地模拟表单 H5 |
| [`AndroidManifest.xml`](src/main/AndroidManifest.xml) | Activity 注册（当前无 `windowSoftInputMode`） |
| [`WebViewH5FormTestActivity.kt`](src/main/java/com/seachal/seachaltest/webview/WebViewH5FormTestActivity.kt) | 完整版（顶部原生面板，键盘行为与简洁版同源） |

---

## 9. 修订记录

| 日期 | 说明 |
|------|------|
| 2025-06-01 | 初版：基于 seachaltest 仓库代码审计与 WebView/IME 默认机制整理 |
