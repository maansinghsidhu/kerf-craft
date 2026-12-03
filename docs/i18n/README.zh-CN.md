# KerfCraft (`io.appfactory.kerfcraft`)

> **语言:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | **简体中文** | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-Coming%20Soon-blue?logo=google-play)](https://play.google.com/store/apps/details?id=io.appfactory.kerfcraft)
[![F-Droid](https://img.shields.io/badge/F-Droid-Ready-success?logo=f-droid)](https://f-droid.org)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-Available-orange?logo=android)](https://apt.izzysoft.de/packages/io.appfactory.kerfcraft)
[![GitHub Releases](https://img.shields.io/github/v/release/maansinghsidhu/kerf-craft?include_prereleases&logo=github)](https://github.com/maansinghsidhu/kerf-craft/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](../../LICENSE)

**KerfCraft（锯艺排料）** 是一款专为木工、橱柜师和 DIY 爱好者打造的高精度离线二维胶合板及板材开料优化工具。它综合考虑锯片锯路宽度（Kerf）、木纹方向锁定与四边修边余量，瞬间算出最高利用率的板材排料方案。

---

## 🎨 视觉设计语言
- **设计原型**：**日式木作榫卯与蓝图工坊**（桦木浅色 `#F7F2E8` / 烧杉深色 `#161412`，木工铅笔朱红 `#D94826` 与工程普鲁士蓝 `#1D4ED8`）。
- **字体排印**：Space Grotesk 标题、Plus Jakarta Sans 正文，以及专为分数英寸（`24 3/8"`）与毫米尺寸打造的 JetBrains Mono 技术等宽字体。

---

## 📱 功能对比：免费版 vs. Pro 版

| 功能 | 免费版 | Pro Workshop 版 |
| :--- | :---: | :---: |
| **2D 开料排料优化** | 无限项目 | 多板材与工坊余料复用 |
| **锯片锯缝与木纹锁定** | ✅ 完整可调 | ✅ 高级多锯片配置 |
| **交互式排料蓝图** | 缩放、平移与零件检查 | 分步开料工序勾选清单 |
| **单位与计算器** | 分数英寸与毫米 | 板英尺材积与封边条长度 |
| **导出与工程图** | 纯文本与 CSV | 比例缩放 PDF 蓝图与高清 PNG |
| **AI 工坊顾问** | 离线启发式引擎 | 基于 Firebase AI Logic 的 Gemini AI (Play) |
| **广告与追踪器** | **100% 零广告且离线** | **100% 零广告且离线** |

---

## 🔒 隐私与开源纯净承诺

| 保障项 | FOSS 构建 (`foss`) | Play 构建 (`play`) |
| :--- | :--- | :--- |
| **追踪器与统计** | 0 追踪器 | 零第三方广告网络 |
| **所需权限** | 零网络权限 | 可选 Google/邮箱登录（云端备份） |
| **本地存储** | 标准 Room DB（本地 JSON 备份） | Room DB 与独立 Firebase (`kerf-craft`) |

---

## 🛠️ 技术栈
- **语言**：100% Kotlin
- **UI 框架**：Jetpack Compose & Material 3（边到边显示）
- **架构**：Clean Architecture、Coroutines & Flow、Room Database、DataStore
- **原生 Android 特性**：Jetpack Glance 桌面微件、应用快捷方式、PDF 蓝图导出

---

## 🚀 从源码构建

```bash
git clone https://github.com/maansinghsidhu/kerf-craft.git
cd kerf-craft
./gradlew assembleFossDebug
```

---

## 📄 开源许可

依据 Apache License, Version 2.0 授权发布。详情请参阅 [LICENSE](../../LICENSE)。
