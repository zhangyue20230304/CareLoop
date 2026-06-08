# Live2D Cubism 2.x Android WebView 渲染修复技术文档

## 背景

项目需要在 Android 悬浮窗(TYPE_APPLICATION_OVERLAY)中渲染 Live2D Cubism 2.x 角色(Pio)。技术路径为：Android WindowManager Overlay → WebView → WebGL Canvas → Live2D 渲染。整个过程经历了三次架构迭代，遇到并解决了多个底层渲染问题。

## 模型资产

- `model.moc`: Cubism 2.x 二进制模型文件(84KB)，包含网格拓扑、变形器链、部件层级
- `default-costume.png`: 1024x1024 纹理图集，所有部件(头发、眼睛、身体等)打包在一张图上
- `index.json`: 模型描述文件，定义纹理、布局、动作引用
- `motions/*.mtn`: 呼吸等动画关键帧文件

## 架构迭代

### 第一代：直接调用 Cubism 2.x Core SDK（失败）

```
WebView → live2d_core.min.js → Live2DModelWebGL → model.draw() → Canvas
```

**思路**：用最底层的 `Live2DModelWebGL` API 直接加载 .moc、绑定纹理、调用 draw()。

**致命问题**：角色部件完全散乱，四肢和五官分离，不构成人形。

### 第二代：L2Dwidget 封装库（失败）

```
WebView → L2Dwidget.min.js + L2Dwidget.0.min.js → Canvas
```

**思路**：用社区封装的 L2Dwidget 库，自动处理模型加载和渲染。

**致命问题**：webpack chunk 加载顺序错误 + Android WebView 环境下异步模型加载永不完成。

### 第三代：pixi-live2d-display（成功）

```
WebView → PixiJS 6.5.10 + pixi-live2d-display 0.4.0 + live2d_core.min.js → Canvas
```

**思路**：用 PixiJS 作为 2D WebGL 渲染框架，pixi-live2d-display 作为 Cubism 2.x 适配层。

**成功原因**：pixi-live2d-display 内部实现了完整的 Cubism 2.x 框架层，包括 MVP 矩阵管线、变形器链遍历、部件层级组装。

---

## 技术难点详解

### 1. 角色部件散乱的根因：缺少框架层的变形器链

**现象**：直接调用 `Live2DModelWebGL.draw()` 后，眼睛、嘴巴、头发、身体等部件各自渲染在错误位置，不构成连贯人形。

**根因分析**：

Cubism 2.x 的 .moc 文件内部结构分为两层：

```
Core SDK (live2d_core.min.js)
├── 模型顶点数据（原始像素坐标，如 0-720）
├── 纹理 UV 映射
├── 部件列表 (Part)
└── draw() —— 仅按部件顺序逐个绘制三角形网格

Framework 层（pixi-live2d-display 内置）
├── Deformer Chain（变形器链）—— 父子级联变换
├── MVP Matrix Pipeline —— 模型→视图→投影矩阵栈
├── Parameter → Deformer 绑定 —— 参数驱动变形
└── Physics / Motion 插值
```

Core SDK 的 `draw()` 只负责"把三角形画出来"。它不知道部件之间的父子关系，不做级联变换。例如"左眼"挂在"头部"下，头部旋转时左眼应该跟着旋转——这个逻辑在 Framework 层的变形器链中实现。

直接调用 `draw()` 时，每个部件独立渲染在自己的绝对坐标上，没有父级变换传递，导致部件位置散乱。

**解决方案**：使用 pixi-live2d-display，它完整实现了 Framework 层：

```javascript
PIXI.live2d.Live2DModel.from('model/index.json').then(function(model) {
    model.scale.set(0.4);
    model.anchor.set(0.5, 0.5);
    model.x = 150;
    model.y = 150;
    app.stage.addChild(model);
});
```

### 2. WebGL Canvas 截图空白：preserveDrawingBuffer

**现象**：`canvas.toDataURL('image/png')` 返回的 Base64 解码后是 458 字节的空白透明 PNG。

**根因**：WebGL 默认在每帧 compositing 后清空 drawing buffer。`toDataURL()` 在下一帧读取时，buffer 已被清空。

**解决方案**：创建 WebGL context 时启用 `preserveDrawingBuffer`:

```javascript
var app = new PIXI.Application({
    width: 300, height: 300,
    transparent: true,
    preserveDrawingBuffer: true,  // 关键：保留帧缓冲
    autoStart: true
});
```

**代价**：轻微性能开销（GPU 不能做 buffer swap 优化）。对于 300x300 的小 canvas 影响可忽略。

### 3. 投影矩阵与坐标空间不匹配

**现象**：在第一代方案中，即使 `draw()` 成功执行，canvas 上也只显示零星像素点或完全空白。

**根因**：Cubism 2.x 模型顶点存储为原始像素坐标（如 x:0-720, y:0-1280），而 WebGL clip space 范围是 [-1, 1]。直接 draw 时投影矩阵为单位矩阵，720 远超 clip space 范围，所有顶点被裁剪。

