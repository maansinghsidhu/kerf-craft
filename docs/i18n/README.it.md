# KerfCraft (`io.appfactory.kerfcraft`)

> **Lingue:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | **Italiano** | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-Coming%20Soon-blue?logo=google-play)](https://play.google.com/store/apps/details?id=io.appfactory.kerfcraft)
[![F-Droid](https://img.shields.io/badge/F-Droid-Ready-success?logo=f-droid)](https://f-droid.org)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-Available-orange?logo=android)](https://apt.izzysoft.de/packages/io.appfactory.kerfcraft)
[![GitHub Releases](https://img.shields.io/github/v/release/maansinghsidhu/kerf-craft?include_prereleases&logo=github)](https://github.com/maansinghsidhu/kerf-craft/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](../../LICENSE)

**KerfCraft** è un ottimizzatore offline 2D di distinte di taglio per multistrato e pannelli, progettato per falegnami, mobilieri e appassionati di bricolage. Calcola schemi ottimali considerando spessore lama (kerf), direzione della venatura e margini di refilatura.

---

## 🎨 Identità Visiva
- **Archetipo**: **Falegnameria Giapponese & Officina Tavole** (crema betulla `#F7F2E8` / scuro Shou-Sugi-Ban `#161412`, vermiglio matita da carpentiere `#D94826` e blu di Prussia `#1D4ED8`).
- **Tipografia**: Titoli Space Grotesk, corpo Plus Jakarta Sans e numeri tecnici JetBrains Mono per pollici frazionari (`24 3/8"`) e millimetri.

---

## 📱 Funzionalità: Gratis vs. Pro

| Funzionalità | Piano Gratis | Piano Pro Workshop |
| :--- | :---: | :---: |
| **Ottimizzazione Taglio 2D** | Progetti illimitati | Multi-pannello & riuso sfridi |
| **Kerf Lama & Blocco Venatura** | ✅ Completamente Configurabile | ✅ Profili multi-lama avanzati |
| **Mappa di Taglio Interattiva** | Zoom, pan & ispezione | Checklist passo-passo |
| **Unità e Calcolatori** | Pollici frazionari & mm | Piedi-tavola & bordatura |
| **Esportazioni & Tavole** | TXT & CSV offline | PDF in scala & PNG alta risoluzione |
| **Consulente IA Bottega** | Motore euristico offline | Gemini AI via Firebase AI Logic (Play) |
| **Pubblicità e Tracker** | **100% Senza Pubblicità & Offline** | **100% Senza Pubblicità & Offline** |

---

## 🔒 Privacy & Purezza FOSS

| Garanzia | Build FOSS (`foss`) | Build Play (`play`) |
| :--- | :--- | :--- |
| **Tracker & Analitica** | 0 Tracker | Zero reti pubblicitarie |
| **Permessi Richiesti** | Zero permessi di rete | Accesso opzionale (Backup cloud) |
| **Archiviazione Locale** | Room DB standard (Backup JSON) | Room + Firebase isolato (`kerf-craft`) |

---

## 🛠️ Stack Tecnologico
- **Linguaggio**: 100% Kotlin
- **UI**: Jetpack Compose & Material 3 (Edge-to-Edge)
- **Architettura**: Clean Architecture, Coroutines & Flow, Room Database, DataStore
- **Funzioni Native Android**: Widget Jetpack Glance, Scorciatoie App, Esportazione PDF

---

## 🚀 Compilare dai Sorgenti

```bash
git clone https://github.com/maansinghsidhu/kerf-craft.git
cd kerf-craft
./gradlew assembleFossDebug
```

---

## 📄 Licenza

Distribuito sotto licenza Apache License, Version 2.0. Vedi [LICENSE](../../LICENSE).
