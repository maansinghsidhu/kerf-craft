# KerfCraft (`io.appfactory.kerfcraft`)

![KerfCraft Feature Graphic](fastlane/metadata/android/en-US/images/featureGraphic.png)

<!-- SCREENSHOTS:START -->
## Screenshots

| Screen 1 | Screen 2 | Screen 3 | Screen 4 |
| :---: | :---: | :---: | :---: |
| <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="210" alt="kerf-craft screenshot 1" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" width="210" alt="kerf-craft screenshot 2" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" width="210" alt="kerf-craft screenshot 3" /> | <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.png" width="210" alt="kerf-craft screenshot 4" /> |
<!-- SCREENSHOTS:END -->

> **Languages:** English | [Español](docs/i18n/README.es.md) | [Português (Brasil)](docs/i18n/README.pt-BR.md) | [Français](docs/i18n/README.fr.md) | [Deutsch](docs/i18n/README.de.md) | [Italiano](docs/i18n/README.it.md) | [日本語](docs/i18n/README.ja.md) | [한국어](docs/i18n/README.ko.md) | [简体中文](docs/i18n/README.zh-CN.md) | [हिन्दी](docs/i18n/README.hi.md) | [Bahasa Indonesia](docs/i18n/README.id.md) | [Türkçe](docs/i18n/README.tr.md) | [العربية](docs/i18n/README.ar.md)

[![Website](https://img.shields.io/badge/Website-Northfield%20Software-D94826?logo=google-chrome&logoColor=white)](https://maansinghsidhu.github.io/northfield-software-ltd/apps/kerf-craft.html)
[![Google Play](https://img.shields.io/badge/Google%20Play-Coming%20Soon-blue?logo=google-play)](https://play.google.com/store/apps/details?id=io.appfactory.kerfcraft)
[![F-Droid](https://img.shields.io/badge/F-Droid-Ready-success?logo=f-droid)](https://f-droid.org)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-Available-orange?logo=android)](https://apt.izzysoft.de/packages/io.appfactory.kerfcraft)
[![GitHub Releases](https://img.shields.io/github/v/release/maansinghsidhu/kerf-craft?include_prereleases&logo=github)](https://github.com/maansinghsidhu/kerf-craft/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](LICENSE)

**KerfCraft** is a high-precision, offline 2D plywood and sheet-goods cut list optimizer designed for woodworkers, cabinet makers, and DIY carpenters. It calculates optimal panel layouts while accounting for saw blade kerf width, grain direction lock, and edge-trim margins.

- **Official App Page:** [KerfCraft on Northfield Software](https://maansinghsidhu.github.io/northfield-software-ltd/apps/kerf-craft.html)
- **Direct APK Downloads:** [GitHub Releases](https://github.com/maansinghsidhu/kerf-craft/releases)

---

## 🎨 Visual Identity & Design Archetype
- **Archetype**: **Japanese Joinery & Blueprint Workshop** (warm Baltic birch-ply cream `#F7F2E8` / charred Shou-Sugi-Ban `#161412` surfaces, carpenter-pencil vermilion `#D94826`, and blueprint Prussian blue `#1D4ED8`).
- **Typography**: Space Grotesk headings, Plus Jakarta Sans body, and JetBrains Mono technical numerals for fractional dimensions (`24 3/8"`) and millimetric cut lists.

---

## 📱 Features: Free vs. Pro

| Feature | Free Tier | Pro Workshop Tier |
| :--- | :---: | :---: |
| **2D Cut List Optimization** | Unlimited projects | Multi-sheet mixed stock & offcut reuse |
| **Saw Blade Kerf & Grain Lock** | ✅ Fully Configurable | ✅ Advanced Multi-Blade Profiles |
| **Interactive Sheet Cut-Map** | Pan, zoom & part inspect | Step-by-step cut sequence check-off |
| **Units & Calculators** | Fractional inches & mm | Board-Foot lumber & edge-banding calculator |
| **Exports & Blueprints** | Plain-text & CSV export | Scaled Shop Blueprint PDF & high-res PNG |
| **AI Shop Advisor** | Offline heuristic advice | Gemini AI via Firebase AI Logic (Play) |
| **Ads & Trackers** | **100% Ad-Free & Offline** | **100% Ad-Free & Offline** |

---

## 🔒 Privacy & FOSS Purity Guarantee

| Guarantee | FOSS Build (`foss`) | Play Build (`play`) |
| :--- | :--- | :--- |
| **Trackers & Analytics** | 0 Trackers | Zero third-party ad networks |
| **Required Permissions** | Zero Network Permissions | Optional Google / Email Sign-In (Cloud Backup) |
| **Local Storage** | Standard Room DB (Local JSON Backup) | Standard Room DB & Isolated Firebase (`kerf-craft`) |

---

## 🛠️ Tech Stack
- **Language**: 100% Kotlin
- **UI Toolkit**: Jetpack Compose & Material 3 (Edge-to-Edge)
- **Architecture**: Clean Architecture, Coroutines & Flow, Room Database, DataStore
- **Native Android Superpowers**: Jetpack Glance Home Screen Widget, App Shortcuts, PDF Blueprint Export

---

## 🚀 Build from Source

```bash
git clone https://github.com/maansinghsidhu/kerf-craft.git
cd kerf-craft
./gradlew assembleFossDebug
```

---

## 📄 License

Licensed under the Apache License, Version 2.0. See [LICENSE](LICENSE) for details.