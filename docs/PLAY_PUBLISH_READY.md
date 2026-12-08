# KerfCraft: Plywood Cut List — Google Play Production Submission Record

> **Status:** **SUBMITTED FOR GOOGLE PLAY PRODUCTION REVIEW** (`Changes in review` — 24 changes submitted; Production `1.0.1` / `versionCode = 10001` `In review` across **178 countries/regions** + Rest of world).

## 1. Release Identity & Signed Artifacts
| Field | Play Release (`playRelease`) | FOSS Release (`fossRelease`) |
| --- | --- | --- |
| **Application ID** | `com.kerfcraft` | `io.appfactory.kerfcraft` |
| **Google Play Console App ID** | `4976350495175709911` (`/developers/8473954499900856716/app/4976350495175709911`) | — |
| **Publisher Account** | Northfield Software (`8473954499900856716`) | Northfield Software |
| **Version** | `1.0.1` (`versionCode = 10001`) | `1.0.1` (`versionCode = 10001`) |
| **Android SDK** | `compileSdk = 36`, `targetSdk = 36`, `minSdk = 26` | `compileSdk = 36`, `targetSdk = 36`, `minSdk = 26` |
| **Uploaded Bundle SHA-256** | `1f965c87ad1b33019e898073852d0706d639a04ccceaa18957e51bd121adca13` + R8 `mapping.txt` | `app/build/outputs/apk/foss/release/app-foss-release.apk` |
| **R8 & Native Debug** | `android.enableR8.fullMode=true`, `ndk { debugSymbolLevel = "FULL" }`, `android:allowBackup="false"` | `android.enableR8.fullMode=true` |
| **Signature / DEX Audit** | `jarsigner -verify` (`jar verified.`) via gitignored `keystore/kerf-craft-upload.jks` | Zero `com.google.firebase`, `com.android.billingclient`, `com.google.android.gms` classes in DEX |
| **Play Manifest Permissions** | `INTERNET`, `ACCESS_NETWORK_STATE`, `com.android.vending.BILLING`, `USE_BIOMETRIC`, `USE_FINGERPRINT`, standard AndroidX/Play metadata (zero `AD_ID`, zero location/camera/contacts/storage permissions) | Zero analytics, zero Play/Firebase services |

## 2. Play Billing Library v8 (`8.0.0`) & Active Monetization Catalog
- **Billing Flag:** `BuildConfig.BILLING_ENABLED = true` on `play`, `false` on `foss`.
- **Debug-only Switcher:** Local preview tier toggles & unprovisioned Firebase auth fallbacks are strictly gated behind `BuildConfig.DEBUG` on `play` builds.
- **Disclosures:** All 13 locales include localized auto-renewal & Google Play cancellation disclosures and `app/src/play/res/raw/keep.xml` protects `@string/default_web_client_id`.

| Product ID | Type | Base Plan / Option | Reference Price | Live Play Status |
| --- | --- | --- | --- | --- |
| `kerfcraft_pro_monthly` | Subscription (`SUBS`) | `monthly-base` (`P1M`, `P7D` grace) | `$2.99 / mo` | **ACTIVE** (174 regions) |
| `kerfcraft_pro_yearly` | Subscription (`SUBS`) | `yearly-base` (`P1Y`, `P14D` grace) | `$19.99 / yr` | **ACTIVE** (174 regions) |
| `kerfcraft_pro_lifetime` | One-Time In-App (`INAPP`) | `lifetime-buy` | `$39.99` | **ACTIVE** (174 regions) |

## 3. Firebase & Google Play App Signing Wiring (`maani-apps`)
- **Firebase App:** `projects/maani-apps/androidApps/1:873321321204:android:0e03e61ad4ac9c7421c4a1` (`com.kerfcraft`)
- **Upload Key (`kerfcraft-upload`):**
  - `SHA-1`: `9E:84:33:C2:C8:DA:23:EB:22:A4:B0:CA:48:20:87:AA:A6:CB:DF:8A`
  - `SHA-256`: `80:28:0D:C5:84:51:2E:E9:25:99:44:FF:F7:8B:60:12:16:F4:55:1F:6C:89:59:B0:78:0D:5C:E5:A2:79:95:0F`
- **Google Play App Signing Keys (All Registered on Firebase `maani-apps`):**
  - Classical App Signing `SHA-1`: `0A:FA:CC:60:1F:65:84:C7:B5:C8:07:43:CB:01:AD:61:5A:C3:6F:20`
  - Classical App Signing `SHA-256`: `02:6F:43:18:E4:2A:20:3A:AC:92:5F:A5:3E:1F:AF:A6:5E:49:FC:31:2C:FE:CE:B5:4E:04:42:30:3A:FB:7F:C7`
  - Post-Quantum App Signing `SHA-1`: `C0:25:55:89:84:A9:94:18:A0:1A:4C:C6:EA:2A:29:4E:CC:F5:D3:8C`
  - Post-Quantum App Signing `SHA-256`: `91:A2:85:DB:70:8B:6F:D6:EB:EB:DC:D6:A9:A6:9C:A7:FB:EC:A6:3E:DC:DC:6D:49:3C:CF:EC:3A:A5:B5:D2:77`
  - Digital Asset Links / Initial App Signing `SHA-1`: `0C:6D:1C:D3:74:E0:79:9B:2F:0A:04:4B:38:33:C6:63:9E:6E:82:B4`
  - Digital Asset Links / Initial App Signing `SHA-256`: `57:C9:1F:86:0F:DE:1E:58:53:5A:0C:74:35:90:DA:B3:4B:9E:CD:A7:1F:EA:71:63:0D:1F:AC:BB:CA:88:E0:CC`
- **`google-services.json`:** Refreshed at `app/src/play/google-services.json` (`23,935` bytes) and synced to `GOOGLE_SERVICES_JSON_BASE64` on `maansinghsidhu/kerf-craft`.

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
