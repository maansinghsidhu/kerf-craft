# KerfCraft (`io.appfactory.kerfcraft`)

> **Idiomas:** [English](../../README.md) | [Español](README.es.md) | **Português (Brasil)** | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-Coming%20Soon-blue?logo=google-play)](https://play.google.com/store/apps/details?id=io.appfactory.kerfcraft)
[![F-Droid](https://img.shields.io/badge/F-Droid-Ready-success?logo=f-droid)](https://f-droid.org)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-Available-orange?logo=android)](https://apt.izzysoft.de/packages/io.appfactory.kerfcraft)
[![GitHub Releases](https://img.shields.io/github/v/release/maansinghsidhu/kerf-craft?include_prereleases&logo=github)](https://github.com/maansinghsidhu/kerf-craft/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](../../LICENSE)

**KerfCraft** é um otimizador 2D offline de planos de corte para compensado, MDF e chapas, criado para marceneiros, montadores de móveis e entusiastas de bricolagem. Ele calcula o melhor aproveitamento considerando a espessura da serra (kerf), trava de veio e margens de refilo.

---

## 🎨 Identidade Visual
- **Arquétipo**: **Marcenaria Japonesa & Oficina de Plantas** (creme bétula `#F7F2E8` / escuro Shou-Sugi-Ban `#161412`, vermelhão lápis de carpinteiro `#D94826` e azul prussiano `#1D4ED8`).
- **Tipografia**: Títulos Space Grotesk, corpo Plus Jakarta Sans e numerais técnicos JetBrains Mono para polegadas fracionárias (`24 3/8"`) e milímetros.

---

## 📱 Recursos: Grátis vs. Pro

| Recurso | Plano Grátis | Plano Pro Workshop |
| :--- | :---: | :---: |
| **Otimização de Corte 2D** | Projetos ilimitados | Múltiplas chapas e reuso de sobras |
| **Kerf da Serra e Trava de Veio** | ✅ Totalmente Configurável | ✅ Perfis avançados |
| **Mapa de Corte Interativo** | Zoom, pan e inspeção | Checklist passo a passo |
| **Unidades e Calculadoras** | Polegadas fracionárias e mm | Pés-tábua e fita de borda |
| **Exportação e Plantas** | TXT e CSV offline | PDF em escala e PNG alta resolução |
| **Consultor IA da Oficina** | Motor heurístico offline | Gemini AI via Firebase AI Logic (Play) |
| **Anúncios e Rastreadores** | **100% Sem Anúncios e Offline** | **100% Sem Anúncios e Offline** |

---

## 🔒 Privacidade e Pureza FOSS

| Garantia | Build FOSS (`foss`) | Build Play (`play`) |
| :--- | :--- | :--- |
| **Rastreadores e Analítica** | 0 Rastreadores | Zero redes de anúncios |
| **Permissões Exigidas** | Zero permissões de rede | Login opcional (Backup em nuvem) |
| **Armazenamento Local** | Room DB padrão (Backup JSON) | Room + Firebase isolado (`kerf-craft`) |

---

## 🛠️ Stack Tecnológica
- **Linguagem**: 100% Kotlin
- **Interface**: Jetpack Compose & Material 3 (Edge-to-Edge)
- **Arquitetura**: Clean Architecture, Coroutines & Flow, Room Database, DataStore
- **Recursos Nativos Android**: Widget Jetpack Glance, Atalhos de App, Exportação PDF

---

## 🚀 Compilar do Código Fonte

```bash
git clone https://github.com/maansinghsidhu/kerf-craft.git
cd kerf-craft
./gradlew assembleFossDebug
```

---

## 📄 Licença

Licenciado sob Apache License, Version 2.0. Veja [LICENSE](../../LICENSE) para mais detalhes.
