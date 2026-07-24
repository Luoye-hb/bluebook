# 蓝鲸记账 - 智能助手指南

## 架构

混合式 Android 应用。整个界面是一个通过 WebView 加载的**单 HTML 文件**——所有业务逻辑、渲染和数据持久化都位于 `app/src/main/assets/index.html`。Kotlin 代码只是一个薄壳。

- `MainActivity.kt` — 创建 WebView 并加载 `file:///android_asset/index.html`，仅此而已。
- 数据存储在 **localStorage**（浏览器存储）中，**不是** SharedPreferences 或任何原生数据库。
- 所有 CSS 内嵌在 HTML 中，所有 JS 内嵌，所有 SVG 图标内嵌。除粒子背景的 Three.js CDN 外，无外部文件。

## 已清理的废弃代码

以下旧版 Jetpack Compose 实现残留已经删除，运行时只保留 WebView 壳：

- `ui/screens/HomeScreen.kt`
- `ui/components/*.kt`（全部 13 个文件）
- `ui/dialogs/Dialogs.kt`
- `ui/theme/*.kt`
- `data/Models.kt`
- `data/PreferencesManager.kt`

迁移过程详见 `WebView替换过程.md`。不要恢复这些文件；修改 UI、业务逻辑和数据持久化应直接编辑 `app/src/main/assets/index.html`。

## 构建

```bash
./gradlew assembleDebug
```

- AGP 9.3.0；项目是 WebView 壳，不再依赖 Compose BOM
- `compileSdk = 36`，`minSdk = 30`
- 版本目录位于 `gradle/libs.versions.toml`
- Maven 仓库使用**阿里云镜像**（在 `settings.gradle.kts` 中配置）——若在中国境外构建且依赖解析较慢，请检查仓库顺序。

## 编辑应用

修改 UI、逻辑或功能时：**直接编辑 `app/src/main/assets/index.html`**。该单文件包含一切：

- CSS 样式（约 460 行）
- SVG 图标库（约 40 个图标，`Icons` 对象）
- 状态管理（`STATE` 对象，localStorage 读写）
- 所有渲染函数（弹窗、图表、列表等）

`app/src/main/java/` 下的 Kotlin 源代码与功能无关，除非你正在修改 WebView 配置本身（如添加 JS 桥接、更改权限）。

## 开发规范

- UI 语言为**中文**（zh-CN）。分类名称、标签和默认值全部使用中文。
- 日期格式：存储在交易对象中的 `yyyy-MM-dd` 字符串。
- 分类的 `icon` 字段映射到 `Icons` 对象中的 SVG 键名或 Material 图标名称字符串（用于已废弃的 Kotlin 数据模型）。
