# PawLife Phase 2 — development branch

Base commit: 5fbce258423fe2038163ff867f56cb919c324160.
The AI Studio Phase 2 changes were never present on the remote, so the implementation
starts from the Phase 1 Kotlin/Compose app. Android only; existing design and language
registry retained.

## Implemented
- Room migration 1→2 with five new tables: care plans, entries, reminder deliveries,
  walk sessions, walk points; indexed foreign keys and unique plan/day slot.
- Unified record editor for vaccine, medication, vet, parasite, health, symptoms,
  food, water, weight, grooming, walk, play, sleep, stock and custom care.
- Daily/weekly/monthly/custom-day/one-off recurrence, optional end date, completion/skip/undo;
  plan archive preserves history. Each scheduled time uses a separate plan.
- Per-pet daily summary, month/day calendar, historical entries and basic insights.
- Food inventory derived from records; mixed units are separate, no invented consumption.
- Android notification channel per category, rolling inexact alarm, boot/time-zone
  reschedule, notification permission and settings entry point.
- GPS foreground service with pause/resume/finish, filtered location points and
  local route preview; no network or remote pet tracking.
- 10-language localization; backup disabled; safe pet update.
- Domain and Room test source, Python offline structural check.

## Validation
Actual SQLite structural tests, translation key counts and XML parsing passed.
Android SDK unavailable: Gradle distribution download failed (network unreachable),
so compilation, lint, Room-generated schema 2, APK, device and new JVM tests are pending.
Do not merge to the release branch before Android CI passes.

## Remaining scope
Refined stock alerts, further schedule options, richer insights, settings and
manual device tests must be completed to satisfy all original Phase 2 requirements.
Phase 3/4 are intentionally not implemented. See KNOWN_ISSUES.md.

Record and plan photos use the existing private-media pipeline; manual Photo Picker test pending. First CI build assembled a debug APK under JDK17; Robolectric setup failed, JDK21 retry required.
