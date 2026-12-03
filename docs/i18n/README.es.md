# KerfCraft (`io.appfactory.kerfcraft`)

> **Idiomas:** [English](../../README.md) | **Español** | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-Coming%20Soon-blue?logo=google-play)](https://play.google.com/store/apps/details?id=io.appfactory.kerfcraft)
[![F-Droid](https://img.shields.io/badge/F-Droid-Ready-success?logo=f-droid)](https://f-droid.org)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-Available-orange?logo=android)](https://apt.izzysoft.de/packages/io.appfactory.kerfcraft)
[![GitHub Releases](https://img.shields.io/github/v/release/maansinghsidhu/kerf-craft?include_prereleases&logo=github)](https://github.com/maansinghsidhu/kerf-craft/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](../../LICENSE)

**KerfCraft** es un optimizador 2D de listas de corte para contrachapado y tableros sin conexión, diseñado con alta precisión para carpinteros, ebanistas y aficionados al bricolaje. Calcula diseños óptimos de paneles considerando el grosor de la hoja de sierra (kerf), la dirección de la veta y los márgenes de recorte.

---

## 🎨 Identidad Visual y Diseño
- **Arquetipo**: **Carpintería Japonesa y Taller de Planos** (crema abedul cálido `#F7F2E8` / superficies oscuras Shou-Sugi-Ban `#161412`, bermellón de lápiz de carpintero `#D94826` y azul prusiano de planos `#1D4ED8`).
- **Tipografía**: Encabezados Space Grotesk, cuerpo Plus Jakarta Sans y numerales técnicos JetBrains Mono para dimensiones fraccionarias (`24 3/8"`) y listas milimétricas.

---

## 📱 Funciones: Gratis vs. Pro

| Función | Plan Gratuito | Plan Pro Workshop |
| :--- | :---: | :---: |
| **Optimización de Corte 2D** | Proyectos ilimitados | Multitablero y reuso de retales |
| **Kerf de Sierra y Bloqueo de Veta** | ✅ Totalmente Configurable | ✅ Perfiles avanzados |
| **Plano de Corte Interactivo** | Zoom, paneo e inspección | Lista de verificación paso a paso |
| **Unidades y Calculadoras** | Pulgadas fraccionarias y mm | Pies tablares y tapacantos |
| **Exportación y Planos** | Texto plano y CSV | PDF a escala y PNG alta resolución |
| **Asesor IA de Taller** | Motor heurístico sin conexión | Gemini AI vía Firebase AI Logic (Play) |
| **Anuncios y Rastreadores** | **100 % Sin Anuncios y Offline** | **100 % Sin Anuncios y Offline** |

---

## 🔒 Privacidad y Pureza FOSS

| Garantía | Compilación FOSS (`foss`) | Compilación Play (`play`) |
| :--- | :--- | :--- |
| **Rastreadores y Analítica** | 0 Rastreadores | Cero redes publicitarias |
| **Permisos Requeridos** | Cero permisos de red | Inicio de sesión opcional (Copia en nube) |
| **Almacenamiento Local** | Base Room estándar (Copia JSON) | Room + Firebase aislado (`kerf-craft`) |

---

## 🛠️ Stack Tecnológico
- **Lenguaje**: 100 % Kotlin
- **Interfaz**: Jetpack Compose y Material 3 (Edge-to-Edge)
- **Arquitectura**: Clean Architecture, Coroutines & Flow, Room Database, DataStore
- **Superpoderes Android**: Widget Jetpack Glance, Accesos Directos, Exportación PDF

---

## 🚀 Compilar desde el Código Fuente

```bash
git clone https://github.com/maansinghsidhu/kerf-craft.git
cd kerf-craft
./gradlew assembleFossDebug
```

---

## 📄 Licencia

Licenciado bajo Apache License, Version 2.0. Consulta [LICENSE](../../LICENSE) para más detalles.
