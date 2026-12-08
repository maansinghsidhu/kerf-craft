# KerfCraft — 隐私政策

**最后更新：** 2026-12-07 · **应用包名：** `com.kerfcraft` (Google Play) · `io.appfactory.kerfcraft` (FOSS)

> **语言:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | **简体中文** | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. 离线优先存储
KerfCraft 将您的下料单、板材预设、工坊余料和木材清单保存在设备本地的 Room (SQLite) 数据库中。核心功能无需账号或网络连接。

## 2. 零广告与零追踪
KerfCraft 不包含**任何广告 SDK**、**任何行为分析**，也不包含**任何第三方追踪库**。

## 3. 开源离线模式（`foss` 版本）
在 F-Droid、IzzyOnDroid 和 GitHub Releases 发布的开源 `foss` 版本**完全不包含 Google Play 服务或 Firebase 代码**，且声明**零 `INTERNET` 网络权限**。所有项目与 JSON 备份仅存储在设备本地。

## 4. 可选云端同步与 AI 顾问（`play` 版本）
账号登录完全可选。如果您在 Google Play 版中选择登录，您的会话与备份均通过 TLS 加密传输并存储于 KerfCraft 独立隔离数据库（`kerf-craft`）中。调用 Pro AI 顾问时，仅将当前板材和零件尺寸（不含邮箱或个人数据）通过 Firebase AI Logic 发送至 Gemini。

## 5. 本地数据迁移与账号注销
您始终拥有完整控制权：
- 随时在 **设置** 中导出或恢复便携 JSON 备份。
- 一键清除缓存中的临时 PDF、PNG、CSV 和 TXT 导出文件。
- 在 **设置 → 账号与云同步 → 删除账号** 中永久删除云端备份与认证账号。
- 在线隐私政策与账号注销入口：[Northfield Software Ltd Privacy Policy](https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#kerf-craft) · [Account Deletion Portal](https://maansinghsidhu.github.io/northfield-software-ltd/delete-account.html#kerf-craft)

## 6. 工坊工具免责声明
KerfCraft 计算的二维排料、锯缝余量、开料顺序和板英尺估算仅供规划参考。实际锯切前请务必核对卷尺测量值、锯片厚度并做好安全防护。
