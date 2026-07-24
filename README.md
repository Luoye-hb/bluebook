# 蓝鲸记账

一款简洁优雅的Android个人记账应用，采用混合式架构设计。

## 功能特点

### 核心功能
- **记账管理**：快速记录收入/支出，支持金额、分类、账户、备注、日期
- **分类管理**：内置常用分类，支持自定义分类和图标
- **账户管理**：支持多个账户（现金、微信、支付宝、银行卡等）
- **预算设置**：月度预算管理，超支提醒
- **数据统计**：图表展示收支趋势、分类占比

### 特色功能
- **模板记账**：保存常用记录为模板，一键记账
- **周期账单**：支持每日/每周/每月/每年的周期性账单
- **数据导出**：支持导出Excel备份
- **智能分析**：大额支出提醒、高频消费统计、标签项目统计
- **深色模式**：支持浅色/深色主题切换
- **手势操作**：左滑删除、下拉关闭弹窗等流畅手势交互

### 界面设计
- **iOS风格UI**：圆角卡片、毛玻璃效果、流畅动画
- **Three.js粒子背景**：动态粒子效果，视觉体验更佳
- **响应式布局**：适配不同屏幕尺寸

## 技术架构

### 混合式架构
```
┌─────────────────────────────────────┐
│           Android WebView           │
├─────────────────────────────────────┤
│         单HTML文件应用               │
│  ┌─────────┐  ┌─────────┐  ┌─────────┐
│  │   CSS   │  │   JS    │  │   SVG   │
│  │  样式   │  │  逻辑   │  │  图标   │
│  └─────────┘  └─────────┘  └─────────┘
│         localStorage数据存储         │
└─────────────────────────────────────┘
```

### 技术栈
- **前端**：HTML5 + CSS3 + Vanilla JavaScript
- **存储**：localStorage（浏览器本地存储）
- **图标**：内联SVG图标库（约40个图标）
- **背景**：Three.js粒子动画（CDN加载）
- **Android壳**：Kotlin + WebView

### 项目结构
```
bluebook/
├── app/
│   ├── src/main/
│   │   ├── assets/
│   │   │   └── index.html          # 核心应用文件（HTML/CSS/JS）
│   │   ├── java/                   # Kotlin代码（WebView壳）
│   │   └── res/                    # Android资源文件
│   └── build.gradle.kts            # 应用构建配置
├── gradle/                         # Gradle包装器
├── build.gradle.kts                # 项目构建配置
└── settings.gradle.kts             # 项目设置
```

## 构建与运行

### 环境要求
- Android Studio Arctic Fox 或更高版本
- Android SDK 30+（minSdk 30）
- JDK 11+

### 构建步骤
1. 克隆项目：
   ```bash
   git clone https://github.com/Luoye-hb/bluebook.git
   ```

2. 使用Android Studio打开项目

3. 构建APK：
   ```bash
   ./gradlew assembleDebug
   ```

4. 安装到设备：
   ```bash
   adb install app/build/outputs/apk/debug/app-debug.apk
   ```

### 构建配置
- **compileSdk**: 36
- **minSdk**: 30
- **targetSdk**: 36
- **AGP版本**: 9.3.0
- **Maven仓库**: 阿里云镜像（国内加速）

## 使用指南

### 基本操作
1. **记账**：点击底部"+"按钮，选择收入/支出，填写金额和分类
2. **查看记录**：首页显示所有记账记录，支持按日期/月份查看
3. **编辑/删除**：左滑记录项显示编辑和删除按钮
4. **搜索**：顶部搜索栏支持按备注、金额、分类搜索

### 高级功能
1. **模板记账**：设置 → 模板管理 → 添加常用记录为模板
2. **预算管理**：工具 → 预算管理 → 设置月度预算
3. **数据导出**：工具 → 导出Excel → 生成备份文件
4. **主题切换**：右上角月亮/太阳图标切换深色/浅色模式

### 分类管理
- 内置10个收入分类和10个支出分类
- 支持自定义分类名称和图标
- 分类图标从预设图标库中选择

## 开发指南

### 修改应用
所有UI、业务逻辑和数据持久化都在 `app/src/main/assets/index.html` 中：

- **CSS样式**：约460行，定义在`<style>`标签中
- **SVG图标**：约40个图标，定义在`Icons`对象中
- **状态管理**：`STATE`对象管理应用状态，`localStorage`读写数据
- **渲染函数**：所有弹窗、图表、列表的渲染逻辑

### 添加新功能
1. 在HTML中添加UI元素
2. 在JavaScript中添加交互逻辑
3. 使用`localStorage`存储数据
4. 使用`Icons`对象中的图标

### 代码规范
- UI语言：中文（zh-CN）
- 日期格式：`yyyy-MM-dd`
- 图标：使用内联SVG或Material图标名称
- 数据格式：JSON存储在localStorage中

## 数据存储

应用使用localStorage存储以下数据：
- `bluebook_transactions`: 记账记录数组
- `bluebook_categories`: 分类配置
- `bluebook_accounts`: 账户列表
- `bluebook_budget`: 预算设置
- `bluebook_templates`: 记账模板
- `bluebook_recurring_bills`: 周期账单
- `bluebook_theme`: 主题设置

## 许可证

本项目采用 MIT 许可证。

## 贡献

欢迎提交Issue和Pull Request！

## 联系方式

- GitHub: https://github.com/Luoye-hb/bluebook
- 邮箱: huhaoyu540@gmail.com
