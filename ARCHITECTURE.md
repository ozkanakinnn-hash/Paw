# PawLife — Architecture Documentation (Phase 1)

## 1. Architectural Pattern

PawLife implements a **Clean MVVM + Repository Architecture** organized by layer and feature:

```text
UI Layer (Jetpack Compose Screens + ViewModels + StateFlow)
        │
        ▼
Domain Layer (Pure Kotlin Models, Species Capabilities, Calculators, Repository Interfaces)
        │
        ▼
Data Layer (Room SQLite DAOs, Entities, SafeMediaStorage, Local Repository Implementations)
```

### Key Design Principles
1. **Offline-First & Local Durability:** All Phase 1 state lives in an on-device Room SQLite database (`pawlife.db`) and app-private internal media directory (`filesDir/pet_media/`). Zero network calls and zero `INTERNET` permission are used.
2. **Dependency Inversion:** Screens and ViewModels depend strictly on `PetRepository`, `SettingsRepository`, and `MediaRepository` interfaces—never directly on Room DAOs or Android file APIs. This allows future multi-user sync or cloud repositories in Phase 3–4 without rewriting UI logic.
3. **Manual Constructor Dependency Injection:** `DefaultAppContainer` (`core/di/AppContainer.kt`) wires database, media storage, and repositories lazily via constructor parameters, keeping startup fast and Robolectric/unit tests trivial to configure with isolated test containers.
4. **Single Source of Truth:** Room `Flow` queries propagate pet list and settings changes reactively through `AppViewModel` (`StateFlow<AppUiState>`) to all screens.
5. **Centralized Brand & Localization Infrastructure:**
   - `BrandConfig` (`core/brand/BrandConfig.kt`) decouples brand name, version label, and vector drawable references.
   - `LocalizationRegistry` + `LocalAppStrings` (`CompositionLocalProvider`) switches all strings live in memory across 10 languages without Activity restarts.

---

## 2. Navigation & Screen Flow

Routing is managed in `ui/PawLifeApp.kt` via **Navigation Compose**:

- `splash` → Awaits initial Room load (`AppLaunchDestination.Loading` → `Onboarding` or `Main`) with subtle fade/scale animation.
- `onboarding` → 4-screen introduction; marks completion in `onboarding_state` and routes to `main` (or directly into `pet_editor` if "Create First Pet" is chosen).
- `main` → Adaptive shell switching between `NavigationBar` (`< 600dp`) and `NavigationRail` (`>= 600dp`) for the 5 tabs:
  - `TODAY` (Fully functional active pet hero, quick actions, honest empty care/event placeholders)
  - `HEALTH` (Phase 2 module preview card)
  - `CALENDAR` (Phase 2 module preview card)
  - `INSIGHTS` (Phase 2 module preview card)
  - `PROFILE` (All pets list, active pet selection, add pet, open settings)
- `pet_detail/{petId}` → Full pet profile view, computed age/life stage, species-aware medical/vet info, Set Active, Edit, and Delete confirmation dialog.
- `pet_editor?petId={petId}` → Shared Create/Edit screen backed by `PetEditorViewModel` with input validation, species capability filtering, date pickers, and Photo Picker integration.
- `settings` → Language, Theme, Weight Unit, Date/Time formats, About, and Delete All Local Data confirmation.

`BackHandler` is wired on secondary tabs (`MAIN`) and on `PetEditorScreen` (to clean up unsaved temporary photos before popping).

---

## 3. Security, Privacy & Safe Media Pipeline

- **Zero Permissions Requested:** No `INTERNET`, no `READ_EXTERNAL_STORAGE`, no `READ_MEDIA_IMAGES`. Photo selection uses the system Android Photo Picker (`ActivityResultContracts.PickVisualMedia`).
- **Safe Media Storage (`SafeMediaStorage.kt`):**
  1. Verifies MIME allowlist (`image/jpeg`, `image/jpg`, `image/png`, `image/webp`).
  2. Streams bounded up to **15 MB** (`MAX_INPUT_BYTES`) to prevent OOM DoS.
  3. Validates image header magic bytes (`JPEG`, `PNG`, `WEBP`).
  4. Decodes bounds first, calculates `inSampleSize`, downscales max edge to **1024 px**, and re-encodes as clean JPEG (stripping EXIF metadata such as GPS coordinates).
  5. Writes exclusively inside canonicalized `filesDir/pet_media/<uuid>.jpg` and deletes superseded or deleted-pet files deterministically.
- **No Sensitive Logging:** `AppLogger` omits personal or pet data and avoids printing full stack/sensitive payloads in release builds.

---

## 4. Extensibility for Phases 2–4

- **UUID Primary Keys (`petId`):** All pets and media use `UUID` strings so future cloud sync, family sharing, and cross-device merges (Phase 3–4) can link foreign keys cleanly without ID collisions.
- **Database Migration Registry:** `PawLifeDatabaseMigrations.ALL_MIGRATIONS` and exported schema JSON (`/app/schemas/.../1.json`) enable deterministic `Migration(1, 2)` upgrades when vaccines, medications, appointments, feeding logs, and weight history tables are introduced in Phase 2.
- **Modular Tab Screens:** `HealthScreen`, `CalendarScreen`, and `InsightsScreen` live in their own packages ready to host Phase 2 ViewModels and Room repositories without refactoring `PawLifeApp`.

## Phase 2 review branch
`domain/care/` owns record/plan models, calendar-date recurrence and inventory logic.
`data/care/` owns Room entities, DAO queries and transactions. `core/reminders/`
schedules local alarms; `core/location/` runs the opt-in GPS foreground service.
`ui/screens/care/` connects the dashboard, care hub, calendar and insights to
reactive per-pet repository flows, retaining the Phase 1 app shell and Material 3.
