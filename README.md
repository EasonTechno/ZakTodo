<div align="center">

<img src="docs/icon.png" width="112" alt="ZakTodo" />

# ZakTodo

**完全 mochi 的待办与任务管理应用 · Android + 桌面端**

<p>
  <img alt="Android" src="https://img.shields.io/badge/Android-API%2023%2B-3DDC84?logo=android&logoColor=white" />
  <img alt="Desktop" src="https://img.shields.io/badge/Desktop-macOS%20%7C%20Windows%20%7C%20Linux-0A84FF" />
  <img alt="Kotlin" src="https://img.shields.io/badge/Kotlin-2.3.21-7F52FF?logo=kotlin&logoColor=white" />
  <img alt="mochi" src="https://img.shields.io/badge/mochi--compose-0.7.1-1D4ED8" />
</p>

</div>

---

## 定位

ZakTodo 是一款全平台待办应用，**界面 100% 由 [mochi-compose](https://github.com/feice11/mochi-compose) 0.7.1 构建**：iOS 26 风格配色（mochi-ios）、液态玻璃材质、底部 Tab 栏与桌面多栏布局、官方 Mochi* 组件（列表 / 表单 / 弹层 / 选择器 / 图表 / Toast / 新手引导等），不使用 material3 或其它 UI 库。

- **Android**：Kotlin + Jetpack Compose，`com.zaktodo.android`，compileSdk 36 / minSdk 23，应用名 ZakTodo
- **Desktop**：Compose Multiplatform Desktop（macOS 优先），原生 `.app` / `.dmg` 发行包，三栏布局 + 全局快捷键
- **共享**：`shared/` KMP 模块（Android + Desktop JVM）承载全部 UI、领域逻辑、SQLite 本地缓存与同步
- **服务端**：复用并扩展 `zaktodo-server`（Node.js + Express + SQLite），支持账号与多端双向同步

> 无演示数据：首次启动为空库，所有空态使用 `MochiEmptyState`。

## 特性

| 模块 | 能力 |
|---|---|
| 任务 | 增删改查、完成/取消完成、优先级（无/低/中/高 + 四象限视图）、截止日期/时间、提醒（截止时/提前 10 分钟/1 小时/1 天/自定义）、重复（每天/每周/每月/每年/自定义 N 天/周/月/年 + 星期几）、子任务清单、标签、Markdown 备注与预览、归档、回收站（恢复/清空）、批量操作（完成/取消/归档/删除/移动项目）、手动拖拽排序、搜索 |
| 视图 | 今日 / 收件箱 / 即将到来 / 已过期 / 已完成 / 全部 / 已归档 / 回收站 / 四象限、按项目与标签筛选、按优先级筛选、排序（智能/手动/截止/优先级/创建/标题）、列表 / 看板切换 |
| 项目 | 项目 CRUD、10 种预设色 + 自定义取色器、Lucide 图标选择、项目内任务与进度统计、删除项目任务移入收件箱 |
| 标签 | 标签 CRUD、颜色、使用计数、删除时自动从任务上移除 |
| 日历 | 月视图（MochiCalendar，可切换月份、选日期查看当日任务）、周视图（本周 7 天任务数量与完成状态）、一周起始日设置 |
| 统计 | 今日完成/累计完成/完成率/连续打卡、最近 7 天完成柱状图、最近 30 天新增与完成折线图、项目分布环形图、优先级分布柱状图、逾期与即将到来 |
| 提醒 | Android：AlarmManager + 本地通知（通知渠道、点击回到应用）；Desktop：后台调度 + macOS 通知中心 / 应用内 Toast；可在设置页发送测试通知 |
| 同步 | 注册 / 登录 / 退出（复用 `/api/auth/*`）、双向同步 `/api/v2/sync`、本地优先 + 离线队列（dirty 标记）、LWW 冲突合并、墓碑与永久删除传播、自动同步、手动立即同步；Android 模拟器默认 `http://10.0.2.2:3002`，桌面默认 `http://localhost:3002` |
| 设置 | 外观（iOS 配色默认开、液态玻璃默认开、深浅色：跟随系统/浅色/深色）、通用（默认视图、一周起始日）、通知与提醒、账号与同步、数据导出/导入（JSON 文件、剪贴板、粘贴导入）、新手引导重播、关于 |
| 数据层 | SQLite 本地缓存（Android `SQLiteOpenHelper` / Desktop `sqlite-jdbc`），表 `tasks/projects/tags(id,payload,dirty)` + `kv`；无数据时所有页面显示 MochiEmptyState |
| 隐私 | 根级 `MochiPrivacyScreen`，切后台自动隐藏内容 |

## 截图

### Desktop（macOS，1280×840 @2x）

| 三栏任务视图 + 详情 | 统计 |
|---|---|
| ![desktop tasks](docs/screenshots/desktop-tasks-detail.png) | ![desktop stats](docs/screenshots/desktop-stats.png) |

| 看板 | 日历 |
|---|---|
| ![desktop board](docs/screenshots/desktop-board.png) | ![desktop calendar](docs/screenshots/desktop-calendar.png) |

| 任务编辑 | 深色模式 |
|---|---|
| ![desktop editor](docs/screenshots/desktop-task-editor.png) | ![desktop dark](docs/screenshots/desktop-dark.png) |

### Android（Pixel 模拟器，API 35）

| 今日 | 任务 | 收件箱 |
|---|---|---|
| ![android today](docs/screenshots/android-today.png) | ![android tasks](docs/screenshots/android-tasks.png) | ![android inbox](docs/screenshots/android-inbox.png) |

| 日历（月） | 日历（周） | 统计 |
|---|---|---|
| ![android calendar](docs/screenshots/android-calendar.png) | ![android calendar week](docs/screenshots/android-calendar-week.png) | ![android stats](docs/screenshots/android-stats.png) |

| 我的 | 外观 | 任务编辑 |
|---|---|---|
| ![android me](docs/screenshots/android-me.png) | ![android appearance](docs/screenshots/android-appearance.png) | ![android editor](docs/screenshots/android-task-editor.png) |

| 搜索 | 首次启动引导 |
|---|---|
| ![android search](docs/screenshots/android-search.png) | ![android guide](docs/screenshots/android-guide.png) |

> 截图存于 `docs/screenshots/`，原始拷出件同步存放于 `~/orca-artifacts/zaktodo-mochi/`（desktop / android / icon）。

## 仓库结构

```
.
├── shared/                      # KMP 共享模块（Android + Desktop JVM）
│   └── src/
│       ├── commonMain/          # 数据模型、LocalDatabase 接口、平台接口
│       ├── jvmCommonMain/       # 领域逻辑、SQLite 仓储/同步、全部 Compose UI（mochi）
│       │   ├── data/            # ZakStore、HttpClient、LocalDatabase
│       │   ├── domain/          # 时间工具、重复引擎、筛选/四象限、统计
│       │   └── ui/              # ZakUi(主题/状态/草稿)、ZakWidgets、TaskEditor、Screens、SettingsScreens、DesktopShell、ZakApp
│       ├── androidMain/         # SQLiteOpenHelper、AlarmManager 通知、剪贴板、MediaStore 导出、文件选择桥
│       └── desktopMain/         # sqlite-jdbc、提醒调度/系统通知、AWT 剪贴板/导出/文件选择
├── androidApp/                  # Android 入口（MainActivity、Manifest、应用图标、通知小图标）
├── desktopApp/                  # 桌面入口（MochiDesktopWindow、快捷键、高 DPI 截图模式、打包配置）
├── server/                      # zaktodo-server（Node.js + Express + SQLite，含 v2 同步）
├── scripts/
│   ├── generate-icons.py        # 生成 Android / Desktop 图标（简约线条风格）
│   └── publish-mochi-local.sh   # 将 mochi-compose 0.7.1 发布到 mavenLocal
├── docs/screenshots/            # README 截图
└── legacy/                    # 旧 React Native / Web 客户端与旧服务端源码归档
```

### 技术栈与版本

- Kotlin `2.3.21`、Compose Multiplatform `1.12.2`（桌面）/ AndroidX Compose BOM `2026.02.00`（1.10.3，Android）
- AGP `8.13.1`、Gradle `8.14.3`、JDK 21（`gradle.properties` 中 `org.gradle.java.home`；桌面依赖 `backdrop` 需要 Java 21）
- mochi：`io.github.feice11:mochi-compose:0.7.1`、`mochi-icons:0.7.1`、`mochi-ios:0.7.1`、`mochi-markdown:0.7.1`
- 数据：`kotlinx-serialization-json 1.8.1`、`kotlinx-coroutines 1.11.0`、`kotlinx-collections-immutable 0.5.2`、`sqlite-jdbc 3.41.2.2`（Desktop）
- 服务端：Node.js、Express 5、better-sqlite3、jsonwebtoken、bcryptjs

## 构建与运行

### 前置：mochi-compose 0.7.1（mavenLocal）

```bash
./scripts/publish-mochi-local.sh   # 从 github.com/feice11/mochi-compose 固定 commit 发布 0.7.1 到 ~/.m2
```

### Android

```bash
./gradlew :androidApp:assembleDebug :androidApp:lintDebug
# APK：androidApp/build/outputs/apk/debug/androidApp-debug.apk
adb install -r androidApp/build/outputs/apk/debug/androidApp-debug.apk
adb shell am start -n com.zaktodo.android/.MainActivity
```

- 包名 `com.zaktodo.android`，compileSdk 36 / minSdk 23 / targetSdk 36。
- 模拟器访问宿主机服务端用 `http://10.0.2.2:3002`（清单已开启 `usesCleartextTraffic` 以支持本地 HTTP 服务）。
- 液态玻璃默认开启；模拟器/软件 GPU（SwiftShader）上运行时自动关闭 AGSL 着色器并回退为实色材质以避免 HWUI 崩溃，真机保持玻璃效果。

### Desktop（macOS 优先）

```bash
./gradlew :desktopApp:run                    # 直接运行
./gradlew :desktopApp:createDistributable    # 生成 ZakTodo.app
./gradlew :desktopApp:packageDmg             # 生成 ZakTodo-1.0.0.dmg
```

- 产物：
  - `desktopApp/build/compose/binaries/main/app/ZakTodo.app`
  - `desktopApp/build/compose/binaries/main/dmg/ZakTodo-1.0.0.dmg`
- 快捷键：`⌘/Ctrl+N` 新建任务、`⌘/Ctrl+1..6` 今日/收件箱/即将到来/日历/统计/设置、`⌘/Ctrl+E` 编辑所选任务、`⌘/Ctrl+Enter` 完成/取消所选任务。
- 离屏截图（本机屏幕锁定或 CI 场景）：`ZAKTODO_SCREENSHOT_DIR=/path ./gradlew :desktopApp:run` 或 `JAVA_TOOL_OPTIONS="-Dzaktodo.screenshot.dir=/path" ./gradlew :desktopApp:run`（使用 `ImageComposeScene` 渲染真实 `ZakTodoApp`）。
- 数据库：`~/Library/Application Support/ZakTodo/zaktodo.db`（可用 `-Dzaktodo.db.path=...` 覆盖）。

### 服务端

```bash
cd server
PORT=3002 node src/index.js
# 默认库：server/data.db；旧版 todos 自动迁移到 tasks
```

详见 [server/README.md](server/README.md)。

## 同步设计

- **本地优先**：所有修改先写本地 SQLite 并标记 `dirty`，界面即时响应；无网络也可完整使用。
- **推送 + 拉取**：`POST /api/v2/sync` 上传 `dirty` 的 tasks/projects/tags 与待永久删除 id；服务端按 `updatedAt` 做 LWW 合并（同值/更新才覆盖），返回该账号完整数据集；客户端以服务端版本回填并清除 `dirty`（保留同步期间新产生的本地修改）。
- **删除传播**：普通删除写 `deletedAt` 墓碑；清空回收站的永久删除在同步时通过 `purged*Ids` 通知服务端删除，其它设备在下次同步回填时随之消失。
- **提醒**：`remindAt` 为绝对时间戳，随任务同步，跨设备各自按本机时区调度。

## mochi 组件使用

- 主题：`MochiIosTheme`（默认）/ `MochiTheme` + `mochiGlassMaterials()`，深浅色与 iOS 配色/液态玻璃开关
- 导航：`MochiNavHost` + `rememberMochiNavigator`、`MochiTabScaffold`（窄屏 5 Tab）、`MochiLazyLargeTitleScaffold` / `MochiLazyCompactTitleScaffold`、`MochiBackButton`、`MochiSidebarHeader` / `MochiSidebarSectionHeader` / `MochiSidebarItem` / `MochiSidebarProfileRow`
- 列表：`MochiListSection`、`MochiListRow`、`MochiListButton`、`MochiListStatusChip`、`MochiListTextFieldRow`、`MochiSwipeRow` + `MochiSwipeAction`、`Modifier.mochiReorderable` + `rememberMochiReorderState`
- 表单与操作：`MochiTextField`、`MochiCheckbox`、`MochiSwitch`、`MochiChip` / `MochiChipGroup`、`MochiSegmentedControl`、`MochiStepper`、`MochiButton`、`MochiIconButton`、`MochiFloatingActionButton`、`MochiBarButton`、`MochiBarIconButton`、`MochiDropdown` / `MochiItem`、`MochiColorWell`
- 浮层：`MochiSheet` + `MochiSheetHeader` + `MochiSheetContent`、`MochiConfirmationDialog`、`MochiDialogAction`、`MochiToastHost` + `showUndo`、`MochiGuideHost` + `MochiGuideStep` + `Modifier.mochiGuideAnchor`
- 选择器与展示：`MochiCalendar`、`MochiDateField`、`MochiTimeField`、`MochiBarChart`、`MochiLineChart`、`MochiSectorChart`、`MochiStat` / `MochiStatRow`、`MochiProgressRing`、`MochiMarkdown`、`MochiLucideIcon`、`MochiEmptyState`、`MochiActivityIndicator`
- 桌面窗口：`ui.feice.mochi.window.MochiDesktopWindow`（macOS 红绿灯标题栏）
- 根级：`ProvideMochiOverscroll`、`MochiPrivacyScreen`、`MochiToastHost`
- 无 `androidx.compose.material3` / `material.icons` / 其它第三方 UI 库引用。

## 图标

- 简约线条风格：`#1D4ED8` 蓝色圆角方形底 + 白色极简线性清单（统一线宽 6.2、圆角端点：对勾 + 圆点 + 横线），无字母、无渐变、无拟物。
- 源文件：`docs/icon.png`、`desktopApp/src/main/resources/zaktodo-icon.{png,icns}`、`androidApp/src/main/res/drawable/ic_launcher_{foreground,background}.xml` + `mipmap-*/ic_launcher*.png`。
- 重新生成：`python3 scripts/generate-icons.py`（需 Pillow；macOS 使用 `iconutil` 生成 `.icns`）。

## 验证记录（2026-12-27）

- `./gradlew :androidApp:assembleDebug :androidApp:lintDebug`：BUILD SUCCESSFUL（lint 0 errors）。APK：`androidApp/build/outputs/apk/debug/androidApp-debug.apk`（另存 `~/orca-artifacts/zaktodo-mochi/ZakTodo-debug.apk`）。
- 模拟器 `emulator-5554`（API 35）：安装启动、通知权限、首次启动引导、今日/任务/收件箱/日历（月/周）/统计/我的/外观/搜索/任务编辑 Sheet 实际走查截图（`~/orca-artifacts/zaktodo-mochi/android/`）。
- 服务端：`POST /api/auth/register`、`POST /api/v2/sync`（推送 24 任务 / 3 项目 / 3 标签返回一致）、旧版 `/api/todos`、`/api/stats` 均正常。
- Android 同步实测：应用启动后自动同步成功（本地 `lastSyncAt` 更新为 13:39:54，`dirty` 清零）——修复了 Android 9+ 默认禁止明文 HTTP 的问题（`usesCleartextTraffic=true`）。
- 桌面端：`./gradlew :desktopApp:run` 实际启动；`createDistributable` / `packageDmg` 成功，`ZakTodo.app` 独立启动无异常；离屏渲染 14 张真实 UI 截图（含引导、浅色/深色、看板、四象限、日历、统计、任务编辑面板）。
- 说明：本机 macOS 屏幕处于锁定状态，系统截图工具不可用，桌面端截图由 `ImageComposeScene` 对真实 `ZakTodoApp` 离屏渲染生成；应用窗口启动通过 `:desktopApp:run` 与打包后的 `ZakTodo.app` 进程实测验证。

## 已知缺口 / 后续

- 附件/图片：未实现任务附件上传（原需求标注为可选）。
- 实时推送：同步为启动时自动 + 手动触发，未做 WebSocket 实时推送或后台周期同步。
- Android 通知：使用 `setAndAllowWhileIdle`（非精确闹钟，省电模式下可能延迟数分钟）。
- 桌面端系统通知在 macOS 上依赖 `osascript`，Windows/Linux 仅应用内 Toast。
- 桌面端截图受本机锁屏限制为离屏渲染；在有显示会话的机器上可直接窗口截图。
- 旧 React Native / Web 客户端与旧文档已归档到仓库 `legacy/` 目录，本仓库为新 mochi 正式实现。