**尝试过的矩阵**：

```javascript
// 错误：假设顶点已归一化
model.setMatrix([2, 0, 0, 0, -2, 0, 0, 0, 1]);

// 部分正确：手动计算缩放+平移
var sx = 2.0 / 720, sy = -2.0 / 1280;
model.setMatrix([sx, 0, 0, 0, sy, 0, -1, 1, 1]);
```

第二个矩阵能让像素出现，但部件仍然散乱（因为缺少变形器链，矩阵只解决了坐标映射，没解决级联变换）。

**最终方案**：pixi-live2d-display 内部自动计算正确的投影矩阵，不需要手动设置。

### 4. L2Dwidget webpack 加载顺序问题

**现象**：控制台报 `webpackJsonpL2Dwidget is not defined`。

**根因**：L2Dwidget 分为两个 chunk：`L2Dwidget.min.js`（runtime + entry）和 `L2Dwidget.0.min.js`（异步 chunk）。chunk 0 依赖 runtime 中定义的 `webpackJsonpL2Dwidget` 全局变量。HTML 中的加载顺序必须是 runtime 先于 chunk。

**修复后的新问题**：即使加载顺序正确，L2Dwidget 在 Android WebView 的 `file:///` 协议下，内部的异步模型加载（通过 XMLHttpRequest）始终无法完成回调。这可能与 Android WebView 的 file 协议安全策略有关。

### 5. Android WebView 中的 file:// 协议限制

**现象**：WebView 加载 `file:///android_asset/` 下的 HTML 正常，但 JS 中通过 XHR 请求同目录下的 .moc / .png 文件时可能被安全策略拦截。

**解决方案**：必须同时启用以下三个设置：

```kotlin
wv.settings.allowFileAccess = true
wv.settings.allowFileAccessFromFileURLs = true      // 已废弃但仍需要
wv.settings.allowUniversalAccessFromFileURLs = true  // 已废弃但仍需要
```

缺少任何一个都会导致 XHR 加载 .moc 或纹理文件失败，但不会在 JS console 中显示明确的 CORS 错误，只会静默失败。

### 6. WebView 预览截图的竞态条件

**现象**：`HomeFragment` 偶尔触发两次并发 WebView 截图，导致第二个 WebView 创建失败或两个 WebView 争抢回调。

**根因**：`onViewCreated` 和 `onResume` 都调用 `loadPetStatus()`，而 `loadPetStatus` 内部调用 `loadLive2dPreview()`，该方法会创建一个隐藏 WebView 进行截图。Fragment 首次显示时两个生命周期回调几乎同时触发。

**解决方案**：在 `Live2dPreviewCapture` 中加 `@Volatile` 标志位防止并发：

```kotlin
object Live2dPreviewCapture {
    @Volatile private var capturing = false

    suspend fun captureInto(container: ViewGroup): Bitmap? {
        // ...
        if (capturing) { Log.w(TAG, "Already capturing"); return null }
        capturing = true
        // ...
    }
}
```

同时优先检查缓存，有缓存时直接返回 Bitmap 不创建 WebView：

```kotlin
val cached = getCachedPreview(context)
if (cached != null) return cached
```

### 7. WebView 离屏渲染截图流程

**挑战**：需要在不可见的 WebView 中渲染 Live2D 模型并截取一帧作为静态预览图。

**流程设计**：

```
Fragment ViewGroup
  └─ 隐藏 WebView (300x300, alpha=0.01)
       │
       ├─ 1. loadUrl("file:///android_asset/live2d_web/index.html")
       ├─ 2. onPageFinished → 延迟 1s 开始轮询
       ├─ 3. 每 500ms 调用 isModelReady() 检查模型是否加载完成
       ├─ 4. 模型就绪后延迟 1.5s（等渲染稳定）
       ├─ 5. 调用 captureFrame() → toDataURL() → Base64
       ├─ 6. 通过 @JavascriptInterface 回传 Android 端
       ├─ 7. Base64 解码 → Bitmap → 保存到 cacheDir/pio_preview.png
       └─ 8. 移除 WebView 并 destroy()
```

**关键设计决策**：

- WebView 必须添加到真实的 ViewGroup 中才能完成 WebGL 渲染（纯离屏 WebView 不触发 GL 上下文创建）
- `alpha=0.01f` 而非 `0f`：完全透明的 View 可能被系统优化跳过渲染
- 15 秒总超时，防止模型加载失败时永久挂起
- `suspendCancellableCoroutine` + `invokeOnCancellation` 确保超时或取消时清理 WebView

### 8. Vivo 设备的日志过滤

**现象**：`Log.d()` 输出的日志在 `adb logcat` 中完全不可见。

**根因**：Vivo 系统对 DEBUG 级别日志做了全局过滤，即使使用 `adb logcat *:V` 也无法看到。

**解决方案**：所有调试日志改用 `Log.w()`（WARNING 级别）：

```kotlin
Log.w(TAG, "model loaded")  // 而非 Log.d()
```

