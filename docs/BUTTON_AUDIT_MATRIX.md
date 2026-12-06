# KerfCraft — Complete Button, Feature & Screen Audit Matrix

**App**: KerfCraft (`io.appfactory.kerfcraft` FOSS / `com.kerfcraft` Play)  
**Branch**: `feat/deep-qa-button-i18n-audit`  
**Audit Scope**: Every screen, navigation tab, dialog, chip, toggle, canvas control, export action, and native Android feature.

---

## 1. Global App Shell (`AppRoot.kt`)

| Control / Element | `testTag` / Identifier | Expected Real Function | Code Status |
|---|---|---|---|
| Top App Bar + PRO Badge | `KerfCraftTopBar` | Displays `KerfCraft` title and `PRO` badge when `tier == AppTier.PRO` | ✅ Real & Verified |
| Cut-Map Tab | `nav_cutmap` | Switches active route to `CutMapScreen` | ✅ Real & Verified |
| Lumber Tab | `nav_lumber` | Switches active route to `LumberScreen` | ✅ Real & Verified |
| Shop Tab | `nav_shop` | Switches active route to `ShopProScreen` | ✅ Real & Verified |
| Settings Tab | `nav_settings` | Switches active route to `SettingsScreen` | ✅ Real & Verified |

---

## 2. Cut-Map Screen (`CutMapScreen.kt` + `CutMapCanvas.kt`)

| Control / Element | `testTag` / Identifier | Expected Real Function | Code Status |
|---|---|---|---|
| Onboarding Dismiss Button | `dismiss_onboarding_button` | Dismisses welcome banner & persists `onboardingDismissed = true` in DataStore | ✅ Real & Verified |
| Project Selector Chips | `project_chip_<id>` | Switches active project in DataStore, loads Room parts, re-runs optimizer & updates Glance widget | ✅ Real & Verified |
| New Project Chip | `new_project_chip` | Opens `NewProjectDialog` | ✅ Real & Verified |
| Stock Sheet Preset Chips | `preset_ply_4x8`, `preset_baltic_5x5`, `preset_metric_2440`, `preset_mdf_4x8`, `preset_melamine_4x8` | Updates active project stock dimensions, material name, and sheet cost, and re-optimizes layout | ✅ Real & Verified |
| Sheet Pagination Chips | `sheet_tab_1`, `sheet_tab_2`, ... | Switches rendered blueprint sheet when layout spans multiple sheets | ✅ Real & Verified |
| Canvas Zoom Out | `canvas_zoom_out` | Decreases blueprint zoom (`0.8x..3.5x`) and updates zoom percentage readout | ✅ Real & Verified |
| Canvas Zoom In | `canvas_zoom_in` | Increases blueprint zoom (`0.8x..3.5x`) and updates zoom percentage readout | ✅ Real & Verified |
| Canvas Zoom Reset | `canvas_zoom_reset` | Resets zoom to `100%` and pan offset to `(0, 0)` | ✅ Real & Verified |
| Blueprint Viewport Tap & Transform | `cutmap_canvas_viewport` | Pinch/pan gestures transform canvas; tapping a placed part highlights it & opens `selected_part_inspector` | ✅ Real & Verified |
| Export TXT Chip | `export_txt_button` | Writes `_cutlist.txt` to app exports dir, opens Android Sharesheet, shows confirmation snackbar | ✅ Real & Verified |
| Export CSV Chip | `export_csv_button` | Writes `_cutlist.csv` to app exports dir, opens Android Sharesheet, shows confirmation snackbar | ✅ Real & Verified |
| Export PDF Chip | `export_pdf_button` | Free: shows Pro prompt snackbar. Pro: generates multi-page `PdfDocument`, opens Sharesheet, shows snackbar | ✅ Real & Verified |
| Export PNG Chip | `export_png_button` | Free: shows Pro prompt snackbar. Pro: renders 1600×1080 PNG blueprint, opens Sharesheet, shows snackbar | ✅ Real & Verified |
| Empty State Add Part Button | `empty_add_part_button` | Opens `PartEditorDialog` when active project has 0 parts | ✅ Real & Verified (`testTag` added) |
| Add Part Button | `add_part_button` | Opens `PartEditorDialog` for creating a new part | ✅ Real & Verified |
| Edit Part IconButton | `edit_part_<id>` | Opens `PartEditorDialog` pre-populated with existing part dimensions/grain/edge-banding | ✅ Real & Verified (`testTag` added) |
| Delete Part IconButton | `delete_part_<id>` | Deletes part from Room DB and re-optimizes cut map | ✅ Real & Verified (`testTag` added) |

---

## 3. Workshop Dialogs (`WorkshopDialogs.kt`)

