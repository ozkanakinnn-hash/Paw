# PawLife — Android Phase 4/4

> **A healthier, happier life for your pet.**  
> **Dostunuz için daha sağlıklı, daha mutlu bir yaşam.**

PawLife is a commercial-grade, offline-first pet health, care, and life management mobile application built with a clean, modular architecture designed to scale across four structured phases.

## Current delivery
The Phase 4 review branch contains the approved forest/sage/cream visual refresh, encrypted per-pet backup/import, optional family sharing and Google Play subscription integration. All core care features stay offline. Cloud sharing and billing require a dedicated, configured backend and Play Console product; neither is represented as live before configuration and testing. See [Phase 4 report](PHASE_4_REPORT.md), [Cloud setup](CLOUD_SETUP.md) and [Acceptance checklist](PHASE_4_ACCEPTANCE.md).

---

## Technology Decision & Platform Context

Before starting implementation, the build environment was inspected for Flutter/Dart (`which flutter dart` returned no toolchain). The workspace is a native Android **Kotlin + Jetpack Compose + Material 3 + Room** Gradle project (`compileSdk 36`, `minSdk 24`, `targetSdk 36`).

- **Selected Architecture:** Single unified native Android codebase (**Kotlin + Jetpack Compose + Material 3 + Room + Navigation Compose + Coil**).
- **Why:** Building natively on the environment's supported Android stack produces a real, compilable, testable APK/AAB with zero mismatched cross-platform glue.
- **iOS Target Note:** iOS packaging is not natively executable in this Android Linux build environment; when an iOS release is prioritized in a dedicated multiplatform step, the domain/data/schema structure (UUID keys, Repository interfaces, centralized tokens, i18n keys) is cleanly structured for a Kotlin Multiplatform (KMP) or Flutter port.

---

## Historical Phase 1 Scope (Implemented)

- **Brand Identity & Custom Launcher Icon:** Centralized `BrandConfig`, scalable vector logo (`ic_pawlife_logo.xml`), and custom adaptive launcher icon across all mipmap densities.
- **Splash Screen:** Theme-aware startup route that initializes local Room database and settings, routing first-time users to Onboarding and returning users directly to Today/Home.
- **4-Step Onboarding:** Skippable, swipeable/button-navigated flow with Back/Next controls, step indicator, live language selector, persisted completion state, and zero account/login gates.
- **Offline Multi-Pet Profile System:**
  - Create, edit, view, switch, and delete multiple pet profiles.
  - 8 supported species (`Dog`, `Cat`, `Bird`, `Rabbit`, `Hamster`, `Fish`, `Turtle`, `Other`) with **species-aware form fields** (e.g., microchip and neutered status are hidden for species like Fish or Hamster where not applicable).
  - Required fields only: **Name** and **Species**; all other medical, demographic, vet, and note fields are optional.
  - Automatic age (`years / months / weeks`) and life stage (`Puppy/Kitten/Young`, `Adult`, `Senior`) calculation.
  - Zero-permission Android Photo Picker (`PickVisualMedia`) with signature validation, 15 MB input cap, 1024px downscaling, EXIF-stripping re-encode to app-private storage, and safe file cleanup on replace/remove/delete.
- **5-Tab Navigation Shell:** Adaptive `NavigationBar` (phones `< 600dp`) and `NavigationRail` (`>= 600dp`) across `Today`, `Health`, `Calendar`, `Insights`, and `Profile`.
  - `Today` & `Profile` are fully functional in Phase 1.
  - `Health`, `Calendar`, and `Insights` present clean, honest Phase 2 modular roadmap cards without fake data or mock metrics.
- **Settings & 10-Language Localization:**
  - Live in-app switching across **System + 10 languages** (`en`, `tr`, `de`, `fr`, `es`, `it`, `pt-BR`, `ja`, `ko`, `nl`) without restarting the Activity.
  - Theme selector (`System`, `Light`, `Dark`).
  - Weight unit (`kg` / `lb`), Date format (`DD.MM.YYYY`, `MM/DD/YYYY`, `YYYY-MM-DD`, `Locale Medium`), Time format (`24h`, `12h`).
  - Destructive "Delete All Local Data" confirmation flow clearing Room tables and private pet media files.

