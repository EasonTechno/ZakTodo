<div align="center">

<img src="assets/banner.svg" alt="ZakTodo — 跨平台待办与日历" width="100%" />

<br/>

<img src="assets/icon.svg" alt="ZakTodo 简约线条图标" width="72" height="72" />

### ZakTodo · 跨平台待办与日历

**Android / iOS / Web 三端待办与日历，Node + SQLite 服务端负责账号与同步。**

<sub>Cross-platform todo &amp; calendar · Expo / React Native + React Web + Node server</sub>

<p>
  <img alt="mobile" src="https://img.shields.io/badge/mobile-React%20Native%20%C2%B7%20Expo-7C6CF6?style=flat-square&labelColor=0B1020" />
  <img alt="web" src="https://img.shields.io/badge/web-React%2019%20%C2%B7%20Vite%208-22D3EE?style=flat-square&labelColor=0B1020" />
  <img alt="server" src="https://img.shields.io/badge/server-Node%20%C2%B7%20Express%20%C2%B7%20SQLite-818CF8?style=flat-square&labelColor=0B1020" />
  <img alt="status" src="https://img.shields.io/badge/status-source%20available%20%C2%B7%20mochi%20redesign%20in%20progress-F472B6?style=flat-square&labelColor=0B1020" />
</p>

<p>
  <a href="#-一句话定位">定位</a> ·
  <a href="#-特性">特性</a> ·
  <a href="#-界面">界面</a> ·
  <a href="#-架构与技术栈">架构</a> ·
  <a href="#-快速开始">快速开始</a> ·
  <a href="#-产品矩阵">产品矩阵</a>
</p>

</div>

---

## ✦ 一句话定位

> **ZakTodo 是一个跨平台待办与日历应用**：用 Expo / React Native 构建移动端，React + Vite 构建 Web 端，Node.js + Express + SQLite 提供服务端账号与数据同步；界面以柔和的紫白配色、卡片化待办列表与今日概览为核心。

> 🚧 说明：ZakTodo 的 mochi 重做正在另一条工作流中进行；本仓库当前先同步现有源码与文档，新版完成后会继续更新并发布到 GitHub Releases。

## ✦ 特性

<table>
  <tr>
    <td width="50%" valign="top">✅ <b>待办清单</b><br/>快速添加、完成 / 取消完成、待完成与已完成分栏、全部 / 今日 / 本周筛选。</td>
    <td width="50%" valign="top">🏷️ <b>分类标签</b><br/>学习、工作、生活、运动等标签，配合今日与到期日期展示。</td>
  </tr>
  <tr>
    <td width="50%" valign="top">📊 <b>今日概览与统计</b><br/>今日待办、今日完成、本周完成统计，统计页查看完成趋势。</td>
    <td width="50%" valign="top">🔐 <b>账号系统</b><br/>Node 服务端提供 JWT 登录、bcrypt 密码哈希与用户数据隔离。</td>
  </tr>
  <tr>
    <td width="50%" valign="top">📱 <b>三端体验</b><br/>React Native / Expo（Android · iOS · Web）+ 独立 React Web 应用，共用同一套 API。</td>
    <td width="50%" valign="top">🗄️ <b>本地与云端</b><br/>移动端 expo-sqlite / AsyncStorage 本地存储，服务端 better-sqlite3 持久化。</td>
  </tr>
</table>

## ✦ 界面

<p align="center">
  <img src="docs/screenshots/web-preview.png" alt="ZakTodo Web 端界面" width="82%" />
</p>
<p align="center"><sub>Web 端界面截图（zaktodo-web · React + Vite）</sub></p>

## ✦ 架构与技术栈

```
ZakTodo/
├── zaktodo-app/     移动端（Expo 51 · React Native 0.74 · React 18 · expo-sqlite）
├── zaktodo-web/     Web 端（React 19 · Vite 8 · Tailwind CSS 3）
└── zaktodo-server/  服务端（Node.js · Express 5 · better-sqlite3 · JWT · bcryptjs）
```

| 模块 | 技术栈 |
| --- | --- |
| `zaktodo-app` | Expo SDK 51 · React Native 0.74.5 · `expo-sqlite` · AsyncStorage · expo-blur / linear-gradient |
| `zaktodo-web` | React 19 · Vite 8 · Tailwind CSS 3 · oxlint |
| `zaktodo-server` | Node.js (ESM) · Express 5 · better-sqlite3 · jsonwebtoken · bcryptjs · CORS |

## ✦ 快速开始

```bash
# 1) 启动服务端（默认 http://localhost:3002）
cd zaktodo-server
npm install
npm start

# 2) 启动 Web 端（默认请求 http://localhost:3002/api）
cd zaktodo-web
npm install
npm run dev

# 3) 启动移动端（Expo）
cd zaktodo-app
npm install
npm start          # 或 npm run android / npm run ios
```

- Web 端与服务端连接地址可在界面中配置（默认 `http://localhost:3002/api`）。
- 移动端 Android 模拟器默认使用 `http://10.0.2.2:3002/api`，真机可改为局域网地址或部署后的服务端地址。
- 下载安装包统一发布在 [GitHub Releases](https://github.com/EasonTechno/ZakTodo/releases)（当前暂无 Release，首批版本待 mochi 重做后发布）。

## ✦ 产品矩阵

<p align="center"><img src="assets/matrix-overview.svg" alt="Zak 产品矩阵总览" width="100%" /></p>

| 层级 | 产品 | 一句话定位 | 发布 |
| --- | --- | --- | --- |
| 用户级 | [ZakChat](https://github.com/EasonTechno/ZakChat) | 独立即时通讯客户端（Android + Rust 服务端） | [Releases](https://github.com/EasonTechno/ZakChat/releases) |
| 用户级 | [ZakMusic](https://github.com/EasonTechno/ZakMusic) | 个人音乐应用 | [Releases](https://github.com/EasonTechno/ZakMusic/releases) |
| 用户级 | **[ZakTodo](https://github.com/EasonTechno/ZakTodo)** | 跨平台待办与日历（Android / iOS / Web + 服务端） | [Releases](https://github.com/EasonTechno/ZakTodo/releases) |
| 开发者级 | [LinkerFrame](https://github.com/EasonTechno/LinkerFrame) | 写一次后端页面逻辑，编译 React / Vue / Flutter 多端 UI | [Releases](https://github.com/EasonTechno/LinkerFrame/releases) |
| 竞赛生态 | [USACO AKer](https://github.com/EasonTechno/USACO-AKer) | USACO 竞赛备赛桌面工作台 | [Releases](https://github.com/EasonTechno/USACO-AKer/releases) |
| 竞赛生态 | [USACO Cert](https://github.com/EasonTechno/USACO-Cert) | USACO 成绩纪念证书申请与验证（非官方） | [Releases](https://github.com/EasonTechno/USACO-Cert/releases) |

> **归档（暂停维护）**：InstaBox · ZakAgent — 保留归档，不再更新。
> **发布渠道**：矩阵项目统一以 GitHub 为唯一发布渠道（源码 + Releases）；Gitee 仅保留私有归档，不再自动同步。
> 🌐 个人主页：[imnzak.cn](https://imnzak.cn) · 作者：[Eason Zhao (@EasonTechno)](https://github.com/EasonTechno)

## ✦ License

© 2026 Eason Zhao（[@EasonTechno](https://github.com/EasonTechno)）· 本项目暂未声明开源许可证，保留所有权利。
