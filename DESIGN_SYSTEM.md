# PawLife — Design System (Phase 4)

PawLife uses a calm, nature-inspired **Material Design 3** visual language designed to feel warm, medical-grade trustworthy, and free of visual clutter.

---

## 1. Color Palette & Semantic Tokens

Managed centrally in `app/src/main/java/com/example/ui/theme/Color.kt` and `Theme.kt` (`dynamicColor` intentionally disabled to preserve strict brand consistency across Android OS versions).

| Role | Light Mode Hex | Dark Mode Hex | Usage |
|---|---|---|---|
| **Primary** | `#254C3B` | `#A5C9AD` | Primary CTAs, active tabs, selected chips |
| **Secondary / Primary Container** | `#E0EBE2` | `#304C3D` | Soft botanical containers, active pet badges |
| **Accent / Tertiary** | `#8C6D46` / `#CDA879` | `#CDA879` | Life stage highlights, subtle warm accents |
| **Background** | `#F8F6F0` | `#192C25` | Screen canvas background |
| **Surface** | `#FFFFFF` | `#233A30` | Elevated cards, sheets, top/bottom surfaces |
| **Surface Container Low / High** | `#FCFBF8` / `#EFEDE4` | `#20332A` / `#344B40` | Placeholder cards, metric chips |
| **On Background / On Surface** | `#192C25` | `#ECEFE9` | Primary readable body & heading text |
| **On Surface Variant** | `#546158` | `#B5C3B9` | Secondary labels, dates, supporting notes |
| **Error** | `#A43D40` | `#E38282` | Validation messages & destructive actions |

---

## 2. Typography

Local `.ttf` Google Fonts bundled in `app/src/main/res/font/` (no runtime font download required, works 100% offline):
- **Display / Headings / Labels (`Plus Jakarta Sans`):** Clean geometric warmth for greetings, screen titles, card headings, and action labels.
- **Body / Supporting Text (`Inter`):** High legibility at small and large system font scales (`sp`-based).

Key scale (`Type.kt`):
- `displaySmall`: 32sp / 40sp Bold (Plus Jakarta Sans)
- `headlineMedium`: 24sp / 32sp SemiBold (Plus Jakarta Sans)
- `titleMedium`: 16sp / 24sp SemiBold (Plus Jakarta Sans)
- `bodyLarge`: 16sp / 24sp Normal (Inter)
- `bodyMedium`: 14sp / 21sp Normal (Inter)
- `labelLarge`: 14sp / 20sp SemiBold (Plus Jakarta Sans)

---

## 3. Spacing, Elevation & Shapes (`Tokens.kt`)

### 8dp Spacing System
- `SpaceXXS = 4.dp`
- `SpaceXS = 8.dp`
- `SpaceSM = 12.dp`
- `SpaceMD = 16.dp` (standard screen horizontal/vertical padding)
- `SpaceLG = 20.dp`
- `SpaceXL = 24.dp`
- `SpaceXXL = 32.dp`

### Rounded Geometry (16dp–24dp System)
- **Buttons / Inputs / Chips:** `RadiusButton = 16.dp`
- **Standard Cards:** `RadiusCard = 20.dp`
- **Hero Cards / Sheets:** `RadiusCardLarge = 24.dp`
- **Badges / Pills:** `RadiusPill = 999.dp`
- **Elevation:** Flat `0.dp` card elevation combined with tonal surface layering.

---

## 4. Accessibility & Responsiveness

- **Touch Targets:** All buttons and icon buttons enforce `MinTouchTarget = 48.dp` minimum height/touch area.
- **Safe Area & Edge-to-Edge:** `enableEdgeToEdge()` in `MainActivity` paired with `WindowInsets.safeDrawing`, `WindowInsets.navigationBars`, and `.imePadding()` on forms so keyboards never cover inputs.
- **Adaptive Widths:** `CenteredMaxWidthColumn` constrains content width to `600.dp` on tablets/foldables, while `MainShell` switches from `NavigationBar` (`< 600dp`) to `NavigationRail` (`>= 600dp`).
- **Font Scaling & Truncation:** All layouts use dynamic `sp`/`dp` units, scrollable `LazyColumn` containers, `FlowRow` wrapping for metric/species chips, and `TextOverflow.Ellipsis` bounds where appropriate.
- **Iconography & Artwork:** Minimal Material Rounded/Outlined icons paired with original custom vector species illustrations (`SpeciesVectorIllustration`) and locally bundled JPEG artwork (`img_onboarding_*`, `img_empty_pets_hero`).

Phase 4 Home: authentic user photo or species fallback, sage pet hero, compact care rows and quick actions; Health: grouped feature tiles and real summary. No sample pet photo or invented stats in production.

## Approved 1.0.1 dashboard refresh
The actual mobile home follows the user's approved forest-photography concept: original local header and footer images, forest green status/navigation area, existing PawLife logo, compact surface Pet card with real metrics, 4×2 action grid (2 columns at narrow width or high font scale), rounded daily task progress panel. Icons use the Material icon system, not emoji. Pet photos remain user photos; species illustration is the fallback, never an invented pet photo. No "healthy" badge or fake schedule/age/weight is displayed. Shared typography and surfaces across other screens are retained and tightened; base design remains adaptive light/dark. Navigation destinations are wired, not decorative.
