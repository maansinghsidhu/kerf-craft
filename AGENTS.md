# AGENTS.md — KerfCraft (`io.appfactory.kerfcraft`)

You are an autonomous Android engineering agent working on **KerfCraft**, part of the **App Factory** open-source Android portfolio.

## 1. Non-Negotiable Architecture & Stack
- **Stack**: Native Kotlin, Jetpack Compose, Material 3, Coroutines/Flow, Room + KSP (`exportSchema = true`), DataStore Preferences, Glance AppWidgets, Navigation Compose.
- **SDK**: `compileSdk = 35`, `targetSdk = 35`, `minSdk = 26`, JDK 17, edge-to-edge enabled.
- **Dual Flavors (STRICT)**:
  - `foss`: 100% open-source, zero analytics, zero trackers, zero Firebase/Play Services, reproducible APK (`dependenciesInfo { includeInApk = false; includeInBundle = false }`).
  - `play`: All Google OAuth (Credential Manager + `googleid`), Firebase, and future Play Billing live strictly under `src/play/` behind `src/main/` interfaces. Never import `com.google.firebase.*` or `com.google.android.gms.*` inside `src/main/` or `src/foss/`.
- **Zero-Billing 2-Tier Monetization**:
  - Maintain `AppTier.FREE` and `AppTier.PRO` via `EntitlementRepository` (`BuildConfig.BILLING_ENABLED = false`) with a runtime `Free <-> Pro Preview` switcher in Settings so both tiers are 100% testable before Play Billing is enabled (1-file swap in `src/play/` later).
  - Both Free and Pro tiers must deliver real, high-craft value — never cripple the Free tier and never fake Pro features with empty dialogs.
- **Offline-First**: Core app functionality must work with zero internet, zero mandatory sign-up wall, and instant cold start.

## 2. Zero-Placeholder & Anti-Slop Policy
- Never leave `TODO`, `FIXME`, `NotImplementedError`, dummy `println`, or stub screens.
- Every button, tab, filter, export action, and Pro feature must be genuinely wired end-to-end.
- Author and follow `docs/DESIGN_IDENTITY.md` strictly: bespoke light + dark color palette, bundled SIL OFL fonts, signature interactive Canvas/visualizer, tactile haptics, polished empty states, first-run onboarding, rotation + 150% font-scale resilience (`maxLines` / `TextOverflow.Ellipsis` / adaptive layouts), and native Android superpowers (Glance Widget / Quick Settings Tile / App Shortcuts).
- Add stable `Modifier.testTag(...)` semantics on key navigation items, primary CTAs, inputs, and tier toggles so Maestro flows and Compose UI tests stay rock-solid.

## 3. Gradle, R8, Room & Robolectric Gotchas (Learned Across 23 Apps)
- **KSP + Room parallel race**: When using Room + KSP with `org.gradle.parallel=true`, add in `app/build.gradle.kts`:
  ```kotlin
  tasks.matching { it.name.startsWith("kspPlay") }.configureEach {
      mustRunAfter(tasks.matching { it.name.startsWith("kspFoss") })
  }
  ```
- **Room Schema Export**: Always set `exportSchema = true` on `@Database` and configure `ksp { arg("room.schemaLocation", "$projectDir/schemas") }` in `app/build.gradle.kts`.
- **R8 minification**: Release builds run `isMinifyEnabled = true` and `isShrinkResources = true`. Keep all `@Serializable` models, Room entities/DAOs, Glance receivers, and any reflection/JNI classes in `app/proguard-rules.pro`.
- **Play plugin isolation**: Only apply `com.google.gms.google-services` when `src/play/google-services.json` exists AND task names target `Play`; disable `*Foss*GoogleServices*` tasks.
- **Robolectric DataStore isolation**: Never share a global DataStore file across tests; create `PreferenceDataStoreFactory.create(scope = testScope) { File(Files.createTempDirectory("ds").toFile(), "prefs.preferences_pb") }`.
- **Compose test safety**: Never key `pointerInput` on mutable state (use `rememberUpdatedState`); key animated cards on stable IDs; keep unit tests fast and deterministic.

## 4. Zero-PC-Load 2-PR Cloud CI Workflow (CRITICAL)
- **NO local `./gradlew` runs!** Do NOT run `./gradlew` builds, tests, lint, or Android emulators on the local PC. Edit code cleanly, commit, and push to GitHub PRs — **GitHub Actions** runs 100% of compiling, Spotless, Detekt, Lint, dual-flavor unit tests, R8, FOSS purity, 16 KB alignment, and KVM Maestro E2E in the cloud for $0.
- **2-PR Workflow per App**:
  1. **PR #1 (`feat/full-app`)**: Complete engines, Room DB (`exportSchema = true`), bespoke `docs/DESIGN_IDENTITY.md` + UI screens, bundled SIL OFL fonts, Glance widget/shortcuts/tile, Fastlane ASO metadata, `LICENSE`, `README.md`, and unit + Robolectric tests → triggers **fast `compile-check` only** (`spotlessCheck`, `detekt`, `lintFossDebug`, `testFossDebugUnitTest`, `testPlayDebugUnitTest` — ~2–3 min). Fix any CI failures via `gh run view <run-id> --log-failed` until green, then merge to `main`.
  2. **PR #2 (`feat/qa-release-e2e`)**: 1-pass adversarial QA audit fixes + ProGuard/R8 rules + 3 deterministic Maestro E2E YAML flows in `.maestro/` → triggers the **full `release-and-maestro` gate** (`assembleFossRelease` + `assemblePlayRelease` R8 check, FOSS binary purity check, 16 KB alignment check, AVD-cached KVM emulator + 3 Maestro E2E flows + `logcat` 0-crash assertion + UI screenshots). Fix any CI failures from `gh run view <run-id> --log-failed` until 100% green, then merge to `main`.
- **Token & Model Efficiency**: Use `Model="flash_lite"` for pure boilerplate workers (Fastlane ASO, `LICENSE`, `README.md`, Room entities), `Model="flash"` for unit/Robolectric tests & QA audits, and primary model for architecture & bespoke Compose UI.
- **Windows Git Auth**: Always pass `-c credential.helper= -c credential.helper="!gh auth git-credential"` with `GIT_TERMINAL_PROMPT=0` on `git push` / `git fetch`.
