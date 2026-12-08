# KerfCraft: Plywood Cut List — Google Play Publish Readiness Pack

> **Status:** Ready for One-Button Publish (`build_only` verified; **NOT** yet created or submitted in Google Play Console).

## 1. Release Identity & Signed Artifacts
| Field | Play Release (`playRelease`) | FOSS Release (`fossRelease`) |
| --- | --- | --- |
| **Application ID** | `com.kerfcraft` | `io.appfactory.kerfcraft` |
| **Publisher Account** | Northfield Software (`8473954499900856716`) | Northfield Software |
| **Version** | `1.0.1` (`versionCode = 10001`) | `1.0.1` (`versionCode = 10001`) |
| **Android SDK** | `compileSdk = 36`, `targetSdk = 36`, `minSdk = 26` | `compileSdk = 36`, `targetSdk = 36`, `minSdk = 26` |
| **Build Output** | `app/build/outputs/bundle/playRelease/app-play-release.aab` (`10,070,250` bytes) | `app/build/outputs/apk/foss/release/app-foss-release.apk` (`3,376,772` bytes) |
| **R8 & Native Debug** | `android.enableR8.fullMode=true`, `ndk { debugSymbolLevel = "FULL" }` | `android.enableR8.fullMode=true` |
| **Signature / DEX Audit** | `jarsigner -verify` (`jar verified.`) via gitignored `keystore/kerf-craft-upload.jks` | Zero `com.google.firebase`, `com.android.billingclient`, `com.google.android.gms` classes in DEX |
| **Play Manifest Permissions** | `INTERNET`, `ACCESS_NETWORK_STATE`, `com.android.vending.BILLING`, `USE_BIOMETRIC`, `USE_FINGERPRINT`, standard AndroidX/Play metadata (zero `AD_ID`, zero location/camera/contacts/storage permissions) | Zero analytics, zero Play/Firebase services |

## 2. Play Billing Library v8 (`8.0.0`) & Tiering
- **Billing Flag:** `BuildConfig.BILLING_ENABLED = true` on `play`, `false` on `foss`.
- **Debug-only Switcher:** Local preview tier toggles & unprovisioned Firebase auth fallbacks are strictly gated behind `BuildConfig.DEBUG` on `play` builds.
- **Disclosures:** All 13 locales include localized auto-renewal & Google Play cancellation disclosures (both introductory 7-day offers and standard billing periods) and `app/src/play/res/raw/keep.xml` protects `@string/default_web_client_id`.

| Product ID | Type | Default Reference Price | Notes |
| --- | --- | --- | --- |
| `kerfcraft_pro_monthly` | Subscription (`SUBS`) | `$2.99 / mo` | Configure monthly base plan (+ optional 7-day intro offer) in Play Console |
| `kerfcraft_pro_yearly` | Subscription (`SUBS`) | `$19.99 / yr` | Configure annual base plan (+ optional 7-day intro offer) in Play Console |
| `kerfcraft_pro_lifetime` | One-Time In-App (`INAPP`) | `$39.99` | Non-consumable lifetime unlock for KerfCraft Pro Workshop |

## 3. Firebase & OAuth Pre-Wiring (`maani-apps`)
- **Firebase App:** `projects/maani-apps/androidApps/1:873321321204:android:0e03e61ad4ac9c7421c4a1` (`com.kerfcraft`)
- **Upload Key Alias:** `kerfcraft-upload` (stored locally in gitignored `keystore/kerf-craft-upload.jks`)
- **Registered Upload Key SHA-1:** `9E:84:33:C2:C8:DA:23:EB:22:A4:B0:CA:48:20:87:AA:A6:CB:DF:8A`
- **Registered Upload Key SHA-256:** `80:28:0D:C5:84:51:2E:E9:25:99:44:FF:F7:8B:60:12:16:F4:55:1F:6C:89:59:B0:78:0D:5C:E5:A2:79:95:0F`
- **`google-services.json`:** Refreshed at `app/src/play/google-services.json` (`oauth_clients=1`) and synced to `GOOGLE_SERVICES_JSON_BASE64`.
- **Post-Create Play App Signing Step:** Once `com.kerfcraft` is created in Play Console and Google Play App Signing generates the Play App Signing certificate, add that App Signing SHA-1 & SHA-256 in Firebase Console (`maani-apps`) and refresh `GOOGLE_SERVICES_JSON_BASE64` if Play Re-signing replaces the upload signature for Google Sign-In.

