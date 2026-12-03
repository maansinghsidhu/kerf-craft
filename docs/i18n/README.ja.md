# KerfCraft (`io.appfactory.kerfcraft`)

> **言語:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | **日本語** | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-Coming%20Soon-blue?logo=google-play)](https://play.google.com/store/apps/details?id=io.appfactory.kerfcraft)
[![F-Droid](https://img.shields.io/badge/F-Droid-Ready-success?logo=f-droid)](https://f-droid.org)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-Available-orange?logo=android)](https://apt.izzysoft.de/packages/io.appfactory.kerfcraft)
[![GitHub Releases](https://img.shields.io/github/v/release/maansinghsidhu/kerf-craft?include_prereleases&logo=github)](https://github.com/maansinghsidhu/kerf-craft/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](../../LICENSE)

**KerfCraft（カーフクラフト）** は、木工職人、家具職人、DIYユーザーのために設計された高精度オフライン2D合板・板材木取り最適化アプリです。鋸刃の厚み（カーフ幅）、木目方向ロック、外周トリミング余白を考慮して最適なパネル配置を算出します。

---

## 🎨 ビジュアルアイデンティティ
- **アーキタイプ**: **日本の木工仕口＆ブループリント工房**（温かみのあるバーチ合板クリーム `#F7F2E8` / 焼杉ダーク `#161412`、墨付け朱色 `#D94826`、青焼きプルシアンブルー `#1D4ED8`）。
- **タイポグラフィ**: Space Grotesk 見出し、Plus Jakarta Sans 本文、分数寸法（`24 3/8"`）およびミリ寸法用の等幅フォント JetBrains Mono。

---

## 📱 機能比較：無料版 vs. Pro

| 機能 | 無料プラン | Pro Workshop プラン |
| :--- | :---: | :---: |
| **2D 木取り最適化** | プロジェクト無制限 | 複数枚・端材優先活用 |
| **鋸刃カーフ＆木目ロック** | ✅ 詳細設定可能 | ✅ 高度なマルチブレード設定 |
| **インタラクティブ木取り図** | ズーム・移動・パーツ検査 | 切断手順チェックリスト |
| **単位＆計算ツール** | 分数インチ・ミリメートル | ボードフィート・木口テープ計算 |
| **出力＆図面** | テキスト・CSV出力 | 実寸PDF図面・高解像度PNG |
| **AI 工房アドバイザー** | オフライン推論エンジン | Firebase AI Logic 経由 Gemini AI (Play) |
| **広告・トラッカー** | **完全広告ゼロ・オフライン** | **完全広告ゼロ・オフライン** |

---

## 🔒 プライバシーと FOSS の純粋性

| 保証内容 | FOSS ビルド (`foss`) | Play ビルド (`play`) |
| :--- | :--- | :--- |
| **トラッカー＆解析** | 0 トラッカー | 広告ネットワーク一切なし |
| **必須権限** | ネットワーク権限ゼロ | 任意ログイン（クラウドバックアップ） |
| **ローカル保存** | 標準 Room DB（JSON出力） | Room DB & 分離 Firebase (`kerf-craft`) |

---

## 🛠️ 技術スタック
- **言語**: 100% Kotlin
- **UI**: Jetpack Compose & Material 3 (Edge-to-Edge)
- **アーキテクチャ**: Clean Architecture, Coroutines & Flow, Room Database, DataStore
- **Android ネイティブ機能**: Jetpack Glance ウィジェット、アプリショートカット、PDF 図面出力

---

## 🚀 ソースからビルド

```bash
git clone https://github.com/maansinghsidhu/kerf-craft.git
cd kerf-craft
./gradlew assembleFossDebug
```

---

## 📄 ライセンス

Apache License, Version 2.0 の下でライセンスされています。詳細は [LICENSE](../../LICENSE) をご覧ください。