| Control / Element | `testTag` / Identifier | Expected Real Function | Code Status |
|---|---|---|---|
| Part Editor Inputs | `part_label_input`, `part_length_input`, `part_width_input`, `part_qty_input` | Captures part name, fractional/metric dimensions, and quantity (1–99) | ✅ Real & Verified |
| Part Grain Lock Chips | `part_grain_none`, `part_grain_length`, `part_grain_width` | Sets part grain constraint for optimizer rotation rules | ✅ Real & Verified (`testTag` added) |
| Part Edge Banding Chips | `part_edge_top`, `part_edge_bottom`, `part_edge_left`, `part_edge_right` | Toggles edge banding sides for linear length & cost calculation | ✅ Real & Verified (`testTag` added) |
| Part Save / Cancel | `part_save_button`, `part_cancel_button` | Validates positive dimensions & qty; saves to Room DB or dismisses | ✅ Real & Verified (`part_cancel_button` tag added) |
| New Project Dialog | `new_project_name_input`, `new_project_preset_<id>`, `new_project_confirm_button`, `new_project_cancel_button` | Creates new Room project with chosen preset, switches active project, updates widget | ✅ Real & Verified (`preset`/`cancel` tags added) |
| Add Offcut Dialog | `offcut_label_input`, `offcut_length_input`, `offcut_width_input`, `offcut_save_button`, `offcut_cancel_button` | Validates dimensions and inserts shop scrap into Room DB | ✅ Real & Verified (`testTag`s added) |

---

## 4. Lumber & Fraction Converter Screen (`LumberScreen.kt`)

| Control / Element | `testTag` / Identifier | Expected Real Function | Code Status |
|---|---|---|---|
| Sub-Tab Switch | `lumber_subtab_board_foot`, `lumber_subtab_fractions` | Switches between Board-Foot Calculator & 1/16" ↔ mm Converter | ✅ Real & Verified |
| Species Chips | `species_chip_white_oak`, `species_chip_black_walnut`, etc. | Selects species density & updates default `$/BF` price | ✅ Real & Verified (`testTag`s added) |
| Quarter Thickness Chips | `quarter_chip_4`, `quarter_chip_5`, `quarter_chip_6`, `quarter_chip_8`, `quarter_chip_12` | Sets nominal thickness (`4/4`..`12/4`) and recalculates live BF preview | ✅ Real & Verified |
| Calculator Inputs | `bf_label_input`, `bf_width_input`, `bf_length_input`, `bf_qty_input`, `bf_price_input` | Computes live net/gross BF and cost preview | ✅ Real & Verified (`bf_qty_input`, `bf_price_input` tags added) |
| Add to Tally Button | `bf_add_tally_button` | Validates inputs, inserts `LumberLineItem` into Room DB, updates totals banner & shows snackbar | ✅ Real & Verified |
| Delete Tally Row | `delete_lumber_<id>` | Deletes lumber item from Room DB and updates totals banner | ✅ Real & Verified (`testTag` added) |
| Fraction Mode Chips | `fraction_mode_inches`, `fraction_mode_mm` | Toggles parser between fractional inches and millimeters | ✅ Real & Verified (`testTag`s added) |
| Fraction Input & Quick Chips | `fraction_input`, `fraction_quick_1_8` .. `fraction_quick_7_8` | Snaps input to nearest 1/16", updates decimal/mm readout and visual ruler gauge | ✅ Real & Verified (`testTag`s added) |

---

## 5. Shop Pro Screen (`ShopProScreen.kt`)

| Control / Element | `testTag` / Identifier | Expected Real Function | Code Status |
|---|---|---|---|
| Pro Upsell Banner CTA | `unlock_pro_preview_button` | Opens `SubscriptionScreen` when on Free plan | ✅ Real & Verified |
| Shop Sub-Tabs | `shop_subtab_sequence`, `shop_subtab_offcuts`, `shop_subtab_advisor` | Switches between Cut Steps, Offcuts & Cost, and AI Advisor | ✅ Real & Verified |
| Cut Step Row & Checkbox | `cut_step_<step.id>` | Tapping anywhere on row or checkbox toggles cut step completion, updates `done / total` progress bar, and applies strikethrough | 🔧 **Fixed**: Made full `Surface` clickable (`Checkbox.onCheckedChange = null`) so row taps always toggle! Also localized `CutStepKind` descriptions across 13 locales |
| Use Offcuts First Switch | `use_offcuts_first_switch` | (Pro) Persists `useOffcutsFirst` in DataStore and re-packs parts onto saved scraps first | ✅ Real & Verified |
| Add Shop Scrap Button | `add_offcut_button` | (Pro) Opens `AddOffcutDialog` | ✅ Real & Verified |
| Bank Reusable Drop Button | `bank_drop_button` | (Pro) Saves top reusable offcut rectangle from current sheet into Shop Offcuts Room DB | ✅ Real & Verified (`testTag` added) |
| Delete Offcut Button | `delete_offcut_<id>` | (Pro) Removes offcut from Room DB | ✅ Real & Verified (`testTag` added) |
| Run AI Advisor Button | `run_ai_advisor_button` | (Pro) Executes `PlatformAiAdvisorRepository.analyzeCutPlan` (Offline Heuristic in FOSS / Gemini+Fallback in Play) and displays `advisor_rec_card` items | ✅ Real & Verified |
| Advisor Unlock Button | `advisor_unlock_button` | (Free) Opens `SubscriptionScreen` | ✅ Real & Verified (`testTag` added) |

