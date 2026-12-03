# KerfCraft (`io.appfactory.kerfcraft`)

> **Sprachen:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | **Deutsch** | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-Coming%20Soon-blue?logo=google-play)](https://play.google.com/store/apps/details?id=io.appfactory.kerfcraft)
[![F-Droid](https://img.shields.io/badge/F-Droid-Ready-success?logo=f-droid)](https://f-droid.org)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-Available-orange?logo=android)](https://apt.izzysoft.de/packages/io.appfactory.kerfcraft)
[![GitHub Releases](https://img.shields.io/github/v/release/maansinghsidhu/kerf-craft?include_prereleases&logo=github)](https://github.com/maansinghsidhu/kerf-craft/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](../../LICENSE)

**KerfCraft** ist ein hochpräziser Offline-2D-Plattenzuschnittoptimierer für Tischler, Schreiner und Heimwerker. Er berechnet optimale Aufteilungen unter Berücksichtigung von Sägeblattbreite (Kerf), Maserrichtung und Besäumzugabe.

---

## 🎨 Visuelle Identität
- **Archetyp**: **Japanische Holzverbindung & Blaupausen-Werkstatt** (warmes Birken-Creme `#F7F2E8` / verkohltes Shou-Sugi-Ban `#161412`, Zimmermannsbleistift-Zinnober `#D94826` und Preußischblau `#1D4ED8`).
- **Typografie**: Space Grotesk Überschriften, Plus Jakarta Sans Text und JetBrains Mono für Bruchmaße (`24 3/8"`) und Millimeterlisten.

---

## 📱 Funktionen: Gratis vs. Pro

| Funktion | Gratis-Tarif | Pro Workshop-Tarif |
| :--- | :---: | :---: |
| **2D-Zuschnittoptimierung** | Unbegrenzte Projekte | Mehrplatten & Reststück-Wiederverwendung |
| **Säge-Kerf & Maserungssperre** | ✅ Voll Konfigurierbar | ✅ Erweiterte Sägeblatt-Profile |
| **Interaktiver Schnittplan** | Zoom, Pan & Teile-Inspektion | Schritt-für-Schritt-Schnittfolge |
| **Einheiten & Rechner** | Bruch-Zoll & mm | Board-Foot- & Kantenband-Rechner |
| **Exporte & Baupläne** | TXT- & CSV-Export | Skalierter PDF-Plan & High-Res PNG |
| **KI-Werkstattberater** | Offline-Heuristik-Engine | Gemini AI über Firebase AI Logic (Play) |
| **Werbung & Tracker** | **100 % Werbefrei & Offline** | **100 % Werbefrei & Offline** |

---

## 🔒 Datenschutz & FOSS-Reinheit

| Garantie | FOSS-Build (`foss`) | Play-Build (`play`) |
| :--- | :--- | :--- |
| **Tracker & Analytik** | 0 Tracker | Keine Werbenetzwerke |
| **Berechtigungen** | Keine Netzwerkberechtigung | Optionaler Login (Cloud-Backup) |
| **Lokaler Speicher** | Standard Room DB (JSON-Backup) | Room DB & isoliertes Firebase (`kerf-craft`) |

---

## 🛠️ Tech-Stack
- **Sprache**: 100 % Kotlin
- **UI**: Jetpack Compose & Material 3 (Edge-to-Edge)
- **Architektur**: Clean Architecture, Coroutines & Flow, Room Database, DataStore
- **Native Android-Features**: Jetpack Glance Widget, App-Shortcuts, PDF-Export

---

## 🚀 Aus Quellcode Bauen

```bash
git clone https://github.com/maansinghsidhu/kerf-craft.git
cd kerf-craft
./gradlew assembleFossDebug
```

---

## 📄 Lizenz

Lizenziert unter Apache License, Version 2.0. Siehe [LICENSE](../../LICENSE).
