# KerfCraft — Kebijakan Privasi

**Pembaruan Terakhir:** 2026-12-07 · **ID Paket:** `com.kerfcraft` (Google Play) · `io.appfactory.kerfcraft` (FOSS)

> **Bahasa:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | [日本語](PRIVACY_POLICY.ja.md) | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | **Bahasa Indonesia** | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. Penyimpanan Offline-Pertama
KerfCraft menyimpan daftar potong, preset lembar, sisa kayu bengkel, dan daftar kayu secara lokal di perangkat Anda dalam database Room (SQLite). Tidak ada akun atau akses internet yang diperlukan untuk menggunakan alat inti.

## 2. Tanpa Iklan & Tanpa Pelacak
KerfCraft tidak mengandung **SDK iklan**, **analitik perilaku**, atau **pustaka pelacakan pihak ketiga**.

## 3. Mode Offline Sumber Terbuka (Varian `foss`)
Build sumber terbuka `foss` (didistribusikan di F-Droid, IzzyOnDroid, dan GitHub Releases) memuat **nol kode Google Play Services atau Firebase** dan menyatakan **nol izin `INTERNET`**. Semua proyek dan cadangan JSON tetap berada di perangkat Anda.

## 4. Sinkronisasi Cloud & Penasihat AI Opsional (Varian `play`)
Login akun bersifat opsional. Jika masuk di build Google Play, sesi dan cadangan dienkripsi saat transmisi (TLS) dan disimpan terisolasi di KerfCraft (`kerf-craft-2xssd` / `kerf-craft`). Saat memanggil Penasihat AI Pro, hanya ukuran papan dan potongan aktif (tanpa email atau data pribadi) yang dikirim ke Gemini melalui Firebase AI Logic.

## 5. Portabilitas Data Lokal & Penghapusan Akun
Anda memegang kendali penuh atas data Anda:
- Ekspor atau pulihkan cadangan JSON portabel langsung dari **Setelan**.
- Hapus file sementara PDF, PNG, CSV, dan TXT dari cache dengan satu ketukan.
- Hapus permanen cadangan cloud dan akun Anda di **Setelan → Akun & Sinkronisasi Cloud → Hapus Akun**.
- Portal privasi & penghapusan akun daring: [Northfield Software Ltd Privacy Policy](https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#kerf-craft) · [Account Deletion Portal](https://maansinghsidhu.github.io/northfield-software-ltd/delete-account.html#kerf-craft)

## 6. Penafian Alat Bengkel
KerfCraft menghitung tata letak 2D, kelonggaran kerf, urutan potong, dan estimasi board-foot untuk kemudahan perencanaan. Selalu periksa pengukuran pita fisik, ketebalan mata gergaji, dan keselamatan sebelum memotong.
