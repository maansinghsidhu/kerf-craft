# KerfCraft (`io.appfactory.kerfcraft`)

> **Diller:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | **Türkçe** | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-Coming%20Soon-blue?logo=google-play)](https://play.google.com/store/apps/details?id=io.appfactory.kerfcraft)
[![F-Droid](https://img.shields.io/badge/F-Droid-Ready-success?logo=f-droid)](https://f-droid.org)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-Available-orange?logo=android)](https://apt.izzysoft.de/packages/io.appfactory.kerfcraft)
[![GitHub Releases](https://img.shields.io/github/v/release/maansinghsidhu/kerf-craft?include_prereleases&logo=github)](https://github.com/maansinghsidhu/kerf-craft/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](../../LICENSE)

**KerfCraft**, marangozlar, mobilya ustaları ve kendin-yap tutkunları için geliştirilmiş yüksek hassasiyetli, çevrimdışı 2D kontraplak ve levha kesim optimizasyon aracıdır. Testere bıçağı kesim payını (kerf), damar yönü kilidini ve kenar düzeltme paylarını hesaba katarak en verimli yerleşimi hesaplar.

---

## 🎨 Görsel Kimlik
- **Arketip**: **Japon Ahşap Birleştirme ve Plan Atölyesi** (sıcak huş kremi `#F7F2E8` / yanık Shou-Sugi-Ban `#161412`, marangoz kalemi kırmızısı `#D94826` ve Prusya mavisi `#1D4ED8`).
- **Tipografi**: Space Grotesk başlıklar, Plus Jakarta Sans gövde ve kesirli ölçüler (`24 3/8"`) için JetBrains Mono teknik rakamlar.

---

## 📱 Özellikler: Ücretsiz vs. Pro

| Özellik | Ücretsiz Katman | Pro Workshop Katmanı |
| :--- | :---: | :---: |
| **2D Kesim Listesi Optimizasyonu** | Sınırsız proje | Çoklu levha ve artık kullanımı |
| **Testere Kerf ve Damar Kilidi** | ✅ Tam Ayarlanabilir | ✅ Gelişmiş çoklu bıçak profilleri |
| **Etkileşimli Kesim Haritası** | Yakınlaştırma ve inceleme | Adım adım kesim kontrol listesi |
| **Birimler ve Hesaplayıcılar** | Kesirli inç ve mm | Board-Foot ve kenar bandı hesabı |
| **Dışa Aktarma ve Planlar** | Düz metin ve CSV | Ölçekli PDF plan ve yüksek çöz. PNG |
| **YZ Atölye Danışmanı** | Çevrimdışı kural motoru | Firebase AI Logic ile Gemini AI (Play) |
| **Reklam ve İzleyiciler** | **%100 Reklamsız ve Çevrimdışı** | **%100 Reklamsız ve Çevrimdışı** |

---

## 🔒 Gizlilik ve FOSS Saflığı

| Garanti | FOSS Sürümü (`foss`) | Play Sürümü (`play`) |
| :--- | :--- | :--- |
| **İzleyiciler ve Analitik** | 0 İzleyici | Sıfır reklam ağı |
| **Gerekli İzinler** | Sıfır ağ izni | İsteğe bağlı giriş (Bulut yedeği) |
| **Yerel Depolama** | Standart Room DB (JSON yedeği) | Room DB ve izole Firebase (`kerf-craft`) |

---

## 🛠️ Teknoloji Yığını
- **Dil**: %100 Kotlin
- **Arayüz**: Jetpack Compose & Material 3 (Edge-to-Edge)
- **Mimari**: Clean Architecture, Coroutines & Flow, Room Database, DataStore
- **Yerel Android Özellikleri**: Jetpack Glance Widget, Uygulama Kısayolları, PDF Plan Çıktısı

---

## 🚀 Kaynaktan Derleme

```bash
git clone https://github.com/maansinghsidhu/kerf-craft.git
cd kerf-craft
./gradlew assembleFossDebug
```

---

## 📄 Lisans

Apache License, Version 2.0 altında lisanslanmıştır. Ayrıntılar için [LICENSE](../../LICENSE) dosyasına bakın.
