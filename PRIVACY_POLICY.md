# KerfCraft — Privacy Policy

**Last Updated:** 2026-12-03 · **Package IDs:** `com.kerfcraft` (Google Play) · `io.appfactory.kerfcraft` (FOSS)

> **Languages:** English | [Español](docs/i18n/PRIVACY_POLICY.es.md) | [Português (Brasil)](docs/i18n/PRIVACY_POLICY.pt-BR.md) | [Français](docs/i18n/PRIVACY_POLICY.fr.md) | [Deutsch](docs/i18n/PRIVACY_POLICY.de.md) | [Italiano](docs/i18n/PRIVACY_POLICY.it.md) | [日本語](docs/i18n/PRIVACY_POLICY.ja.md) | [한국어](docs/i18n/PRIVACY_POLICY.ko.md) | [简体中文](docs/i18n/PRIVACY_POLICY.zh-CN.md) | [हिन्दी](docs/i18n/PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](docs/i18n/PRIVACY_POLICY.id.md) | [Türkçe](docs/i18n/PRIVACY_POLICY.tr.md) | [العربية](docs/i18n/PRIVACY_POLICY.ar.md)

## 1. Offline-First Storage
KerfCraft stores your cut lists, sheet presets, shop offcuts, and lumber tallies locally on your device in a Room (SQLite) database. No account or internet access is required to use core tools.

## 2. Zero Ads & Zero Trackers
KerfCraft contains **no advertising SDKs**, **no behavioral analytics**, and **no third-party tracking libraries**.

## 3. Open-Source Offline Mode (`foss` Flavor)
The open-source `foss` build (distributed on F-Droid, IzzyOnDroid, and GitHub Releases) includes **zero Google Play Services or Firebase code** and declares **zero `INTERNET` permission**. All projects, presets, and JSON backups stay strictly on your device.

## 4. Optional Cloud Sync & AI Advisor (`play` Flavor)
Account sign-in is strictly optional. If you choose to sign in with Google or Email in the Google Play build, your session is scoped to KerfCraft's isolated Firebase Identity Platform tenant (`kerf-craft-2xssd`) and your backups are stored in KerfCraft's dedicated Firestore database (`kerf-craft`) under your user ID. If you invoke the Pro AI Advisor in the Play build, active cut-plan dimensions are sent to Gemini via Firebase AI Logic to generate optimization tips.

## 5. Local Data Portability & Account Deletion
You maintain full control over your data at all times:
- Export or restore a portable JSON backup of all projects directly from **Settings**.
- Clear temporary exported PDF, PNG, CSV, and TXT files from cache in one tap.
- Permanently delete your cloud backup and authentication account directly inside **Settings → Account & Cloud Sync → Delete Account**.
- Online privacy & account deletion portals: [Northfield Software Ltd Privacy Policy](https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#kerf-craft) · [Account Deletion Portal](https://maansinghsidhu.github.io/northfield-software-ltd/delete-account.html#kerf-craft)

## 6. Workshop Instrument Disclaimer
KerfCraft computes 2D sheet layouts, kerf clearances, rip/crosscut sequences, and board-foot estimates for planning convenience. Always verify physical tape measurements, blade thickness, and safe saw setup before cutting timber or sheet goods.
