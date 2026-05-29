# ElderShield — Android app

Kotlin + Jetpack Compose + Material 3, Hilt for DI, Retrofit for networking, Room for local storage, version catalog for dependencies.

See the [project root README](../README.md) for product context.

## Open in Android Studio

1. Android Studio Ladybug (2024.2.1) or later — AGP 8.7+ and Kotlin 2.1 Compose Compiler require it.
2. *File → Open* → select `mobile/` (the folder containing `settings.gradle.kts`).
3. Let Gradle sync. If Studio asks for the SDK location, point at your local SDK and accept license prompts.
4. Copy `local.properties.example` to `local.properties` if Studio doesn't auto-generate one.
5. Pick a Pixel 6 emulator (API 34+) and hit *Run ▶*.

## Backend

The default `BASE_URL` in debug builds is `http://10.0.2.2:8000/` — the emulator's host loopback. Run the backend separately:

```powershell
cd ..\backend
python run.py
```

To run against a backend on a different host (for testing on a real phone), edit `mobile/local.properties`:

```
ELDERSHIELD_BASE_URL_DEV=http://your.lan.ip:8000/
```

See `../TESTING.md` for the full on-phone test loop including the `start_backend.ps1` / `build_apk.ps1` helpers.

## Layout

```
app/src/main/kotlin/com/eldershield/ai/
├── EldershieldApp.kt                   @HiltAndroidApp + Timber + notification channels
├── MainActivity.kt                     Compose entry; reads Elder Mode from RootViewModel
├── core/
│   ├── Result.kt                       Outcome<T>, AppError
│   ├── network/                        AuthInterceptor, safeApiCall
│   ├── notifications/                  Channels, NotificationCenter
│   └── util/Tts.kt                     TextToSpeech wrapper for "Read aloud"
├── data/
│   ├── local/
│   │   ├── EldershieldDatabase.kt      Room (scans + notifications)
│   │   ├── dao/                        ScanDao, NotificationDao
│   │   ├── entity/                     ScanEntity, NotificationEntity
│   │   └── preferences/                SessionRepository (Keystore-backed JWT), UserPreferencesRepository
│   ├── ml/OnDeviceClassifier.kt        Pure-Kotlin TF-IDF + Multinomial NB
│   ├── remote/
│   │   ├── api/                        Retrofit APIs (Auth, Detection, UrlCheck, Guardian)
│   │   └── dto/                        Serializable DTOs
│   └── repository/                     Impls of domain repositories
├── domain/
│   ├── model/                          User, ScanResult, GuardianAlert, Notification, etc.
│   ├── repository/                     Pure interfaces
│   └── usecase/                        AnalyzeMessageUseCase, RegisterUseCase, …
├── di/                                 Hilt modules
└── ui/
    ├── splash/                         Brand splash + auto-route based on session
    ├── onboarding/                     Welcome, 3-slide pager, phone-OTP host (legacy entry)
    ├── auth/                           Login, Register, Forgot/Reset password
    ├── home/                           Hero + protection status + Check a message/link + recent activity
    ├── scan/                           Paste-and-scan
    ├── url_check/                      Paste-a-link scan
    ├── guardian/                       Hub + add/link + alerts feed + remove
    ├── history/                        Searchable + filterable scan history
    ├── notifications/                  Persistent inbox
    ├── settings/                       Elder Mode, system notifications, Help, About, sign out
    ├── help/                           HelpScreen (FAQs), AboutScreen
    ├── components/                     Shared composables (risk badges, result cards, sender chip)
    ├── theme/                          Material 3 colors, type scale, LocalElderMode
    └── navigation/                     Destinations, EldershieldNavGraph
```

## Tech notes

- **JVM target 17**, **minSdk 26**, **compileSdk/targetSdk 35**.
- **Build variants**: `debug` (suffix `.debug`, points at localhost) and `release` (R8 + shrinking).
- **Network security**: HTTPS only in `release`. The `src/debug/res/xml/network_security_config.xml` allows cleartext to any host (for LAN testing). Release builds keep the strict main config.
- **No auto-backup**: scan history and the JWT session are excluded from Google's auto-backup.
- **Deep link**: `eldershield://alert/{id}` opens the alert detail from a guardian notification.

## Building manually

From the project root:

```powershell
.\build_apk.ps1
```

…which runs `gradle :app:assembleDebug` and copies the APK to `ElderShield-beta.apk` at the project root.
