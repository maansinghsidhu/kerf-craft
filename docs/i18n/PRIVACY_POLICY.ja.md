# KerfCraft — プライバシーポリシー

**最終更新日:** 2026-12-07 · **パッケージID:** `com.kerfcraft` (Google Play) · `io.appfactory.kerfcraft` (FOSS)

> **言語:** [English](../../PRIVACY_POLICY.md) | [Español](PRIVACY_POLICY.es.md) | [Português (Brasil)](PRIVACY_POLICY.pt-BR.md) | [Français](PRIVACY_POLICY.fr.md) | [Deutsch](PRIVACY_POLICY.de.md) | [Italiano](PRIVACY_POLICY.it.md) | **日本語** | [한국어](PRIVACY_POLICY.ko.md) | [简体中文](PRIVACY_POLICY.zh-CN.md) | [हिन्दी](PRIVACY_POLICY.hi.md) | [Bahasa Indonesia](PRIVACY_POLICY.id.md) | [Türkçe](PRIVACY_POLICY.tr.md) | [العربية](PRIVACY_POLICY.ar.md)

## 1. オフラインファーストのローカル保存
KerfCraft は木取りリスト、原板プリセット、端材、木材リストを端末内の Room (SQLite) データベースにローカル保存します。基本機能の利用にアカウントやインターネット接続は不要です。

## 2. 広告ゼロ・トラッカーゼロ
KerfCraft には **広告 SDK**、**行動分析ツール**、**サードパーティ製トラッキングライブラリ** が一切含まれていません。

## 3. オープンソース・オフラインモード（`foss` フレーバー）
F-Droid、IzzyOnDroid、GitHub Releases で配布される `foss` ビルドは、**Google Play Services および Firebase コードを一切含まず**、**`INTERNET` 権限も宣言しません**。すべてのプロジェクトと JSON バックアップは端末内に留まります。

## 4. 任意のクラウド同期と AI アドバイザー（`play` フレーバー）
ログインは完全に任意です。Google Play 版でサインインした場合、セッションとバックアップは TLS 暗号化通信され、KerfCraft 専用データベース（`kerf-craft`）に保存されます。Pro AI アドバイザー実行時は現在の板材・部材寸法のみ（メールや個人情報は非送信）が Firebase AI Logic 経由で Gemini に送信されます。

## 5. データポータビリティとアカウント削除
いつでもデータを完全に管理できます：
- **設定** から全プロジェクトの JSON バックアップを出力・復元できます。
- 一時的な PDF / PNG / CSV / TXT キャッシュをワンタップで削除できます。
- **設定 → アカウント＆クラウド同期 → アカウント削除** からクラウドデータとアカウントを完全削除できます。
- オンラインのプライバシーおよびアカウント削除ポータル: [Northfield Software Ltd Privacy Policy](https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#kerf-craft) · [Account Deletion Portal](https://maansinghsidhu.github.io/northfield-software-ltd/delete-account.html#kerf-craft)

## 6. 木工ツールに関する免責事項
KerfCraft は計画作成のために 2D 配置・カーフ余白・切断手順・材積を算出します。実際の切断前には必ず実寸測定、鋸刃の厚み、安全装置を確認してください。