> **Strictly Out of Scope in Phase 1 (Reserved for Phases 2–4):** Vaccines, medications, vet appointment scheduling, food/water/activity/GPS logs, analytics charts, PDF/QR/lost-pet tools, family sharing, cloud sync, user accounts/authentication, AI/Gemini features, subscriptions, and ads.

### Documentation Index
- [`ARCHITECTURE.md`](ARCHITECTURE.md) — Clean MVVM + Repository architecture, navigation, security & media pipeline
- [`DESIGN_SYSTEM.md`](DESIGN_SYSTEM.md) — M3 color tokens, bundled fonts, 8dp spacing, shapes & accessibility
- [`DATA_MODEL.md`](DATA_MODEL.md) — Room SQLite v1 schema (`pawlife.db`) & migration plan
- [`ROADMAP.md`](ROADMAP.md) — 4-phase delivery plan (Phase 1 complete; Phases 2–4 planned)
- [`TEST_REPORT.md`](TEST_REPORT.md) — Automated JVM/Robolectric test results & 20-scenario verification matrix
- [`KNOWN_ISSUES.md`](KNOWN_ISSUES.md) — Environment limitations & intentional Phase 1 scope boundaries
- [`CHANGELOG.md`](CHANGELOG.md) — Version `1.0.0` (Phase 1) changes
- [`THIRD_PARTY_LICENSES.md`](THIRD_PARTY_LICENSES.md) — Open-source dependency & font license audit

---

## Setup, Running & Testing

### Prerequisites
- JDK 17+ (configured in container)
- Android SDK (`ANDROID_SDK_ROOT` pre-configured; do **not** create `local.properties`)
- Gradle Wrapper (`./gradlew`)

### Useful Commands

```bash
# Compile Debug APK
./gradlew :app:assembleDebug

# Run All JVM Unit & Robolectric UI/Database Tests
./gradlew :app:testDebugUnitTest

# Build Release APK / App Bundle (requires release keystore env vars if signing for Play)
./gradlew :app:assembleRelease
./gradlew :app:bundleRelease
```

---

## Project Structure

```text
app/src/main/java/com/example/
├── PawLifeApplication.kt          # Application entry holding DefaultAppContainer
├── MainActivity.kt                # Edge-to-edge Compose host
├── core/
│   ├── brand/BrandConfig.kt       # Centralized brand name, version, logo ref
│   ├── di/AppContainer.kt         # Manual constructor DI container
│   ├── i18n/                      # AppStrings, LocalizationRegistry, 10 language packs
│   ├── security/AppLogger.kt      # Release-safe logger (redacted/no PII)
│   └── validation/InputValidator.kt
├── domain/
│   ├── model/                     # PetProfile, PetSpecies, AppSettings, OnboardingState
│   ├── repository/                # PetRepository, SettingsRepository, MediaRepository
│   └── util/PetMetricsCalculator.kt
├── data/
│   ├── local/
│   │   ├── db/PawLifeDatabase.kt  # Room DB (v1) + Migration registry
│   │   ├── dao/                   # Room DAOs
│   │   ├── entity/                # Room Entities
│   │   └── media/SafeMediaStorage.kt
│   └── repository/                # Local*Repository implementations
└── ui/
    ├── PawLifeApp.kt              # NavHost + adaptive NavigationBar/NavigationRail
    ├── state/AppViewModel.kt      # App-wide reactive state & settings actions
    ├── theme/                     # Color, Type, Tokens, Theme
    ├── components/                # Shared M3 components, species illustrations, avatars
    └── screens/                   # splash, onboarding, today, health, calendar, insights, profile, petdetail, peteditor, settings
```


## Phase 2 development branch

The Phase 2 branch adds Room v2 care plans, care history, scheduled occurrences,
food stock, local reminder scheduling, GPS walk sessions and route points,
the care hub, calendar, daily dashboard and recorded-data insights.
No user accounts, remote analytics, paid APIs or network permission are introduced.
Run `python3 tools/check_phase2.py` for offline structural checks, then
`bash gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug`
in an Android SDK environment. See PHASE_2_REPORT.md for limitations.

## Phase 3 Android preview
Open any pet profile → **Pet life**. The new workspace contains an offline digital identity and QR image export, PDF health summary, private document vault (PDF/JPEG/PNG), currency-specific expense tracking and monthly budgets, user-defined calorie goals and intake logs, milestone notes, and multi-metric insights. No account, remote sync, or paid API. See PHASE_3_REPORT.md.
