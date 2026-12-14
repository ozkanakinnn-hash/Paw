# PawLife — Data Model & Schema Documentation (Phase 1)

- **Engine:** SQLite via Android Room (`2.7.0`)
- **Database Name:** `pawlife.db`
- **Current Schema Version:** `1` (`exportSchema = true`, exported JSON at `app/schemas/com.example.data.local.db.PawLifeDatabase/1.json`)
- **Identity Hash:** `260f16c4edf423bdbe7536fd29ff5194`

---

## 1. Tables

### `pet_profiles`
Stores all local pet records. Primary key is a client-generated **UUID string** to guarantee future Phase 3–4 cloud/multi-device merge safety.

| Column | SQL Type | Nullable | Description |
|---|---|---|---|
| `id` | `TEXT` (PK) | No | UUID string identifier |
| `name` | `TEXT` | No | Pet display name (trimmed, max 50 chars) |
| `photoMediaId` | `TEXT` | Yes | FK reference to `local_media.id` |
| `photoPath` | `TEXT` | Yes | Cached app-private JPEG path for fast rendering |
| `species` | `TEXT` | No | Storage key (`dog`, `cat`, `bird`, `rabbit`, `hamster`, `fish`, `turtle`, `other`) |
| `breed` | `TEXT` | Yes | Optional breed (hidden/cleared for species without breeds) |
| `sex` | `TEXT` | No | `unknown`, `female`, `male` |
| `birthDateEpochMillis` | `INTEGER` | Yes | UTC epoch millis of birth date |
| `estimatedAgeMonths` | `INTEGER` | Yes | Used when exact birth date is unknown (0–1200) |
| `adoptionDateEpochMillis` | `INTEGER` | Yes | UTC epoch millis of adoption date |
| `weightKg` | `REAL` | Yes | Canonical weight stored in kilograms (validated `0.01..500.0`) |
| `preferredWeightUnit` | `TEXT` | No | `kg` or `lb` |
| `neuteredStatus` | `TEXT` | No | `unknown`, `yes`, `no`, `not_applicable` |
| `microchipNumber` | `TEXT` | Yes | Optional microchip ID (species-aware) |
| `allergies` | `TEXT` | Yes | Optional allergy notes |
| `chronicConditions` | `TEXT` | Yes | Optional chronic condition notes |
| `veterinarianName` | `TEXT` | Yes | Optional primary vet / clinic name |
| `veterinarianContact` | `TEXT` | Yes | Optional vet phone/email/notes |
| `specialNotes` | `TEXT` | Yes | Optional general care notes |
| `createdAtEpochMillis` | `INTEGER` | No | Creation timestamp |
| `updatedAtEpochMillis` | `INTEGER` | No | Last update timestamp |

---

### `local_media`
Tracks locally processed pet profile images stored in `filesDir/pet_media/`.

| Column | SQL Type | Nullable | Description |
|---|---|---|---|
| `id` | `TEXT` (PK) | No | UUID string identifier |
| `petId` | `TEXT` (Indexed) | No | Associated `pet_profiles.id` |
| `localFilePath` | `TEXT` | No | Absolute path in app-private storage |
| `mimeType` | `TEXT` | No | Normalized output MIME (`image/jpeg`) |
| `fileSizeBytes` | `INTEGER` | No | Stored file size in bytes |
| `widthPx` | `INTEGER` | No | Stored width (`<= 1024`) |
| `heightPx` | `INTEGER` | No | Stored height (`<= 1024`) |
| `createdAtEpochMillis` | `INTEGER` | No | Creation timestamp |

---

### `app_settings`
Single-row configuration table (`id = 1`).

| Column | SQL Type | Nullable | Default / Values |
|---|---|---|---|
| `id` | `INTEGER` (PK) | No | `1` |
| `languageCode` | `TEXT` | No | `system`, `en`, `tr`, `de`, `fr`, `es`, `it`, `pt-BR`, `ja`, `ko`, `nl` |
| `themeMode` | `TEXT` | No | `system`, `light`, `dark` |
| `weightUnit` | `TEXT` | No | `kg`, `lb` |
| `dateFormat` | `TEXT` | No | `dmy_dot`, `mdy_slash`, `ymd_dash`, `locale_medium` |
| `timeFormat` | `TEXT` | No | `24h`, `12h` |
| `activePetId` | `TEXT` | Yes | Currently selected pet's `id` |
| `updatedAtEpochMillis` | `INTEGER` | No | Last update timestamp |

---

### `onboarding_state`
Single-row onboarding progress table (`id = 1`).

| Column | SQL Type | Nullable | Description |
|---|---|---|---|
| `id` | `INTEGER` (PK) | No | `1` |
| `completed` | `INTEGER` | No | Boolean (`0`/`1`) — gates first-launch routing |
| `lastViewedStep` | `INTEGER` | No | Last onboarding step index (`0..3`) |
| `completedAtEpochMillis` | `INTEGER` | Yes | Timestamp when completed/skipped |

---

## 2. Migration Strategy (Phases 2–4)

- `PawLifeDatabase` disables destructive fallback migrations (`fallbackToDestructiveMigration` is **not** used) so user data is never silently wiped across updates.
- Future tables (`vaccinations`, `medications`, `vet_visits`, `care_tasks`, `weight_logs`, `nutrition_logs`, `expenses`) will reference `pet_profiles.id` via `petId` and register explicit `Migration(1, 2)`, `Migration(2, 3)` objects inside `PawLifeDatabaseMigrations.ALL_MIGRATIONS`.
