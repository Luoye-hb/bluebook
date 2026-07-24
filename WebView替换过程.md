# WebView 替换 Jetpack Compose 过程记录

## 目标

将原蓝鲸记账 App 从 Jetpack Compose 原生 UI 方案，切换为 WebView 加载 `index.html` 原型页面的纯 Web 方案。原型中所有功能（增删改查、分类管理、账户管理、预算、图表、模板、导出、主题切换等）均通过 HTML/CSS/JS 运行，无需原生 Kotlin 代码。

---

## 操作步骤

### 1. 创建 assets 目录

在 `app/src/main/` 下新建 `assets` 文件夹：

```
app/src/main/assets/
```

### 2. 将原型 HTML 放入 assets

将完整的 `index.html`（包含全部 CSS 样式、SVG 图标和内联 JS 逻辑）写入 `app/src/main/assets/index.html`。

- 页面内嵌了所有 UI 组件（列表、弹窗、图表、表单等）
- 数据持久化通过 `localStorage`，不依赖原生存储
- SVG 图标以内联 `<svg>` 方式嵌入，无外部图片依赖
- Three.js 粒子背景通过 CDN 加载（需网络权限）

### 3. 修改 AndroidManifest.xml

添加网络权限（Three.js CDN 需要）和硬件加速（WebGL 需要）：

```xml
<uses-permission android:name="android.permission.INTERNET" />

<application
    android:hardwareAccelerated="true"
    ...>
```

### 4. 重写 MainActivity.kt

去掉所有 Compose 代码，改用 WebView：

```kotlin
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val webView = WebView(this).apply {
            // 启用 JavaScript（原型逻辑全在 JS 中）
            settings.javaScriptEnabled = true
            // 启用 localStorage（数据持久化）
            settings.domStorageEnabled = true
            // 允许 file:// 访问
            settings.allowFileAccess = true
            settings.allowContentAccess = true
            // 移动端适配
            settings.loadWithOverviewMode = true
            settings.useWideViewPort = true
            // 禁用缩放
            settings.builtInZoomControls = false
            settings.displayZoomControls = false
            // 加载本地 HTML
            webViewClient = WebViewClient()
            loadUrl("file:///android_asset/index.html")
        }

        setContentView(webView)
    }
}
```

### 5. 编译验证

```bash
./gradlew assembleDebug
```

---

## 关键要点

| 事项 | 说明 |
|------|------|
| JS 交互 | 所有业务逻辑在 HTML 的 `<script>` 中，无需 Kotlin ↔ JS 桥接 |
| 数据存储 | `localStorage` 自动持久化，不需原生数据库/SharedPreferences |
| 导出 CSV | HTML 使用 Blob + `<a>` 下载，在 WebView 中需要额外处理（可添加 DownloadListener） |
| Three.js | 从 CDN 加载，需要 `INTERNET` 权限和 `hardwareAccelerated` |
| 性能 | WebView 渲染速度不如原生 Compose，但原型功能完整可用 |
| 主题切换 | CSS 变量实现深色/浅色，`localStorage` 记住偏好 |

---

## 已删除的不再需要文件

以下 Compose 相关的 Kotlin 文件原本保留在项目中但不再被调用，现已删除以减小源码和 APK 体积：

- `ui/screens/HomeScreen.kt`
- `ui/components/*.kt`（全部 13 个文件）
- `ui/dialogs/Dialogs.kt`
- `ui/theme/*.kt`
- `data/Models.kt`
- `data/PreferencesManager.kt`
