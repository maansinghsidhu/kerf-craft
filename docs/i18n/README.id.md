# KerfCraft (`io.appfactory.kerfcraft`)

> **Bahasa:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | **Bahasa Indonesia** | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-Coming%20Soon-blue?logo=google-play)](https://play.google.com/store/apps/details?id=io.appfactory.kerfcraft)
[![F-Droid](https://img.shields.io/badge/F-Droid-Ready-success?logo=f-droid)](https://f-droid.org)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-Available-orange?logo=android)](https://apt.izzysoft.de/packages/io.appfactory.kerfcraft)
[![GitHub Releases](https://img.shields.io/github/v/release/maansinghsidhu/kerf-craft?include_prereleases&logo=github)](https://github.com/maansinghsidhu/kerf-craft/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](../../LICENSE)

**KerfCraft** adalah pengoptimal daftar potong triplek dan lembaran 2D offline berpresisi tinggi yang dirancang untuk tukang kayu, pembuat kabinet, dan pengrajin DIY. Aplikasi ini menghitung tata letak panel optimal dengan memperhitungkan lebar mata gergaji (kerf), kunci arah serat, dan margin potong tepi.

---

## 🎨 Identitas Visual
- **Arketipe**: **Bengkel Sambungan Kayu Jepang & Cetak Biru** (krem birch hangat `#F7F2E8` / gelap Shou-Sugi-Ban `#161412`, merah pensil tukang `#D94826`, dan biru Prusia `#1D4ED8`).
- **Tipografi**: Judul Space Grotesk, teks isi Plus Jakarta Sans, dan angka teknis JetBrains Mono untuk dimensi pecahan (`24 3/8"`) dan milimeter.

---

## 📱 Fitur: Gratis vs. Pro

| Fitur | Paket Gratis | Paket Pro Workshop |
| :--- | :---: | :---: |
| **Optimasi Daftar Potong 2D** | Proyek tak terbatas | Multi-lembar & pemakaian ulang sisa |
| **Kerf Gergaji & Kunci Serat** | ✅ Dapat Diatur Penuh | ✅ Profil multi-pisau lanjutan |
| **Peta Potong Interaktif** | Zoom, geser & inspeksi | Daftar periksa urutan potong |
| **Satuan & Kalkulator** | Inci pecahan & mm | Kalkulator board-foot & edge-banding |
| **Ekspor & Cetak Biru** | Ekspor teks & CSV | PDF berskala & PNG resolusi tinggi |
| **Penasihat AI Bengkel** | Mesin heuristik offline | Gemini AI via Firebase AI Logic (Play) |
| **Iklan & Pelacak** | **100% Bebas Iklan & Offline** | **100% Bebas Iklan & Offline** |

---

## 🔒 Jaminan Privasi & Kemurnian FOSS

| Jaminan | Build FOSS (`foss`) | Build Play (`play`) |
| :--- | :--- | :--- |
| **Pelacak & Analitik** | 0 Pelacak | Nol jaringan iklan |
| **Izin yang Diperlukan** | Nol izin jaringan | Login opsional (Cadangan cloud) |
| **Penyimpanan Lokal** | Room DB standar (Cadangan JSON) | Room DB & Firebase terisolasi (`kerf-craft`) |

---

## 🛠️ Tech Stack
- **Bahasa**: 100% Kotlin
- **UI Toolkit**: Jetpack Compose & Material 3 (Edge-to-Edge)
- **Arsitektur**: Clean Architecture, Coroutines & Flow, Room Database, DataStore
- **Fitur Asli Android**: Widget Layar Utama Jetpack Glance, Pintasan Aplikasi, Ekspor Cetak Biru PDF

---

## 🚀 Bangun dari Kode Sumber

```bash
git clone https://github.com/maansinghsidhu/kerf-craft.git
cd kerf-craft
./gradlew assembleFossDebug
```

---

## 📄 Lisensi

Dilisensikan di bawah Apache License, Version 2.0. Lihat [LICENSE](../../LICENSE) untuk detail.
