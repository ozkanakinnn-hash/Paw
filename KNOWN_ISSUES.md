# PawLife — Known Issues & Environment Limitations (Phase 1)

1. **No Live Android Emulator / ADB Access in Agent Container:**
   - The cloud build environment executes JVM compilation (`compile_applet` / `./gradlew :app:assembleDebug`) and local JVM/Robolectric tests (`./gradlew :app:testDebugUnitTest`), but does not expose `adb` or a live emulator display to the coding agent.
   - As a result, system-managed OS UI integrations—such as the Android System Photo Picker sheet (`PickVisualMedia`), OS-level accessibility font scaling gestures, hardware back gestures, and visual pixel inspection on physical devices—should be spot-checked by the reviewer in the Streaming Android Emulator or on a physical Android device.

2. **iOS Packaging Not Executed on Linux Android Environment:**
   - The current codebase targets native Android (Kotlin + Jetpack Compose) because Flutter/Dart is not installed in the container. Building an `.ipa` / Xcode archive for iOS is out of reach of this container and requires a dedicated multiplatform/Flutter/Capacitor pass on macOS when iOS distribution starts.

3. **Intentional Phase 1 Scope Boundaries (Not Bugs):**
   - `Health`, `Calendar`, and `Insights` tabs display clean Phase 2 module previews rather than live forms, charts, or calendars.
   - Daily Care and Upcoming Events sections on `Today` show honest empty infrastructure cards rather than sample tasks.
   - No local notifications, cloud sync, user authentication, or AI features are active in Phase 1.

4. **System Language Follow Behavior:**
   - When `AppLanguage.SYSTEM` is selected, `LocalizationRegistry` resolves `Locale.getDefault()` against the 10 supported locales (`en`, `tr`, `de`, `fr`, `es`, `it`, `pt-BR`, `ja`, `ko`, `nl`) and falls back gracefully to English (`en`) for unsupported OS languages. Because `LocalizationRegistry` is evaluated via Compose state (`remember(uiState.settings.language)`), in-app language changes update instantaneously; OS-level locale changes take effect on configuration change/re-composition.


## Phase 2 review branch

- Local Android compilation unavailable; CI run 49368622189 with JDK 21 passed assembly, lint and all 25 tests after fixing the initial JDK setup failure. Latest revision and device tests pending.
- Reminder delivery is inexact, permission dependent and may be delayed by Android.
  One reminder per plan/day; separate plans can represent multiple daily times.
  No exact-alarm entitlement, notification action/snooze, or remote caregiver notification.
- GPS foreground tracking is device-test pending; approximate location may yield no
  sufficiently accurate points. Manual walking remains available.
- Health subcategories use a common entry/plan editor. Dedicated missed-dose UI, module toggles, and broader analysis filters remain follow-up work.
- Month/day calendar and basic recorded-data analysis exist; full notification settings are still pending.
- Room schema v2 is retained directly from the successful real CI build.

## Phase 4 release blockers
Dedicated Supabase project, email configuration and Play Console product/service credentials are not provisioned. Cloud snapshots are explicit, not continuous sync; native accounts are session-only. Revocation cannot erase downloaded copies. No live RLS, payment or physical device results yet. Subscription status is refreshed on restore, with a maximum 24-hour server lease. No signed release has been produced.
