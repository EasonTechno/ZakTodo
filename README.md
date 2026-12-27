<p align="center">
  <img src="assets/hero.png" alt="ZakTodo — 跨平台待办与日历" width="100%" />
</p>

<p align="center">
  <a href="https://github.com/EasonTechno/ZakTodo/releases/download/v1.0.0/ZakTodo-debug.apk"><b>下载 APK</b></a>
  &nbsp;·&nbsp;
  <a href="https://github.com/EasonTechno/ZakTodo/releases/download/v1.0.0/ZakTodo-1.0.0.dmg">下载 macOS DMG</a>
  &nbsp;·&nbsp;
  <a href="https://github.com/EasonTechno/ZakTodo/releases">Releases</a>
  &nbsp;·&nbsp;
  <a href="https://imnzak.cn">imnzak.cn</a>
</p>

<p align="center">
  <img src="assets/screens-1.png" alt="ZakTodo 真实截图：Android 今日、日历、统计" width="100%" />
</p>

<p align="center">
  <img src="assets/screens-2.png" alt="ZakTodo 真实截图：Desktop 三栏工作台" width="100%" />
</p>

<p align="center"><sub><b>产品矩阵</b> · <a href="https://github.com/EasonTechno/ZakChat">ZakChat</a> · <a href="https://github.com/EasonTechno/ZakMusic">ZakMusic</a> · <b>ZakTodo</b> · <a href="https://github.com/EasonTechno/LinkerFrame">LinkerFrame</a> · <a href="https://github.com/EasonTechno/USACO-AKer">USACO AKer</a> · <a href="https://github.com/EasonTechno/USACO-Cert">USACO Cert</a></sub></p>

---

<details>
<summary><b>功能 · 技术栈 · 构建 · License</b></summary>

- **100% mochi 界面**：mochi-compose 0.7.1 · iOS 配色与液态玻璃 · 今日 / 任务 / 日历 / 看板 / 四象限 / 统计 / 提醒 / 多端同步
- **Android**：Kotlin + Jetpack Compose（API 23+）· **Desktop**：Compose Multiplatform（macOS dmg）
- **服务端**：Node.js + Express + SQLite · 账号与双向同步（`/api/v2/sync`）
- **下载**：`ZakTodo-debug.apk` / `ZakTodo-1.0.0.dmg` —— [GitHub Releases v1.0.0](https://github.com/EasonTechno/ZakTodo/releases/tag/v1.0.0)

```bash
# Android APK
./gradlew :androidApp:assembleDebug

# Desktop（macOS）
./gradlew :desktopApp:packageDmg

# 服务端
cd server && npm install && npm start
```

© 2026 [Eason Zhao](https://imnzak.cn) · 暂未声明开源许可证
</details>
