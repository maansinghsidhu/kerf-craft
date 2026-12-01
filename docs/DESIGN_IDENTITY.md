# Design Identity — KerfCraft (`io.appfactory.kerfcraft`)

## 1. Archetype & Brand Mood
- **Archetype**: **Japanese Joinery & Blueprint Workshop** (warm *Editorial Ink* tactile workshop notebook paired with crisp *Swiss Utility* blueprint geometry).
- **Brand Mood**: Calm, disciplined, precision woodshop instrument. Feels like laying a fresh sheet of Baltic birch next to a sharp carpenter's pencil and an architectural cut blueprint — zero generic SaaS gradients, zero neon purple clutter.

## 2. Color System (`ui/theme/Color.kt`)
Material You dynamic color is supported as an **optional toggle** in Settings (default `OFF`) so KerfCraft's signature birch-and-blueprint workshop identity is unmistakable on first launch.

### Light Palette — Birch-Ply Workshop
| Token | Hex | Usage |
|---|---|---|
| `background` / `surface` | `#F7F2E8` | Warm Baltic birch-ply cream canvas |
| `surfaceContainerLow` | `#EFE8DA` | Recessed blueprint trays & secondary cards |
| `surfaceContainer` | `#EAE1D0` | Navigation bar & elevated card containers |
| `surfaceContainerHigh` | `#E2D6C0` | Input wells, chip containers, sheet headers |
| `onSurface` | `#1C1915` | Deep charcoal ink (contrast > 13:1 on `#F7F2E8`) |
| `onSurfaceVariant` | `#575046` | Technical labels, secondary metadata (> 6.5:1) |
| `primary` | `#D94826` | Carpenter-pencil vermilion — primary CTAs, saw kerf lines |
| `onPrimary` | `#FFFFFF` | High-contrast label on vermilion |
| `primaryContainer` | `#FDE3DC` | Subtle vermilion tint for active pills & highlights |
| `onPrimaryContainer` | `#5E1707` | Deep ink on vermilion container |
| `secondary` | `#1D4ED8` | Blueprint Prussian blue — dimensions, grain arrows, sheet frames |
| `onSecondary` | `#FFFFFF` | Crisp white on Prussian blue |
| `secondaryContainer` | `#DBEAFE` | Blueprint callout badges & selected part tint |
| `onSecondaryContainer` | `#102A6B` | Deep navy ink on blueprint container |
| `tertiary` | `#2E7D32` | Workshop cedar green — high yield (>= 80%) & reusable offcuts |
| `onTertiary` | `#FFFFFF` | White on cedar green |
| `tertiaryContainer` | `#DCFCE7` | Offcut badge & completed cut-step fill |
| `onTertiaryContainer` | `#14532D` | Deep forest ink |
| `outline` | `#B8AC99` | Crisp 1dp hairline dividers & blueprint grid lines |

### Dark Palette — Charred Shou-Sugi-Ban Studio
| Token | Hex | Usage |
|---|---|---|
| `background` / `surface` | `#161412` | Charred cedar Shou-Sugi-Ban dark surface |
| `surfaceContainerLow` | `#1F1C19` | Recessed panels & blueprint canvas backing |
| `surfaceContainer` | `#27231F` | Bottom bar & card elevation |
| `surfaceContainerHigh` | `#322D28` | Chips, dialogs, interactive controls |
| `onSurface` | `#F4EFE6` | Warm birch chalk ink (> 14:1 contrast) |
| `onSurfaceVariant` | `#BEB4A4` | Secondary technical captions (> 8:1) |
| `primary` | `#F26D4B` | Luminous vermilion-coral for dark workshop legibility |
| `onPrimary` | `#2E0A02` | Deep espresso ink on primary |
| `primaryContainer` | `#5E1D0E` | Active pill fill |
| `onPrimaryContainer` | `#FFDAD0` | Warm highlight ink |
| `secondary` | `#60A5FA` | Luminous blueprint cyan-blue for dark mode vectors |
| `onSecondary` | `#0B2249` | Deep navy ink |
| `secondaryContainer` | `#1B355F` | Blueprint badge container |
| `onSecondaryContainer` | `#DBEAFE` | Crisp pale blue ink |
| `tertiary` | `#66BB6A` | Cedar emerald for yield & offcut indicators |
| `onTertiary` | `#072B0C` | Deep green ink |
| `tertiaryContainer` | `#163B1B` | Completed step fill |
| `onTertiaryContainer` | `#C8F5CC` | Pale sage ink |
| `outline` | `#4C453D` | Subtle workshop hairline border |

## 3. Typography Pairing (`ui/theme/Type.kt`)
All fonts are bundled locally in `app/src/main/res/font/` under SIL OFL (100% FOSS-safe, zero runtime network downloads):
- **Display & Section Headings**: `Space Grotesk` (Regular, Medium, Bold) — geometric architectural character.
- **Body & Controls**: `Plus Jakarta Sans` (Regular, Medium, SemiBold, Bold) — crisp legibility at 100%–150% font scale.
- **Technical Numerals & Dimensions**: `JetBrains Mono` (Regular, Medium) with `fontFeatureSettings = "tnum"` for fractional inches (`24 3/8"`), millimeter dimensions (`610 mm`), kerf widths, yield percentages, board-feet, and currency totals.

## 4. Signature Interactive Control & Haptics
- **Interactive 2D Sheet Cut-Map Blueprint Canvas** (`ui/components/CutMapCanvas.kt`):
  - Multi-touch pan & pinch-to-zoom plus tactile `+` / `-` / `Fit` toolbar buttons.
  - Renders true-to-scale sheet border, edge-trim margin, bright carpenter-vermilion saw kerf gaps, color-coded cut parts with fractional/mm dimensions, directional wood-grain vectors on grain-locked pieces, and dashed emerald reusable offcut regions.
  - Tapping a placed part selects it with `HapticFeedbackType.TextHandleMove` and displays an inline inspector strip (dimensions, grain lock, edge banding, coordinates, and cut order).
  - Step-by-step cut sequence check-offs trigger `HapticFeedbackType.LongPress` tactile confirmation.

## 5. Native Android Superpowers
1. **Jetpack Glance Home Screen Widget** (`ActiveCutListWidget`): Responsive widget displaying the active project title, sheet count, yield/waste percentage, and 1-tap deep links to the 2D Cut-Map and Board-Foot Calculator.
2. **App Shortcuts** (`res/xml/shortcuts.xml`): Static launcher shortcuts for **New Cut Project**, **Board-Foot Calc**, and **Fraction Converter**.
3. **Offline Shop Blueprint PDF, High-Res PNG, CSV & TXT Export**: Generated 100% offline via Android `PdfDocument` + `Canvas` and shared through `FileProvider` with zero `INTERNET` permission required in `foss`.

## 6. Accessibility, Layout & Edge-to-Edge Standards
- Full edge-to-edge (`enableEdgeToEdge()`) with proper `Scaffold` `innerPadding`, `imePadding()`, and `navigationBarsPadding()`.
- Minimum `48.dp` touch targets on all interactive buttons, chips, and switches.
- `contentDescription` on all icon buttons and semantic `Modifier.testTag(...)` on primary tabs, CTAs, switches, and inputs.
- Resilient at `1.5x` system font scale and landscape rotation via `maxLines`, `TextOverflow.Ellipsis`, `FlowRow` / horizontal scroll chips, and scrollable screens.