## 4. Data Safety, Privacy & Content Rating Answers
- **Privacy Policy URL:** `https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#kerf-craft`
- **Account & Data Deletion URL:** `https://maansinghsidhu.github.io/northfield-software-ltd/delete-account.html#kerf-craft`
- **In-App Account Deletion:** 2-step `DELETE` confirmation + recent-login check + `CredentialManager.clearCredentialState(ClearCredentialStateRequest())` on sign-out and delete.
- **Data Safety Summary:**
  - Core woodworking cut lists, parts, offcuts, and lumber tallies work **100% offline** with no required account or internet access.
  - **Collected only if optional Google/Email Cloud Sync or AI Shop Advisor is invoked:**
    - Account info (Email address, User IDs, display name) — optional cloud authentication & cross-device project sync; encrypted in transit (TLS); user can delete anytime in-app or via web portal.
    - App content / user-generated projects — optional cloud backup in isolated database; deleted on account deletion.
    - Non-PII project/panel dimensions — sent to Gemini via Firebase AI Logic only when Pro users tap **Run AI Advisor** (never email or personal identifiers).
  - **Not collected:** Location, contacts, photos/media, advertising ID (`AD_ID` absent), crash analytics, or third-party ad tracking. Data is never sold or shared for advertising.
- **Suggested Play Store Category & Rating:** Tools / Productivity (`Everyone` / PEGI 3 / USK 0 — no UGC sharing, no location, no ads, no mature content; includes optional in-app purchases & digital subscriptions).

## 5. 13-Locale ASO & Studio Graphics Checklist
- **Locales Complete (`fastlane/metadata/android/`):** `en-US`, `es-ES`, `pt-BR`, `fr-FR`, `de-DE`, `it-IT`, `ja-JP`, `ko-KR`, `zh-CN`, `hi-IN`, `id`, `tr-TR`, `ar`.
- **Per-Locale Assets Verified:**
  - `title.txt` (<= 30 chars), `short_description.txt` (<= 80 chars), `full_description.txt` (<= 4000 chars, plain text, zero competitor names/FOSS leaks), `changelogs/10001.txt` (<= 500 bytes).
  - 4x-supersampled `icon.png` (`512x512`) and `featureGraphic.png` (`1024x500`).
  - Framed `1080x1920` `phoneScreenshots/01.png`–`04.png` captured in `9:41` Demo Mode and rendered via DirectWrite/HarfBuzz with native localization formatting.

## 6. Verification & GitHub Actions Secrets Status
- **Local Checks:**
  - `python scripts/validate_i18n.py kerf-craft` -> `[PASS]` across all 13 locales
  - `./gradlew.bat spotlessCheck detekt lintFossDebug testFossDebugUnitTest testPlayDebugUnitTest assembleFossRelease bundlePlayRelease` -> **PASS** (`43` tests in `testFossDebugUnitTest`, `43` tests in `testPlayDebugUnitTest`, `0` failures/errors/skipped)
  - Emulator QA (`footprint`, API 35): verified `fossDebug` & `playDebug` end-to-end across light/dark themes and `ar`, `hi-IN`, `de-DE`, `ja-JP`, `zh-CN` locales with zero `FATAL EXCEPTION` in `logcat`.
- **Configured GitHub Secrets (`maansinghsidhu/kerf-craft`):**
  1. `PLAY_KEYSTORE_BASE64`
  2. `PLAY_KEYSTORE_PASSWORD`
  3. `PLAY_KEY_ALIAS`
  4. `PLAY_KEY_PASSWORD`
  5. `GOOGLE_SERVICES_JSON_BASE64`
  6. `GOOGLE_PLAY_SERVICE_ACCOUNT_JSON`

## 7. One-Button Publish Command (Run After Creating `com.kerfcraft` in Play Console)
1. Create app **`KerfCraft: Plywood Cut List`** (`com.kerfcraft`) in Google Play Console under **Northfield Software**.
2. Create billing products `kerfcraft_pro_monthly`, `kerfcraft_pro_yearly`, and `kerfcraft_pro_lifetime` in Play Console -> Monetize with Play.
3. Upload the first signed AAB (`kerf-craft-play-release-aab` from the `build_only` workflow run artifacts or `app-play-release.aab`) once for initial Play Console app-key registration, and grant your Google Play API service account (`maani-apps-firebase-adminsdk-fbsvc`) Release Manager access.
4. Trigger automated Fastlane `supply` release anytime via:
   ```bash
   # Build and upload to internal track:
   gh workflow run play-publish.yml --repo maansinghsidhu/kerf-craft -f mode=upload_draft -f track=internal -f status=completed
   # Or publish to Google Play Production + sync 13-locale ASO metadata/graphics:
   gh workflow run play-publish.yml --repo maansinghsidhu/kerf-craft -f mode=upload_draft -f track=production -f status=completed
   ```
