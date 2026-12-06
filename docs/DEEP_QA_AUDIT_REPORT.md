# KerfCraft — Deep QA Button, Feature, Screenshot & 13-Language Visual Audit Report

- **Application**: KerfCraft (`io.appfactory.kerfcraft` FOSS / `com.kerfcraft` Play)
- **Repository**: https://github.com/maansinghsidhu/kerf-craft
- **Branch / PR**: `feat/deep-qa-button-i18n-audit` (PR #5)
- **Verified CI Run**: https://github.com/maansinghsidhu/kerf-craft/actions/runs/47637635630 (`b76c328` — **100% Green**: Stage 1 static analysis/lint/dual-flavor tests + Stage 2 R8 release APKs, FOSS binary purity, 16 KB alignment, KVM API 33 emulator Maestro E2E button flows, 13-language screenshot sweep, and logcat 0-crash assertion)
- **Verification Artifact**: `ci-review-artifacts-47637635630` (47 button E2E PNGs, `buttons_contact_sheet.png`, 26 locale PNGs across 13 locales, `i18n_contact_sheet.png`, `maestro-report.xml`, `logcat.txt`, `maestro-run.mp4`)

---

## 1. Execution & Test Gate Summary

| Check | Scope | Result |
|---|---|---|
| `spotlessCheck detekt lintFossDebug` | Kotlin ktlint formatting, Detekt static rules, Android Lint | **PASS** (Stage 1) |
| `testFossDebugUnitTest` & `testPlayDebugUnitTest` | Dual-flavor JVM + Robolectric unit & UI test suites | **PASS** (Stage 1) |
| Dual-flavor R8 Release + FOSS Purity + 16 KB Check | `assembleFossRelease`, `assemblePlayRelease`, zero GMS/Firebase in FOSS, ELF alignment | **PASS** (Stage 2) |
| Maestro KVM E2E Button Flows (`maestro-report.xml`) | `01-cutmap-all-buttons`, `02-lumber-all-buttons`, `03-shop-pro-all-buttons`, `04-settings-all-buttons` | **4 / 4 SUCCESS** (`436.2s`, `failures="0"`) |
| 13-Language KVM Emulator Capture | `en, es, pt-BR, fr, de, it, ja, ko, zh-CN, hi, id, tr, ar` (`01_home` + `02_settings`) | **26 / 26 Captured** |
| Logcat Crash & ANR Gate (`logcat.txt`) | `FATAL EXCEPTION`, `Process: io.appfactory.kerfcraft`, `ANR` across full E2E + 13 locales | **PASS** (0 crashes) |
| `python scripts/validate_i18n.py kerf-craft` | Key parity, format specifiers, RTL manifest, residual English check across all 13 `strings.xml` | **PASS** |

---

## 2. Complete Button & Feature Verification (`maestro-artifacts/buttons/`)

All 47 interactive screenshots in `maestro-artifacts/buttons/` and `buttons_contact_sheet.png` were generated against the real compiled `io.appfactory.kerfcraft` APK on KVM API 33 and visually inspected.

### A. Cut-Map & Blueprint Canvas (`.maestro/01-cutmap-all-buttons.yaml`)

| # | Screenshot | Button / Control Exercised | Verified Functional & Visual Outcome |
|---|---|---|---|
| 01 | `01_cutmap_initial.png` | Cold launch (`clearState: true`) | Top bar, onboarding banner, seeded projects (`Baltic Birch Bookshelf` flush-left), KPIs (`2`, `48.2%`, `51.8%`, `1/8"`), blueprint canvas |
| 02 | `02_cutmap_onboarding_dismissed.png` | `dismiss_onboarding_button` | Welcome card dismissed cleanly and Room `Cut Parts (10 pcs)` revealed higher above fold |
| 03 | `03_cutmap_zoom_in.png` | `canvas_zoom_in` (×2), `canvas_zoom_out` (×1) | Blueprint zoom readout updated accurately (`125%`) and geometry scaled cleanly |
| 04 | `04_cutmap_zoom_reset.png` | `canvas_zoom_reset` | Zoom reset to `100%` and centered |
| 05 | `05_cutmap_part_inspected.png` | Canvas part tap (`cutmap_canvas_viewport`) | Tapped `Side Panel`; opened `selected_part_inspector` banner showing `Side Panel (#2)` + `72" × 12"` |
| 06 | `06_cutmap_preset_baltic_5x5.png` | `preset_baltic_5x5` | Switched stock sheet to `5×5 ft Baltic Birch (18mm)`, recomputed layout (`60" × 60"`), updated KPIs (`2`, `37.6%`, `62.4%`) |
| 07 | `07_cutmap_sheet_tab_2.png` | `sheet_tab_2` | Switched active canvas to `Sheet #2 · 5×5 ft Baltic Birch (18mm)` (`Top / Bottom`, `Fixed Shelf`, `Toe Kick`) |
| 08 | `08_cutmap_switch_project.png` | `Shop Wall Cabinet` project chip | Loaded `Shop Wall Cabinet` parts list (`Cabinet Side ×2`, etc.) and recomputed `1 sheet · 81.7% yield` |
| 09 | `09_cutmap_new_project_empty.png` | `new_project_chip` → `NewProjectDialog` | Created `QA Pantry` with `2440×1220` preset; empty state CTA rendered; snackbar `Created project 'QA Pantry'` |
| 10 | `10_cutmap_part_added.png` | `empty_add_part_button` → `PartEditorDialog` | Created `Drawer Front` (`24 3/8"`, `12"`, qty `2`, `Along Length`, `T+B+L` banding); canvas & `Cut Parts (2 pcs)` updated |
| 11 | `11_cutmap_part_edited.png` | `edit_part_<id>` → `PartEditorDialog` | Updated label to `Drawer Front Pro`; list row reflected update (`Drawer Front Pro ×2`) |
| 12 | `12_cutmap_export_txt.png` | `export_txt_button` | Generated `.txt` file, triggered Android Sharesheet, showed `Exported qa_pantry_cutlist.txt` |
| 13 | `13_cutmap_export_csv.png` | `export_csv_button` | Generated `.csv` file, triggered Sharesheet, showed `Exported qa_pantry_cutlist.csv` |
| 14 | `14_cutmap_export_pdf_locked.png` | `export_pdf_button` (Free tier) | Enforced Free-tier gate with localized snackbar `Blueprint PDF export requires Pro Workshop` |
| 15 | `15_cutmap_export_png_locked.png` | `export_png_button` (Free tier) | Enforced Free-tier gate with localized snackbar `High-res PNG export requires Pro Workshop` |
| 16 | `16_cutmap_part_deleted.png` | `delete_part_<id>` | Deleted `Drawer Front Pro`; `Cut Parts (0 pcs)` and empty-state blueprint restored |

### B. Lumber & Fraction Calculator (`.maestro/02-lumber-all-buttons.yaml`)

| # | Screenshot | Button / Control Exercised | Verified Functional & Visual Outcome |
|---|---|---|---|
| 17 | `17_lumber_initial.png` | `nav_lumber` | Board-Foot Calculator card (`White Oak`, `Black Walnut`, `Hard Maple`), quarter chips, live preview & seeded tally (`25.30 BF / $210.68`) |
| 18 | `18_lumber_bf_added.png` | Species `Black Walnut`, `8/4`, inputs + `bf_add_tally_button` | Computed `24.00 BF net · 27.60 BF (+15% waste)` cleanly across 2 lines, updated totals (`52.90 BF / $583.28`), added `QA Walnut Slab` row |
| 19 | `19_lumber_bf_deleted.png` | `delete_lumber_<id>` | Deleted `QA Walnut Slab`; totals reverted accurately to `25.30 BF / $210.68` |
| 20 | `20_lumber_fractions.png` | `lumber_subtab_fractions` | Rendered `1/16" Fraction ↔ Metric mm` card, ruler gauge, and quick-fraction chips |
| 21 | `21_lumber_fraction_chip.png` | `fraction_quick_3_4` chip | Updated input to `3/4"`, readout to `Snap 1/16": 3/4"` (`0.750" · 19 mm`) & ruler needle |
| 22 | `22_lumber_fraction_mm.png` | `fraction_mode_mm` + `619` input | Converted `619 mm` back to `Snap 1/16": 24 3/8"` (`24.375" · 619.1 mm`) |

### C. Shop Pro Workshop, Subscription & Pro Exports (`.maestro/03-shop-pro-all-buttons.yaml`)

| # | Screenshot | Button / Control Exercised | Verified Functional & Visual Outcome |
|---|---|---|---|
| 23 | `23_shop_free_gate.png` | `nav_shop` | Free tier shows Pro Workshop upsell card & read-only `0 / 16` cut-sequence preview |
| 24 | `24_shop_offcuts_locked.png` | `shop_subtab_offcuts` (Free tier) | Cost estimator & offcut toggles safely locked behind Pro upsell banner |
| 25 | `25_subscription_from_advisor.png` | `shop_subtab_advisor` → `advisor_unlock_button` | Navigated to `KerfCraft Plans` subscription comparison screen |
| 26 | `26_subscription_lifetime_selected.png` | `plan_option_lifetime` | Selected `Lifetime` plan card ($39.99 once) with highlighted accent border |
| 27 | `27_subscription_terms_closed.png` | `sub_terms_button` → `legal_dialog_close_button` | Opened Terms of Service dialog & dismissed cleanly back to Plans |
| 28 | `28_subscription_pro_activated.png` | `subscribe_cta_button` | Activated Pro Workshop; top badge `PRO`, hero switched to `Pro Workshop Active`, `Return to Free Plan` shown |
| 29 | `29_shop_cut_step_checked.png` | `cut_step_S1-C1` row tap | Tapped row card; checked step `S1 #1`, applied strikethrough, incremented progress to `1 / 16` |
| 30 | `30_shop_offcuts_enabled.png` | `shop_subtab_offcuts` + `use_offcuts_first_switch` | Unlocked cost breakdown (`$226.65`), switched offcut-first packing ON |
| 31 | `31_shop_offcut_added.png` | `add_offcut_button` → `AddOffcutDialog` (`QA Maple Scrap`) | Added offcut; offcut inventory & cut-plan cost recalculated dynamically (`$152.65` savings) |
| 32 | `32_shop_offcut_deleted.png` | `delete_offcut_<id>` | Deleted `QA Maple Scrap`; cost returned accurately to `$226.65` |
| 33 | `33_shop_drop_banked.png` | `bank_drop_button` | Banked reusable drop (`Baltic Birch #1 Drop`) into inventory; showed snackbar `Banked drop panel to Shop Offcuts` |
| 34 | `34_shop_ai_advisor.png` | `shop_subtab_advisor` → `run_ai_advisor_button` | Executed offline Smart Heuristic Engine (`60.0% waste — 4 actionable savings`); cards rendered cleanly (`Save 3 sheet(s)`) |
| 35 | `35_cutmap_export_pdf_pro.png` | `nav_cutmap` → `export_pdf_button` (Pro) | Generated multi-page vector PDF (`baltic_birch_bookshelf_blueprint.pdf`), opened Sharesheet & confirmed via snackbar |
| 36 | `36_cutmap_export_png_pro.png` | `export_png_button` (Pro) | Generated 1600×1080 sheet PNG (`baltic_birch_bookshelf_sheet1.png`), opened Sharesheet & confirmed via snackbar |

### D. Settings, Theme, Language & Developer Preview (`.maestro/04-settings-all-buttons.yaml`)

| # | Screenshot | Button / Control Exercised | Verified Functional & Visual Outcome |
|---|---|---|---|
| 37 | `37_settings_top.png` | `nav_settings` | Rendered Offline Workshop Storage (`FOSS`), Subscription card (`FREE`), Units/Kerf/Trim |
| 38 | `38_settings_offline_backup.png` | `offline_export_backup_button` | Generated portable JSON backup & displayed snackbar `Exported local backup (2 projects)` |
| 39 | `39_settings_units_kerf_trim_grain.png` | `unit_chip_metric`, `kerf_preset_1`, `trim_preset_1`, `settings_grain_length` | Switched units to Metric (`2.4 mm`, `6.4 mm`, `Along Length`) live |
| 40 | `40_settings_dark_theme.png` | `theme_chip_dark` | Applied Shou-Sugi-Ban Dark Material 3 theme live |
| 41 | `41_settings_light_theme.png` | `theme_chip_light` | Restored Birch Light Material 3 theme live |
| 42 | `42_settings_language_dialog.png` | `language_picker_row` | Opened `Choose App Language` dialog displaying all 13 native script names cleanly |
| 43 | `43_settings_clear_cache.png` | `clear_cache_row` → `clear_cache_confirm_button` | Cleared export cache & displayed snackbar `Cleared 1 cached export file(s)` |
| 44 | `44_settings_privacy_dialog.png` | `privacy_policy_row` | Opened Privacy Policy dialog with Northfield Software Ltd link & offline FOSS disclosures |
| 45 | `45_settings_licenses_dialog.png` | `open_source_licenses_row` | Opened Open-Source Licenses dialog listing Apache-2.0 / SIL OFL / Kotlin / Jetpack Compose credits |
| 46 | `46_settings_dev_pro_on.png` | `developer_tools_toggle` → `tier_pro_switch` ON | Toggled Pro Preview ON (`PRO` badge visible, snackbar `KerfCraft Pro Workshop active`) |
| 47 | `47_settings_dev_free_restored.png` | `tier_pro_switch` OFF | Restored Free plan (`PRO` badge removed, snackbar `Switched to Free plan`) |

---

## 3. All 13 Locales Visual Verification (`maestro-artifacts/i18n/`)

Every one of the 13 target locales was applied via real Android 13 per-app locale API (`cmd locale set-app-locales io.appfactory.kerfcraft --locales "<tag>"`), cold-restarted, captured on Cut-Map Home & Settings (`26` PNGs), and visually inspected alongside `i18n_contact_sheet.png`.

| Locale | Language | Screenshots Inspected | Key Coverage & Visual / Layout / RTL Verdict |
|---|---|---|---|
| `en` | English | `en_01_home.png`, `en_02_settings.png` | **PASS** — Clean birch/blueprint contrast, flush-left project chips, sharp bottom nav & inset spacing |
| `es` | Español | `es_01_home.png`, `es_02_settings.png` | **PASS** — Zero truncation (`Exportar Copia` / `Importar`, `Gestionar Plan y Comparar`), full Spanish UI |
| `pt-BR` | Português (Brasil) | `pt-BR_01_home.png`, `pt-BR_02_settings.png` | **PASS** — Natural Brazilian Portuguese (`Chapas`, `Aprov.`, `Exportar Backup`, `Trava de Veio Padrão`), zero overflow |
| `fr` | Français | `fr_01_home.png`, `fr_02_settings.png` | **PASS** — Clean French copy (`Calepinage`, `Atelier`, `Exporter` / `Importer`), zero clipping |
| `de` | Deutsch | `de_01_home.png`, `de_02_settings.png` | **PASS** — After fixing `Backup Exportier...` → `Exportieren` + `maxLines = 2`, both backup buttons fit comfortably; KPI tiles (`Platten`, `Ausbeute`, `Verschnitt`) & labels render cleanly |
| `it` | Italiano | `it_01_home.png`, `it_02_settings.png` | **PASS** — Crisp Italian UI (`Taglio`, `Bottega`, `Esporta Backup` / `Importa`), zero clipping |
| `ja` | 日本語 | `ja_01_home.png`, `ja_02_settings.png` | **PASS** — CJK glyphs crisp (`木取り図`, `歩留まり`, `鋸刃カーフ`), clean line heights and zero overlap |
| `ko` | 한국어 | `ko_01_home.png`, `ko_02_settings.png` | **PASS** — Hangul sharp (`재단도`, `목재`, `작업실`, `톱날 커프`), well-balanced chip/button spacing |
| `zh-CN` | 简体中文 | `zh-CN_01_home.png`, `zh-CN_02_settings.png` | **PASS** — Simplified Chinese (`锯艺排料`, `排料图`, `工坊`, `导出备份`) legible with generous breathing room |
| `hi` | हिन्दी | `hi_01_home.png`, `hi_02_settings.png` | **PASS** — Devanagari matras (`कट-मैप`, `केर्फ़क्राफ़्ट`, `बैकअप एक्सपोर्ट`) render without vertical clipping |
| `id` | Bahasa Indonesia | `id_01_home.png`, `id_02_settings.png` | **PASS** — Resolved residual English keys in `values-in`; full Indonesian UI (`Peta Potong`, `Kayu`, `Bengkel`) with zero truncation |
| `tr` | Türkçe | `tr_01_home.png`, `tr_02_settings.png` | **PASS** — Turkish diacritics (`Çevrimdışı`, `Yedek Dışa Aktar`, `Ölçü Birimleri`) intact, clean spacing |
| `ar` | العربية (RTL) | `ar_01_home.png`, `ar_02_settings.png` | **PASS** — Full RTL mirroring across top banner close button, KPI tiles, canvas zoom/header, bottom nav, and settings; BiDi LRI/PDI + `TextDirection.Ltr` fix ensures `1/8"`, `96" × 48"`, `(1/16")`, and chip fractions read left-to-right accurately |

---

## 4. Defects Found & Fixed During Audit

1. **Broken whole-row click interaction on Pro Cut-Steps (`ShopProScreen.kt`)**:
   - *Symptom*: Only tapping inside the small `Checkbox` toggled a cut step; tapping anywhere else on the step card row did nothing.
   - *Fix*: Converted `CutStepCheckRow`'s `Surface` to clickable (`onClick = onToggle`) with `Checkbox(checked = checked, onCheckedChange = null)`.
2. **Hardcoded English cut-step descriptions in Shop sequence (`CutModels.kt`, `GuillotineCutOptimizer.kt`, `ShopProScreen.kt`, all 13 `strings.xml`)**:
   - *Symptom*: Cut sequence rows emitted hardcoded English strings (`Rip strip for ...`, `Crosscut bay for ...`).
   - *Fix*: Added `enum class CutStepKind` + `partLabel` to `CutStep`, mapped via `@StringRes` helpers (`cut_desc_*`), and translated across all 13 `strings.xml` files.
3. **Residual English strings in Indonesian (`values-in/strings.xml`)**:
   - *Symptom*: `label_edge_banding`, `shop_cost_banding`, `cd_edit_part`, and wood species names contained English text.
   - *Fix*: Translated into natural Indonesian and verified zero errors via `validate_i18n.py kerf-craft`.
4. **Cut-Map canvas vertical scroll trap (`CutMapCanvas.kt`)**:
   - *Symptom*: Single-finger vertical drag at 100% zoom consumed touch events in the pan detector instead of letting users scroll `LazyColumn` down to parts and exports.
   - *Fix*: Updated `detectBlueprintTransform` so single-finger drags at `1.0x` zoom pass scroll gestures through to the parent list while keeping two-finger pinch and zoomed panning intact.
5. **German Settings button ellipsis (`de_02_settings.png` / `values-de/strings.xml` / `SettingsScreen.kt`)**:
   - *Symptom*: `"Backup Exportieren"` truncated to `"Backup Exportier..."` next to `"Importieren"`.
   - *Fix*: Shortened German `settings_export_backup` to `"Exportieren"` (matching `"Importieren"`) and expanded backup buttons to `maxLines = 2`.
6. **Arabic RTL BiDi quote/dimension reversal (`ar_01_home.png`, `ar_02_settings.png`, `Type.kt`, `SettingsScreen.kt`, `values-ar/strings.xml`)**:
   - *Symptom*: Imperial inch dimensions rendered as `"1/8`, `"48 × "96`, and `إمبراطوري ("1/16)` inside Arabic RTL layout because neutral `"` and weak numeric tokens resolved RTL.
   - *Fix*: Added `textDirection = TextDirection.Ltr` to `MonoDimensionStyle` & `MonoMetricStyle`, applied `MonoDimensionStyle` to kerf/trim preset chips, and wrapped embedded imperial strings in `values-ar/strings.xml` with Unicode LRI/PDI isolates (`&#x2066;...&#x2069;`).
7. **Lumber BF preview clipping & Advisor singular/plural grammar (`LumberScreen.kt`, `HeuristicShopAdvisor.kt`, `ShopProScreen.kt`)**:
   - *Symptom*: `24.00 BF net · 27.60 BF (+15% w...` clipped beside `+ Add`, and thin-kerf advisor badge showed `Save 3 sheet`.
   - *Fix*: Changed Lumber preview footer to `maxLines = 2`, advisor titles to `maxLines = 2` with `spacedBy(8.dp)`, and `HeuristicShopAdvisor` to `"Save $n sheet(s)"`.
8. **Project selector `LazyRow` cold-launch scroll jump (`CutMapScreen.kt`)**:
   - *Symptom*: On initial seed before Room projects populated, `new_project_chip` anchored scroll to the right end of `LazyRow`.
   - *Fix*: Anchored `rememberLazyListState().scrollToItem(0)` on initial seeded load so `Baltic Birch Bookshelf` starts flush-start across all 13 locales.
9. **Robolectric test stability & E2E coverage gaps (`AppRootUiTest.kt`, `AuthSubscriptionAndBackupTest.kt`, `LocalizationTest.kt`, `WorkshopDialogs.kt`, `AccountDialogs.kt`, `LegalPoliciesDialog.kt`, `LanguagePickerDialog.kt`)**:
   - Fixed `UncaughtExceptionsBeforeTest` caused by Room closing before `ViewModelStore.clear()` and `dataStoreScope` draining; added `testTagsAsResourceId = true` on separate `AlertDialog` window roots; added unit tests for cut-step toggling, part CRUD, and localized `cut_desc_rip_strip` across all 12 non-English locales.
