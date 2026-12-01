# KerfCraft (`io.appfactory.kerfcraft`) — Product & Engineering Spec

- **Slug**: `kerf-craft`
- **Cluster**: Woodworking & Sheet-Goods CAD Optimizer
- **Tagline**: Offline 2D plywood cut-list optimizer with saw kerf, wood-grain alignment & board-foot lumber calculator.
- **Primary ASO Keyword**: `plywood cut list optimizer offline`
- **Secondary ASO Keywords**: `woodworking sheet cut calculator no ads`, `board foot lumber calculator android`, `cutlist optimizer free offline`, `carpentry panel layout kerf`

## Design Archetype & Visual Identity
Japanese Joinery & Blueprint Workshop — warm birch-ply cream (#F7F2E8) / charred Shou-Sugi-Ban (#161412) surfaces, carpenter-pencil vermilion (#D94826) & blueprint Prussian blue (#1D4ED8), Space Grotesk headings + JetBrains Mono fractional inch/mm dimensions, and an interactive pan/zoom Canvas 2D Sheet Cut-Map showing kerf gaps, grain direction arrows, and reusable offcuts.

## Native Android Superpower
Glance Widget ('Active Cut-List Sheets & Waste %') + App Shortcuts ('New Cut Project', 'Board-Foot Calc', 'Fraction Converter') + Printable PDF Cut-Map & Shop Cut-Sequence Export.

## Core Hardware / Algorithmic Engine
Pure-Kotlin 2D Guillotine / MaxRects Bin-Packing Cut Optimizer (supports blade kerf width, grain-lock rotation constraint, edge-trim margin, mixed stock sheet sizes, waste % & linear cut length calculation), Imperial fractional-inch (1/16") & Metric mm parser, Board-Foot & Sheet Cost engine, Room DB (exportSchema = true).

## Free Tier Features (Generous, 100% Offline, Zero Ads)
- Unlimited offline 2D plywood/MDF/melamine cut-list projects with configurable saw blade kerf and grain direction lock
- Interactive Canvas 2D Sheet Layout Viewer with part labels, dimensions, cut lines, and material yield/waste %
- Imperial fractional inches (e.g. 24 3/8") and Metric mm unit modes with instant Board-Foot lumber calculator
- Bundled standard sheet presets (4x8 ft, 5x5 Baltic Birch, 2440x1220mm) and starter cabinet/bookshelf projects
- Plain-text & CSV cut-list export offline with zero ads

## Pro Tier Features (Local `Free <-> Pro Preview` Toggle via `EntitlementRepository`)
- Multi-Sheet Mixed Stock & Reusable Offcut Inventory Optimizer (automatically packs parts onto leftover shop scraps first)
- Step-by-Step Table-Saw / Track-Saw Rip & Crosscut Sequence Generator with interactive check-off mode
- Edge-Banding Linear Footage & Total Project Material + Hardware Cost Estimator
- Printable Multi-Page Scaled Shop Blueprint PDF & High-Res PNG Cut-Map Export
- AI Shop Cut & Joinery Advisor (Gemini via Firebase AI Logic in src/play/, offline rule engine in src/foss/): reviews your cut-list waste % and suggests dimension tweaks, scrap reuse, and joinery tips.

## PRO Tier AI Feature (Firebase AI Logic / Gemini in `src/play/`, Offline Heuristic in `src/foss/`)
AI Shop Cut & Joinery Advisor (Gemini via Firebase AI Logic in src/play/, offline rule engine in src/foss/): reviews your cut-list waste % and suggests dimension tweaks, scrap reuse, and joinery tips.

## Required Maestro E2E Flows
- `.maestro/launch-and-optimize-sheet.yaml`
- `.maestro/board-foot-and-kerf-settings.yaml`
- `.maestro/pro-preview-and-cut-sequence.yaml`
