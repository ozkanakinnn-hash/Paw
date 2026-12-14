# Third-Party Licenses Audit (Phase 1)

All third-party libraries and fonts active in `app/build.gradle.kts` and `app/src/main/res/font/` have been reviewed for commercial distribution compatibility. Unused template dependencies (Firebase, Retrofit, OkHttp, Moshi, CameraX, Play Services Location, Accompanist, DataStore) remain commented out in `app/build.gradle.kts` and are not packaged in the Phase 1 build.

| Dependency / Asset | Version / Source | License | Commercial Use |
|---|---|---|---|
| **Kotlin Standard Library & Coroutines** (`kotlinx-coroutines-core`, `kotlinx-coroutines-android`) | Kotlin `2.4.21` / Coroutines `1.10.2` | Apache License 2.0 | Permitted |
| **AndroidX Core KTX** (`androidx.core:core-ktx`) | `1.18.0` | Apache License 2.0 | Permitted |
| **AndroidX Activity Compose** (`androidx.activity:activity-compose`) | `1.10.1` | Apache License 2.0 | Permitted |
| **AndroidX Lifecycle** (`lifecycle-runtime-ktx`, `lifecycle-runtime-compose`, `lifecycle-viewmodel-compose`) | `2.8.7` | Apache License 2.0 | Permitted |
| **Jetpack Compose BOM, Material 3, UI, Graphics, Material Icons** (`compose-bom`) | `2024.09.00` | Apache License 2.0 | Permitted |
| **AndroidX Navigation Compose** (`androidx.navigation:navigation-compose`) | `2.8.9` | Apache License 2.0 | Permitted |
| **AndroidX Room** (`room-runtime`, `room-ktx`, `room-compiler`) | `2.7.0` | Apache License 2.0 | Permitted |
| **Coil Compose** (`io.coil-kt:coil-compose`) | `2.7.0` | Apache License 2.0 | Permitted |
| **Plus Jakarta Sans** (`res/font/plus_jakarta_sans.ttf`) | Google Fonts (`font-util`) | SIL Open Font License 1.1 (OFL-1.1) | Permitted |
| **Inter** (`res/font/inter.ttf`) | Google Fonts (`font-util`) | SIL Open Font License 1.1 (OFL-1.1) | Permitted |
| **JUnit 4** (`junit:junit`, test-only) | `4.13.2` | Eclipse Public License 1.0 (EPL-1.0) | Test scope only |
| **Robolectric** (`org.robolectric:robolectric`, test-only) | `4.16.1` | MIT License | Test scope only |
| **Kotlinx Coroutines Test & AndroidX Test** (test-only) | `1.10.2` / `1.6.1` / `1.3.0` | Apache License 2.0 | Test scope only |

**Compliance Summary:** Zero GPL/AGPL copyleft dependencies; zero proprietary or paid SDKs. All production runtime dependencies use permissive **Apache-2.0** or **OFL-1.1** licenses suitable for commercial App Store / Google Play distribution.

- ZXing Core 3.5.3: Apache License 2.0, used for offline QR encoding. https://github.com/zxing/zxing
