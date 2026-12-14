# PawLife — Product Roadmap (4 Phases)

PawLife is executed in four strictly bounded delivery phases. **Phase 2 and an earlier Phase 3 commit passed Android CI; Phase 4 is implemented on a separate review branch awaiting validation and live service setup.**

---

## Phase 1 — Core Architecture, Design & Application Foundation ✅ **COMPLETED**
- [x] Centralized brand identity (`BrandConfig`), custom vector logo, and custom adaptive launcher icon
- [x] Material 3 Design System (Light/Dark/System themes, color tokens, bundled Google Fonts)
- [x] Theme-aware Splash Screen with reactive Room initialization routing
- [x] 4-step Skippable Onboarding with persistent completion state and language selector
- [x] Multi-pet profile management (8 species, species-aware fields, auto age & life stage, validation)
- [x] Zero-permission Photo Picker + secure downscaling/EXIF-stripped local media management
- [x] 5-tab adaptive navigation shell (`Today`, `Health`, `Calendar`, `Insights`, `Profile`)
- [x] Settings screen (live 10-language switching + System, Theme, Weight unit, Date/Time formats, Delete All Local Data)
- [x] Room SQLite schema v1 (`pet_profiles`, `local_media`, `app_settings`, `onboarding_state`) + schema export
- [x] Automated JVM Unit + Robolectric UI/DB test suite & complete technical documentation

---

## Phase 2 — Daily Care, Health Tracking & Local Notifications 🔧 **IMPLEMENTED CORE — NOT RELEASE VERIFIED**
- [ ] Vaccination records, booster schedules, and overdue indicators
- [ ] Medication & supplement schedules with dosage tracking
- [ ] Daily care checklists (feeding, water, walks, grooming, litter/habitat care)
- [ ] Vet visit logs and unified Calendar screen (`CalendarScreen`)
- [ ] Local reminder notifications (`WorkManager` / `AlarmManager` with permission flow)
- [ ] Weight history logging & baseline health charts (`InsightsScreen`)
- [ ] Room `Migration(1, 2)` adding health, medication, care task, and calendar tables

---

## Phase 3 — Digital Pet ID, Documents, Shared Care & Insights 🔧 **IMPLEMENTED CORE — CI AND DEVICE REVIEW PENDING**
- [ ] Document vault for clinic receipts, lab results, and vaccine cards
- [ ] Exportable PDF health summary & offline QR digital pet identity card
- [ ] Nutrition & calorie planner, activity/walk logs, and milestone memories
- [ ] Expense & pet care budget tracking
- [ ] Advanced multi-metric visual insights

---

## Phase 4 — Commercial Layer & Android Release 🔧 **IMPLEMENTED SOURCE — SERVICE CONFIGURATION AND ANDROID VALIDATION PENDING**
- [x] Optional authenticated, encrypted manual per-pet cloud snapshots; offline archive works without an account
- [x] Family & co-caregiver snapshot sharing with role-based permissions
- [x] Google Play subscription, server verification and restore integration (requires live credentials)
- [ ] Android release validation, Play Console setup, device testing and signed release; iOS is outside current scope