---

## 6. Settings, Subscription & Auth Screens (`SettingsScreen.kt`, `SubscriptionScreen.kt`, `AuthScreen.kt`, Dialogs)

| Control / Element | `testTag` / Identifier | Expected Real Function | Code Status |
|---|---|---|---|
| Offline Export / Import Buttons (FOSS) | `offline_export_backup_button`, `offline_import_backup_button` | Exports JSON backup / opens system file picker for restore | ✅ Real & Verified (`testTag`s added) |
| Cloud Account / Auth CTA (Play) | `open_auth_button`, `sync_now_button`, `restore_cloud_button`, `logout_button`, `delete_account_button` | Opens `AuthScreen`, syncs/restores Firestore, signs out, or runs 2-step + re-auth account deletion | ✅ Real & Verified |
| Manage Plan CTA | `open_subscription_button` | Opens `SubscriptionScreen` | ✅ Real & Verified |
| Unit System Chips | `unit_chip_imperial`, `unit_chip_metric` | Persists `UnitSystem` in DataStore and updates all dimensions live | ✅ Real & Verified |
| Saw Kerf Preset Chips | `kerf_preset_0` .. `kerf_preset_3` | Updates `defaultKerfMm` & active project kerf, re-optimizes & updates widget | ✅ Real & Verified |
| Edge Trim Preset Chips | `trim_preset_0` .. `trim_preset_2` | Updates `defaultEdgeTrimMm` & active project trim, re-optimizes & updates widget | ✅ Real & Verified |
| Default Grain Chips | `settings_grain_none`, `settings_grain_length`, `settings_grain_width` | Persists default grain direction for new parts | ✅ Real & Verified (`testTag`s added) |
| Theme Mode Chips | `theme_chip_system`, `theme_chip_light`, `theme_chip_dark` | Switches Material 3 theme live & persists in DataStore | ✅ Real & Verified |
| Dynamic Color & Haptics Switches | `dynamic_color_switch`, `haptics_switch` | Toggles Material You dynamic colors and workshop haptic feedback | ✅ Real & Verified |
| App Language Card & Picker | `settings_language_card`, `language_picker_dialog`, `locale_option_<tag>`, `language_picker_cancel_button` | Opens 13-language picker and applies per-app locale via `LocaleManager` (API 33+) / config wrapper | ✅ Real & Verified (`testTag`s added) |
| Data & Privacy Rows | `export_json_backup_row`, `import_json_backup_row`, `clear_cache_row`, `privacy_policy_row`, `terms_service_row` | Exports/imports JSON, confirms & clears export cache files, opens Privacy Policy & Terms dialogs | ✅ Real & Verified |
| About & Growth Rows | `rate_app_row`, `share_app_row`, `feedback_row`, `licenses_row` | Opens repo/Play link, Sharesheet, issue tracker, or Open-Source Licenses dialog | ✅ Real & Verified |
| Developer Preview Controls (Debug) | `developer_tools_toggle`, `tier_pro_switch` | Expands section and switches `AppTier.FREE` ↔ `AppTier.PRO` via DataStore | ✅ Real & Verified |
| Subscription Screen Controls | `subscription_back_button`, `plan_card_monthly`, `plan_card_yearly`, `plan_card_lifetime`, `subscription_upgrade_button`, `subscription_downgrade_button`, `sub_terms_button`, `sub_privacy_button` | Selects billing cycle, switches tier, opens legal dialogs, or navigates back | ✅ Real & Verified |

---

## 7. Native Android Superpowers

| Feature | Component | Expected Real Function | Code Status |
|---|---|---|---|
| Glance Home Widget | `ActiveCutListWidget` | Displays active project sheets, waste %, part count, and quick-launches Cut-Map or Board-Foot Calc | ✅ Real & Verified |
| App Shortcuts | `shortcuts.xml` (`ACTION_NEW_PROJECT`, `ACTION_BOARD_FOOT`, `ACTION_FRACTION_CONVERTER`) | Deep-links into New Project dialog, Board-Foot tab, or Fraction Converter tab | ✅ Real & Verified |
| Per-App Language (`localeConfig`) | `locales_config.xml` + `AppLocaleManager` | Supports all 13 locales via Android 13+ system settings & in-app picker | ✅ Real & Verified |