WebView JS 端的 console.log 通过 `WebChromeClient.onConsoleMessage()` 转发时也需要用 `Log.w`。

### 9. 浮窗 WebView 的触控事件穿透

**挑战**：浮窗中 WebView 渲染 Live2D 角色，但触控事件需要被父级 View 处理（拖拽、点击打开聊天），不能被 WebView 拦截。

**解决方案**：双管齐下——CSS 层面禁用指针事件 + Android 层面禁用焦点：

```css
/* index.html */
* { pointer-events: none; }
```

```kotlin
// PetOverlayManager.kt
wv.isClickable = false
wv.isFocusable = false
wv.isFocusableInTouchMode = false
wv.setOnTouchListener { _, _ -> false }  // 事件穿透到父 View
```

### 10. 浮窗 WebView 生命周期管理

**问题**：悬浮窗中的 WebView 在 `hidePet()` 时如果不正确销毁，会导致 WebGL 上下文泄漏、GPU 内存不释放。

**解决方案**：严格按顺序销毁：

```kotlin
fun hidePet() {
    // 1. 先停止 JS 执行
    petWebView?.loadUrl("about:blank")
    // 2. 销毁 WebView（释放 GL context）
    petWebView?.destroy()
    petWebView = null
    // 3. 从 WindowManager 移除父 View
    petView?.let { windowManager.removeView(it) }
}
```

**注意**：`destroy()` 必须在 `removeView()` 之前调用，否则 WebView 可能在 detach 时抛异常。

---

## 最终技术架构

```
┌─────────────────────────────────────┐
│          Android App                │
│                                     │
│  ┌──────────────┐  ┌─────────────┐  │
│  │ HomeFragment  │  │ Foreground  │  │
│  │ (预览截图)    │  │  Service    │  │
│  └──────┬───────┘  └──────┬──────┘  │
│         │                 │         │
│  ┌──────┴───────┐  ┌──────┴──────┐  │
│  │ Live2dPreview │  │ PetOverlay  │  │
│  │ Capture       │  │ Manager     │  │
│  │ (隐藏WebView) │  │ (浮窗WebView)│  │
│  └──────┬───────┘  └──────┬──────┘  │
│         │                 │         │
│         └────────┬────────┘         │
│                  │                  │
│    ┌─────────────┴──────────────┐   │
│    │     WebView (WebGL)        │   │
│    │  ┌─────────────────────┐   │   │
│    │  │ PixiJS 6.5.10       │   │   │
│    │  │  └─ pixi-live2d-    │   │   │
│    │  │     display 0.4.0   │   │   │
│    │  │      └─ Cubism 2.x  │   │   │
│    │  │         Core SDK    │   │   │
│    │  └─────────────────────┘   │   │
│    │                            │   │
│    │  index.html (统一入口)      │   │
│    └────────────────────────────┘   │
│                                     │
│  参数控制接口:                        │
│  setSmile(v) / setHeadAngleX(v)     │
│  setEyeOpenL(v) / setEyeOpenR(v)   │
│  → internalModel.coreModel          │
│    .setParamFloat(PARAM_*, v)       │
└─────────────────────────────────────┘
```

## 文件清单

| 文件 | 用途 | 大小 |
|------|------|------|
| `live2d_web/index.html` | 统一渲染入口 | 1KB |
| `live2d_web/live2d_core.min.js` | Cubism 2.x Core SDK | 129KB |
| `live2d_web/pixi.min.js` | PixiJS 6.5.10 | 460KB |
| `live2d_web/cubism2.min.js` | pixi-live2d-display Cubism 2 模块 | 41KB |
| `live2d_web/model/model.moc` | Pio 模型 | 84KB |
| `live2d_web/model/default-costume.png` | 纹理图集 | ~200KB |
| `live2d_web/model/index.json` | 模型描述 | 1KB |
| `live2d_web/model/motions/Breath1.mtn` | 呼吸动画1 | ~1KB |
| `live2d_web/model/motions/Breath2.mtn` | 呼吸动画2 | ~1KB |

## 经验总结

1. **Cubism 2.x Core SDK 不是完整渲染方案**：它只提供底层绘制能力，缺少变形器链和矩阵管线。必须搭配 Framework 层（pixi-live2d-display、L2Dwidget 或自行实现）才能正确渲染角色。

2. **Android WebView + WebGL 有特殊限制**：file:// 协议下的跨文件访问需要显式启用，且这些 API 已被标记为废弃但目前无替代方案。

3. **离屏 WebView 截图必须挂载到真实 ViewGroup**：Android 的 WebView 必须在 View 树中才能创建 GL context 并完成渲染。

4. **Vivo 设备会过滤 DEBUG 日志**：在调试 WebView/WebGL 问题时，使用 WARNING 级别日志避免信息丢失。

5. **Python 拆解纹理图集不可行**：.moc 文件中的 UV 映射是二进制编码的，没有公开文档。正确的做法是使用 SDK 加载 .moc 让引擎自行处理纹理映射。

