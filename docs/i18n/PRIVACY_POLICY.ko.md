# KerfCraft — 개인정보 처리방침

**최종 업데이트:** 2026-12-07 · **패키지 ID:** `com.kerfcraft` (Google Play) · `io.appfactory.kerfcraft` (FOSS)

> **언어:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | **한국어** | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. 오프라인 우선 로컬 저장소
KerfCraft는 재단 목록, 원판 프리셋, 자투리 및 목재 데이터를 기기 내 Room(SQLite) 데이터베이스에 저장합니다. 핵심 도구를 사용하는 데 계정이나 인터넷 연결이 필요하지 않습니다.

## 2. 무광고 & 무추적
KerfCraft는 **광고 SDK**, **행동 분석**, **타사 추적 라이브러리**를 전혀 포함하지 않습니다.

## 3. 오픈소스 오프라인 모드 (`foss` 플레이버)
F-Droid, IzzyOnDroid 및 GitHub Releases에서 배포되는 `foss` 빌드는 **Google Play Services 또는 Firebase 코드를 전혀 포함하지 않으며** **`INTERNET` 권한을 선언하지 않습니다**. 모든 프로젝트와 JSON 백업은 기기에만 보관됩니다.

## 4. 선택적 클라우드 동기화 및 AI 조언기 (`play` 플레이버)
계정 로그인은 완전히 선택 사항입니다. Google Play 빌드에서 로그인하면 세션 및 백업이 TLS로 암호화 전송되어 KerfCraft 전용 DB(`kerf-craft`)에 저장됩니다. Pro AI 조언기 실행 시 활성 판재 및 부품 치수만(이메일 및 개인정보 제외) Firebase AI Logic을 통해 Gemini로 전송됩니다.

## 5. 데이터 이동성 및 계정 삭제
사용자는 언제든 데이터에 대한 완전한 제어권을 가집니다:
- **설정**에서 모든 프로젝트의 JSON 백업을 내보내거나 복원할 수 있습니다.
- 한 번의 탭으로 임시 PDF, PNG, CSV, TXT 캐시 파일을 삭제할 수 있습니다.
- **설정 → 계정 및 클라우드 동기화 → 계정 삭제**에서 클라우드 백업 및 계정을 영구 삭제할 수 있습니다.
- 온라인 개인정보 처리방침 및 계정 삭제 포털: [Northfield Software Ltd Privacy Policy](https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#kerf-craft) · [Account Deletion Portal](https://maansinghsidhu.github.io/northfield-software-ltd/delete-account.html#kerf-craft)

## 6. 작업실 도구 고지사항
KerfCraft는 계획 편의를 위해 2D 배치, 커프 간격, 절단 순서 및 보드피트 추정치를 계산합니다. 실제 절단 전 항상 줄자 측정값, 톱날 두께 및 안전 장치를 직접 확인하세요.
