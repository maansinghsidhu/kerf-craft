# KerfCraft (`io.appfactory.kerfcraft`)

> **اللغات:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | **العربية**

[![Google Play](https://img.shields.io/badge/Google%20Play-Coming%20Soon-blue?logo=google-play)](https://play.google.com/store/apps/details?id=io.appfactory.kerfcraft)
[![F-Droid](https://img.shields.io/badge/F-Droid-Ready-success?logo=f-droid)](https://f-droid.org)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-Available-orange?logo=android)](https://apt.izzysoft.de/packages/io.appfactory.kerfcraft)
[![GitHub Releases](https://img.shields.io/github/v/release/maansinghsidhu/kerf-craft?include_prereleases&logo=github)](https://github.com/maansinghsidhu/kerf-craft/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](../../LICENSE)

**KerfCraft (كيرف كرافت)** هو مُحسِّن قوائم قص الخشب الرقائقي والألواح ثنائي الأبعاد عالي الدقة وبدون إنترنت، مصمم للنجارين وصانعي الخزائن وهواة الأعمال اليدوية. يحسب التخطيط الأمثل للألواح مع مراعاة عرض شفرة المنشار (Kerf) وقفل اتجاه الألياف وهوامش تشذيب الحواف.

---

## 🎨 الهوية البصرية
- **النمط**: **النجارة اليابانية وورشة المخططات** (لون خشب البتولا الدافئ `#F7F2E8` / الداكن `#161412`، وأحمر قلم النجار `#D94826`، والأزرق البروسي `#1D4ED8`).
- **الخطوط**: Space Grotesk للعناوين، وPlus Jakarta Sans للنصوص، وJetBrains Mono للأرقام الفنية للكسور (`24 3/8"`) والمليمترات.

---

## 📱 الميزات: المجاني مقابل Pro

| الميزة | الخطة المجانية | خطة Pro Workshop |
| :--- | :---: | :---: |
| **تحسين القص ثنائي الأبعاد** | مشاريع غير محدودة | تعدد الألواح واستغلال الفضلات |
| **عرض الشفرة وقفل الألياف** | ✅ قابل للتخصيص بالكامل | ✅ ملفات شفرات متعددة متقدمة |
| **مخطط القص التفاعلي** | تكبير وتحريك وفحص الأجزاء | قائمة تحقق خطوة بخطوة |
| **الوحدات والحاسبات** | بوصة كسرية وملم | حاسبة القدم اللوحي وشريط الحواف |
| **التصدير والمخططات** | نص عادي وCSV | مخطط PDF بمقياس رسم وPNG عالي الدقة |
| **مستشار الورشة الذكي** | محرك محلي بدون إنترنت | Gemini AI عبر Firebase AI Logic (Play) |
| **الإعلانات والتتبع** | **بدون إعلانات 100% وبدون إنترنت** | **بدون إعلانات 100% وبدون إنترنت** |

---

## 🔒 الخصوصية ونقاء المصدر المفتوح

| الضمان | نسخة FOSS (`foss`) | نسخة Play (`play`) |
| :--- | :--- | :--- |
| **التتبع والتحليلات** | 0 أدوات تتبع | بدون شبكات إعلانية |
| **الأذونات المطلوبة** | بدون إذن إنترنت | تسجيل دخول اختياري (نسخ سحابي) |
| **التخزين المحلي** | قاعدة Room قياسية (نسخة JSON) | Room وقاعدة Firebase معزولة (`kerf-craft`) |

---

## 🛠️ التقنيات المستخدمة
- **اللغة**: Kotlin 100%
- **واجهة المستخدم**: Jetpack Compose وMaterial 3
- **البنية**: Clean Architecture، Coroutines & Flow، Room Database، DataStore
- **ميزات أندرويد الأصلية**: أداة Jetpack Glance للشاشة الرئيسية، اختصارات التطبيق، تصدير مخططات PDF

---

## 🚀 البناء من المصدر

```bash
git clone https://github.com/maansinghsidhu/kerf-craft.git
cd kerf-craft
./gradlew assembleFossDebug
```

---

## 📄 الترخيص

مرخص بموجب Apache License, Version 2.0. راجع [LICENSE](../../LICENSE) للتفاصيل.
