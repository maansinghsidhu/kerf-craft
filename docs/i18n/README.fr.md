# KerfCraft (`io.appfactory.kerfcraft`)

> **Langues :** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | **Français** | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-Coming%20Soon-blue?logo=google-play)](https://play.google.com/store/apps/details?id=io.appfactory.kerfcraft)
[![F-Droid](https://img.shields.io/badge/F-Droid-Ready-success?logo=f-droid)](https://f-droid.org)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-Available-orange?logo=android)](https://apt.izzysoft.de/packages/io.appfactory.kerfcraft)
[![GitHub Releases](https://img.shields.io/github/v/release/maansinghsidhu/kerf-craft?include_prereleases&logo=github)](https://github.com/maansinghsidhu/kerf-craft/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](../../LICENSE)

**KerfCraft** est un optimiseur 2D hors ligne de fiches de débit pour contreplaqué et panneaux, conçu pour les menuisiers, ébénistes et bricoleurs. Il calcule les calepinages optimaux en tenant compte du trait de scie (kerf), du sens du fil du bois et des marges de délignage.

---

## 🎨 Identité Visuelle
- **Archétype** : **Menuiserie Japonaise & Atelier Bleu** (crème bouleau `#F7F2E8` / sombre Shou-Sugi-Ban `#161412`, vermillon crayon de charpentier `#D94826` et bleu de Prusse `#1D4ED8`).
- **Typographie** : Titres Space Grotesk, corps Plus Jakarta Sans et chiffres techniques JetBrains Mono pour les cotes fractionnaires (`24 3/8"`) et millimétriques.

---

## 📱 Fonctionnalités : Gratuit vs. Pro

| Fonctionnalité | Offre Gratuite | Offre Pro Workshop |
| :--- | :---: | :---: |
| **Optimisation 2D** | Projets illimités | Multi-panneaux & réemploi de chutes |
| **Trait de Scie & Sens du Fil** | ✅ Entièrement Configurable | ✅ Profils multi-lames avancés |
| **Plan de Coupe Interactif** | Zoom, pan & inspection | Liste de contrôle étape par étape |
| **Unités & Calculateurs** | Pouces fractionnaires & mm | Pied-planche & bande de chant |
| **Exports & Plans** | TXT & CSV hors ligne | PDF à l'échelle & PNG haute rés. |
| **Conseiller IA Atelier** | Moteur heuristique hors ligne | Gemini AI via Firebase AI Logic (Play) |
| **Publicités & Traceurs** | **100 % Sans Pub & Hors Ligne** | **100 % Sans Pub & Hors Ligne** |

---

## 🔒 Confidentialité & Pureté FOSS

| Garantie | Version FOSS (`foss`) | Version Play (`play`) |
| :--- | :--- | :--- |
| **Traceurs & Analytique** | 0 Traceur | Zéro réseau publicitaire |
| **Permissions Requises** | Zéro permission réseau | Connexion optionnelle (Synchro cloud) |
| **Stockage Local** | Room DB standard (Backup JSON) | Room + Firebase isolé (`kerf-craft`) |

---

## 🛠️ Stack Technique
- **Langage** : 100 % Kotlin
- **Interface** : Jetpack Compose & Material 3 (Edge-to-Edge)
- **Architecture** : Clean Architecture, Coroutines & Flow, Room Database, DataStore
- **Atouts Android** : Widget Jetpack Glance, Raccourcis d'Application, Export PDF

---

## 🚀 Compiler depuis les Sources

```bash
git clone https://github.com/maansinghsidhu/kerf-craft.git
cd kerf-craft
./gradlew assembleFossDebug
```

---

## 📄 Licence

Distribué sous licence Apache License, Version 2.0. Voir [LICENSE](../../LICENSE).
