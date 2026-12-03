# KerfCraft (`io.appfactory.kerfcraft`)

> **भाषाएँ:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | [한국어](README.ko.md) | [简体中文](README.zh-CN.md) | **हिन्दी** | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-Coming%20Soon-blue?logo=google-play)](https://play.google.com/store/apps/details?id=io.appfactory.kerfcraft)
[![F-Droid](https://img.shields.io/badge/F-Droid-Ready-success?logo=f-droid)](https://f-droid.org)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-Available-orange?logo=android)](https://apt.izzysoft.de/packages/io.appfactory.kerfcraft)
[![GitHub Releases](https://img.shields.io/github/v/release/maansinghsidhu/kerf-craft?include_prereleases&logo=github)](https://github.com/maansinghsidhu/kerf-craft/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](../../LICENSE)

**KerfCraft (केर्फ़क्राफ़्ट)** बढ़ई, कैबिनेट निर्माताओं और DIY कारीगरों के लिए डिज़ाइन किया गया एक उच्च-सटीकता वाला ऑफ़लाइन 2D प्लाईवुड और शीट-गुड्स कट लिस्ट ऑप्टिमाइज़र है। यह आरी ब्लेड की केर्फ़ चौड़ाई, ग्रेन दिशा लॉक और एज-ट्रिम मार्जिन को ध्यान में रखकर सर्वोत्तम पैनल लेआउट की गणना करता है।

---

## 🎨 विज़ुअल पहचान
- **शैली**: **जापानी जॉइनरी व ब्लूप्रिंट वर्कशॉप** (गर्म बर्च क्रीम `#F7F2E8` / शू-सुगी-बैन डार्क `#161412`, कारपेंटर पेंसिल सिंदूरी `#D94826` और ब्लूप्रिंट प्रशियन ब्लू `#1D4ED8`)।
- **फ़ॉन्ट**: Space Grotesk शीर्षक, Plus Jakarta Sans बॉडी, और फ्रैक्शनल इंच (`24 3/8"`) व मिलीमीटर कट लिस्ट के लिए JetBrains Mono।

---

## 📱 सुविधाएँ: मुफ़्त बनाम Pro

| सुविधा | मुफ़्त टियर | Pro Workshop टियर |
| :--- | :---: | :---: |
| **2D कट लिस्ट ऑप्टिमाइज़ेशन** | असीमित प्रोजेक्ट्स | मल्टी-शीट व ऑफकट पुनः उपयोग |
| **आरी केर्फ़ व ग्रेन लॉक** | ✅ पूर्ण कॉन्फ़िगरेबल | ✅ उन्नत मल्टी-ब्लेड प्रोफ़ाइल |
| **इंटरैक्टिव शीट कट-मैप** | ज़ूम, पैन व पार्ट निरीक्षण | चरण-दर-चरण कट अनुक्रम चेकलिस्ट |
| **इकाइयाँ व कैलकुलेटर** | फ्रैक्शनल इंच व mm | बोर्ड-फुट व एज-बैंडिंग कैलकुलेटर |
| **एक्सपोर्ट व ब्लूप्रिंट** | सादा टेक्स्ट व CSV | स्केल्ड PDF ब्लूप्रिंट व हाई-रेज़ PNG |
| **AI शॉप सलाहकार** | ऑफ़लाइन ह्यूरिस्टिक इंजन | Firebase AI Logic द्वारा Gemini AI (Play) |
| **विज्ञापन व ट्रैकर** | **100% विज्ञापन-मुक्त व ऑफ़लाइन** | **100% विज्ञापन-मुक्त व ऑफ़लाइन** |

---

## 🔒 गोपनीयता व FOSS शुद्धता

| गारंटी | FOSS बिल्ड (`foss`) | Play बिल्ड (`play`) |
| :--- | :--- | :--- |
| **ट्रैकर व एनालिटिक्स** | 0 ट्रैकर | शून्य विज्ञापन नेटवर्क |
| **आवश्यक अनुमतियाँ** | शून्य नेटवर्क अनुमति | वैकल्पिक साइन-इन (क्लाउड बैकअप) |
| **स्थानीय स्टोरेज** | मानक Room DB (JSON बैकअप) | Room DB व पृथक Firebase (`kerf-craft`) |

---

## 🛠️ टेक स्टैक
- **भाषा**: 100% Kotlin
- **UI टूलकिट**: Jetpack Compose & Material 3 (Edge-to-Edge)
- **आर्किटेक्चर**: Clean Architecture, Coroutines & Flow, Room Database, DataStore
- **नेटिव Android सुपरपावर**: Jetpack Glance होम स्क्रीन विजेट, ऐप शॉर्टकट, PDF ब्लूप्रिंट एक्सपोर्ट

---

## 🚀 सोर्स से बिल्ड करें

```bash
git clone https://github.com/maansinghsidhu/kerf-craft.git
cd kerf-craft
./gradlew assembleFossDebug
```

---

## 📄 लाइसेंस

Apache License, Version 2.0 के अंतर्गत लाइसेंस प्राप्त। विवरण के लिए [LICENSE](../../LICENSE) देखें।
