# KerfCraft (`io.appfactory.kerfcraft`)

> **언어:** [English](../../README.md) | [Español](README.es.md) | [Português (Brasil)](README.pt-BR.md) | [Français](README.fr.md) | [Deutsch](README.de.md) | [Italiano](README.it.md) | [日本語](README.ja.md) | **한국어** | [简体中文](README.zh-CN.md) | [हिन्दी](README.hi.md) | [Bahasa Indonesia](README.id.md) | [Türkçe](README.tr.md) | [العربية](README.ar.md)

[![Google Play](https://img.shields.io/badge/Google%20Play-Coming%20Soon-blue?logo=google-play)](https://play.google.com/store/apps/details?id=io.appfactory.kerfcraft)
[![F-Droid](https://img.shields.io/badge/F-Droid-Ready-success?logo=f-droid)](https://f-droid.org)
[![IzzyOnDroid](https://img.shields.io/badge/IzzyOnDroid-Available-orange?logo=android)](https://apt.izzysoft.de/packages/io.appfactory.kerfcraft)
[![GitHub Releases](https://img.shields.io/github/v/release/maansinghsidhu/kerf-craft?include_prereleases&logo=github)](https://github.com/maansinghsidhu/kerf-craft/releases)
[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](../../LICENSE)

**KerfCraft(커프크래프트)**는 목공인, 가구 제작자 및 DIY 사용자를 위해 설계된 고정밀 오프라인 2D 합판 및 판재 재단 최적화 도구입니다. 톱날 커프(두께), 나뭇결 방향 잠금, 테두리 트리밍 여백을 반영해 최적의 배치를 계산합니다.

---

## 🎨 시각적 정체성
- **아키타입**: **일본식 짜맞춤 & 청사진 공방** (따뜻한 자작나무 크림 `#F7F2E8` / 탄화 쇼우기반 `#161412`, 목수 연필 주홍 `#D94826`, 청사진 프러시안 블루 `#1D4ED8`).
- **타이포그래피**: Space Grotesk 제목, Plus Jakarta Sans 본문, 분수 치수(`24 3/8"`) 및 mm 규격용 JetBrains Mono 기술 숫자.

---

## 📱 기능 비교: 무료 vs. Pro

| 기능 | 무료 티어 | Pro Workshop 티어 |
| :--- | :---: | :---: |
| **2D 재단 최적화** | 무제한 프로젝트 | 다중 원판 및 자투리 재활용 |
| **톱날 커프 & 결 잠금** | ✅ 세부 설정 가능 | ✅ 고급 다중 톱날 프로필 |
| **대화형 재단 도면** | 확대/이동 및 부재 점검 | 단계별 절단 순서 체크리스트 |
| **단위 및 계산기** | 분수 인치 & mm | 보드피트 & 엣지밴딩 계산기 |
| **내보내기 & 청사진** | TXT & CSV 내보내기 | 축척 PDF 도면 & 고해상도 PNG |
| **AI 작업실 조언기** | 오프라인 휴리스틱 엔진 | Firebase AI Logic 기반 Gemini AI (Play) |
| **광고 & 추적기** | **100% 무광고 & 오프라인** | **100% 무광고 & 오프라인** |

---

## 🔒 개인정보 및 FOSS 순수성

| 보장 항목 | FOSS 빌드 (`foss`) | Play 빌드 (`play`) |
| :--- | :--- | :--- |
| **추적기 & 분석** | 추적기 0개 | 광고 네트워크 없음 |
| **필수 권한** | 네트워크 권한 없음 | 선택적 로그인 (클라우드 백업) |
| **로컬 저장소** | 표준 Room DB (JSON 백업) | Room DB & 격리된 Firebase (`kerf-craft`) |

---

## 🛠️ 기술 스택
- **언어**: 100% Kotlin
- **UI**: Jetpack Compose & Material 3 (Edge-to-Edge)
- **아키텍처**: Clean Architecture, Coroutines & Flow, Room Database, DataStore
- **네이티브 Android 기능**: Jetpack Glance 위젯, 앱 바로가기, PDF 청사진 내보내기

---

## 🚀 소스에서 빌드하기

```bash
git clone https://github.com/maansinghsidhu/kerf-craft.git
cd kerf-craft
./gradlew assembleFossDebug
```

---

## 📄 라이선스

Apache License, Version 2.0에 따라 라이선스가 부여됩니다. 자세한 내용은 [LICENSE](../../LICENSE)를 참조하세요.
