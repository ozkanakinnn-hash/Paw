# Phase 4 Android review — 2026-12-14

- Approved forest/sage theme, photo-focused Home, compact care and Health tiles.
- Encrypted per-pet local backup and explicit restore. Optional cloud snapshots, family permissions, Play Billing and server verification.
- Source-only review: live backend, release signing, Android device checks and Play product setup pending.

# Changelog

## [1.0.0] — Phase 1: Core Architecture, Design & Application Foundation

### Added
- **Brand & Visual Identity:**
  - Centralized `BrandConfig` (`PawLife`, version `1.0.0`) and scalable vector logo (`ic_pawlife_logo.xml`).
  - Custom adaptive launcher icon across all mipmap densities (`mdpi`–`xxxhdpi`) plus vector adaptive foreground/background layers.
  - Material Design 3 theme (`PawLifeTheme`) supporting System, Light (`#F5F3ED` / `#4B805A`), and Dark (`#202C25` / `#7FB78E`) palettes with bundled `Plus Jakarta Sans` and `Inter` typography.
- **Startup & Onboarding:**
  - Theme-aware `SplashScreen` initialized from Room database state.
  - 4-step skippable `OnboardingScreen` with Back/Next navigation, step indicator, language switcher, and persisted completion state.
- **Multi-Pet Profile Management:**
  - Full local CRUD (`PetEditorScreen`, `PetDetailScreen`, `PetSwitcherSheet`, `ProfileScreen`, `TodayScreen`).
  - Support for 8 species (`Dog`, `Cat`, `Bird`, `Rabbit`, `Hamster`, `Fish`, `Turtle`, `Other`) with species-aware fields and custom vector illustrations.
  - Deterministic age and life stage calculation (`PetMetricsCalculator`).
  - Form validation (`InputValidator`) for required fields, numeric bounds, and birth/adoption date consistency.
  - Zero-permission Android Photo Picker (`PickVisualMedia`) with signature validation, 15 MB cap, 1024px downscaling, EXIF stripping, and safe file deletion (`SafeMediaStorage`).
- **Navigation, Localization & Settings:**
  - Adaptive 5-tab `MainShell` (`NavigationBar` on phones, `NavigationRail` on tablets `>= 600dp`).
  - Live switching across System + 10 languages (`en`, `tr`, `de`, `fr`, `es`, `it`, `pt-BR`, `ja`, `ko`, `nl`).
  - Preferences for Theme, Weight Unit (`kg`/`lb`), Date Format, Time Format, About section, and Delete All Local Data confirmation.
- **Database & Testing:**
  - Room SQLite schema v1 (`pet_profiles`, `local_media`, `app_settings`, `onboarding_state`) with exported schema JSON and migration registry.
  - Automated unit and Robolectric Compose/Room tests (`PawLifeDomainUnitTest`, `PawLifeRobolectricTest`).


## Phase 2 — review branch
- Add Room v2, care plans and entries, reminder delivery records, GPS walks and points.
- Replace pet REPLACE with upsert; disable automatic backup.
- Connect the five-tab app to care, calendar, dashboard and insights data.
- Add local notifications, optional GPS foreground tracking, 10-language care strings.
- Add regression tests and offline structural check; Android build pending.

## Phase 3 Android review
- Added digital identity, QR and PDF export, local document vault, currency ledger, nutrition goals, milestone notes, advanced insights and Room schema 3 migration.

## Android 1.0.1 — Approved photographic dashboard refresh
- Original locally bundled forest pet banner and sunset footer; existing logo retained, only material line icons (no emoji).
- Compact pet card with actual age/weight, optional sex/life stage, upcoming vaccine/medication/vet dates and real pet-photo selection.
- Direct quick links to care modules, document vault and calendar; adaptive two-column layout for narrow screens/large font.
- Actual daily care completion ring and task actions; retains multi-pet overview without sample data.
- Dark green navigation across all five tabs and compact shared typography, color and card system. Contrast-aware system bars.
- No Room schema, cloud subscription or existing stored profile changes. Android test/build review pending.
