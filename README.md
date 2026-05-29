# ElderShield

An Android app + Python backend that helps elderly users spot scam SMS, fake messages, and dodgy links. Built as an end-to-end exploration of consumer-grade Android, a hybrid AI inference pipeline (on-device classifier + server-side reasoning), and a family/guardian alert system.

This is a **portfolio project** — not production. The code is structured the way I'd ship it, but a few corners (real email/SMS delivery, FCM push, release signing, Play-Store-grade SMS policy compliance) are stubbed or deferred. See the [Status](#status) section.

## What it does

- **Paste a message, get a verdict.** SAFE / Be careful / Danger, in plain language, with reasons and a recommended next action.
- **Sender check.** If you paste a phone number, an SMS sender ID, or an email along with the message, ElderShield flags lookalikes (e.g. `VM-5BIBNK` masquerading as `VM-SBIBNK`), freemail impersonators (`hdfc.support@gmail.com`), and untrusted mobile numbers claiming to be banks.
- **URL scanner.** Pastes any link; checks for homoglyphs, suspicious TLDs, brand impersonation, URL shorteners, and optionally Google Safe Browsing.
- **Guardian alerts.** Link a family member with a 6-digit code; when ElderShield flags a dangerous scam, the guardian gets a system notification with a redacted summary. Pairs over a polling feed (FCM-ready, not wired).
- **Works offline.** A pure-Kotlin port of the server TF-IDF + Multinomial NB classifier runs on-device when the network is down.
- **Elder-friendly UX.** 1.4× type scale by default ("Elder Mode"), Text-to-Speech "Read aloud" on every result card, large targets, calm visual language.
- **Auth.** Email + password (bcrypt) and an alternate phone-OTP path, both issuing JWT sessions.

## Architecture

```
┌──────────────────────────────────────────────────────────────────┐
│                       ANDROID APP (Kotlin)                        │
│  Compose · Material 3 · Hilt · Retrofit · Room                    │
│                                                                    │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────────────┐    │
│  │  UI screens  │  │  ViewModels  │  │   Use-cases / Repos  │    │
│  └──────────────┘  └──────────────┘  └──────────────────────┘    │
│            │                                  │                   │
│            ▼                                  ▼                   │
│  ┌──────────────────┐               ┌──────────────────────┐     │
│  │ On-device        │               │ AuthInterceptor      │     │
│  │ classifier (TF-  │               │ + EncryptedShared    │     │
│  │ IDF + NB, pure   │               │   Preferences JWT    │     │
│  │ Kotlin)          │               │                      │     │
│  └──────────────────┘               └──────────────────────┘     │
└────────────────────────────────────────────┬─────────────────────┘
                                             │  HTTPS + Bearer JWT
                                             ▼
┌──────────────────────────────────────────────────────────────────┐
│                  BACKEND (FastAPI + scikit-learn)                 │
│                                                                    │
│  /auth   /detect   /check-url   /guardian/*                        │
│       │       │           │             │                          │
│       ▼       ▼           ▼             ▼                          │
│  ┌────────┐ ┌────────────────────┐ ┌──────────────────────┐       │
│  │ JWT +  │ │   Reasoner         │ │  Pairing / Alerts    │       │
│  │ bcrypt │ │  ┌──────────────┐  │ │  (in-memory codes,   │       │
│  │ + OTP  │ │  │ TF-IDF + NB  │  │ │   SQLite alerts,     │       │
│  │ store  │ │  │ (sklearn)    │  │ │   polling feed,      │       │
│  └────────┘ │  └──────────────┘  │ │   Notifier fan-out)  │       │
│             │  ┌──────────────┐  │ └──────────────────────┘       │
│             │  │ Sender verify│  │                                 │
│             │  │ (DLT IDs,    │  │                                 │
│             │  │  confusables)│  │                                 │
│             │  └──────────────┘  │                                 │
│             │  ┌──────────────┐  │                                 │
│             │  │ LLM provider │──┼─► Gemini / OpenAI / NullProvider │
│             │  │  (pluggable) │  │                                 │
│             │  └──────────────┘  │                                 │
│             └────────────────────┘                                 │
│                                                                    │
│  SQLite (users · messages · alerts · guardian_links · pair_codes) │
└──────────────────────────────────────────────────────────────────┘
```

### The fusion idea

A scam detector that uses only the SMS Spam Collection model is weak — banking phishing isn't well covered by that dataset. ElderShield fuses three signals before showing a verdict:

1. **TF-IDF + Multinomial NB** — fast, deterministic, ~97% on its training set, weak elsewhere.
2. **Sender verification** — DLT sender IDs, lookalike detection via Levenshtein on a confusable-canonicalized form (`5BIBNK` collapses to the same canonical key as `SBIBNK`), freemail-impersonator gating, and an "untrusted mobile claiming bank" rule.
3. **LLM reasoning** — a tightly-prompted Gemini Flash / OpenAI call that returns structured `{reasons[], safe_action, manipulation_detected}`. Defaults to a `NullProvider` if no API key is configured so the pipeline still works.

The Reasoner combines these with two safety rules:

- An LLM or sender signal can only **escalate** risk (SAFE → SUSPICIOUS → SCAM), never de-escalate. A `verified` sender + low-confidence-SAFE classifier is the only exception: confidence-banded SUSPICIOUS gets pulled back to SAFE.
- `untrusted_mobile` only escalates if the message contains banking-intent keywords. A normal mobile-to-mobile text from "mom" never triggers a false positive.

### On-device classifier

Rather than ship TFLite for a sparse-vector model, the trained sklearn pipeline is exported to a single 347 KB JSON file. A pure-Kotlin port computes the identical TF-IDF + Multinomial NB score. `backend/scripts/verify_export.py` runs the same input through both sklearn and a Python re-implementation of the Kotlin code; 8/8 of the test cases match to 3 decimal places.

The on-device path is the offline fallback. When the backend isn't reachable, the result card shows an amber "Offline scan" chip and a more cautious `safe_action`.

## Tech stack

**Android**
- Kotlin 2.1, Jetpack Compose, Material 3
- Hilt for DI, Retrofit + OkHttp + kotlinx-serialization for networking
- Room for scan history and notification inbox
- EncryptedSharedPreferences for the JWT session
- DataStore for user prefs (Elder Mode, seen-onboarding)
- Min SDK 26 · Target SDK 35

**Backend**
- FastAPI + uvicorn
- Pydantic v2 schemas
- scikit-learn 1.5 (TF-IDF + MultinomialNB)
- PyJWT, passlib[bcrypt], httpx
- Optional: google-generativeai, openai
- SQLite

**Both**
- Architecture: Clean-ish split between domain/data/UI layers on Android, services/routers/models on the backend
- Auth: bcrypt-hashed passwords, 7-day JWTs, single-use password reset tokens

## Project structure

```
.
├── backend/                   # FastAPI app
│   ├── app/
│   │   ├── core/              # config, security (JWT, bcrypt, OTP hashing)
│   │   ├── dependencies/      # FastAPI deps (current user)
│   │   ├── models/            # SQLite models + classifier
│   │   ├── schemas/           # Pydantic v2
│   │   ├── routers/           # auth · detection · url_check · guardian · alerts
│   │   └── services/
│   │       ├── ai/            # Reasoner, prompts, LLM providers, redaction
│   │       ├── auth/          # OTP service
│   │       ├── guardian/      # Pairing, alert dispatch
│   │       ├── notify/        # Notifier abstraction (console/email/sms)
│   │       ├── sender_verify/ # Parser, registry, confusables, verifier
│   │       └── url_check/     # Parser, heuristics, Safe Browsing
│   ├── scripts/
│   │   ├── export_classifier.py   # sklearn → JSON
│   │   └── verify_export.py       # head-to-head check
│   ├── requirements.txt
│   └── run.py
│
├── mobile/                    # Android app
│   └── app/src/main/kotlin/com/eldershield/ai/
│       ├── core/              # Result, network helpers, notification channels
│       ├── data/
│       │   ├── local/         # Room, EncryptedSharedPreferences, DataStore
│       │   ├── ml/            # OnDeviceClassifier (pure Kotlin TF-IDF/NB)
│       │   ├── remote/        # Retrofit DTOs + APIs
│       │   └── repository/    # Repository impls
│       ├── domain/            # Models, repository interfaces, use-cases
│       ├── di/                # Hilt modules
│       └── ui/                # Compose screens + ViewModels
│           ├── auth/          # Login, Register, Forgot/Reset password
│           ├── onboarding/    # Welcome, pager slides, phone OTP path
│           ├── splash/        # Brand splash with auto-route
│           ├── scan/          # Paste-a-message scanner
│           ├── url_check/     # Paste-a-link scanner
│           ├── guardian/      # Hub, add/link, alerts feed
│           ├── history/       # Searchable scan history
│           ├── notifications/ # Persistent inbox
│           ├── settings/      # Elder Mode, system notif, sign out
│           ├── help/          # FAQ + About
│           └── navigation/    # Destinations + NavGraph
│
├── data/                      # SMS Spam Collection dataset (NIST/UCI)
├── start_backend.ps1          # Detects LAN IP, starts uvicorn bound to 0.0.0.0
├── build_apk.ps1              # Rebuilds the debug APK to project root
├── TESTING.md                 # Hand-test scripts
└── README.md
```

## Getting it running

### Backend

```bash
cd backend
python -m venv ../.venv
../.venv/Scripts/activate     # on macOS/Linux: source ../.venv/bin/activate
pip install -r requirements.txt
python run.py
```

The first launch trains the classifier from `data/SMSSpamCollection`, saves it to `scam_detection_model.pkl`, and starts FastAPI on `http://localhost:8000`. Visit `http://localhost:8000/docs` for the Swagger UI.

Optional — configure an LLM provider for richer reasoning:

```bash
cp .env.example .env
# edit .env: set LLM_PROVIDER=gemini and GEMINI_API_KEY=... (free at aistudio.google.com)
```

Without a key, the pipeline runs deterministic stub copy via `NullProvider` and everything still works.

### Android

Open `mobile/` in Android Studio Ladybug or later. Let Gradle sync. Pick a Pixel 6 emulator (API 34+), hit Run.

Default `BASE_URL` in debug builds is `http://10.0.2.2:8000/` — the emulator's host loopback.

For testing on a real phone, see `TESTING.md` — short version: run `start_backend.ps1` to bind the backend to your LAN IP, edit `mobile/local.properties` with that URL, and run `build_apk.ps1`.

## Status

This is **beta-quality**. The structure is production-shaped, the code is reasonably maintained, but several things are deliberately stubbed because they need external accounts or paid services I didn't want to commit to for a portfolio piece:

| Component | What ships | What's missing |
|---|---|---|
| Email/SMS guardian alerts | `Notifier` interface with `Console`/`Email`/`Sms` dispatchers; mocks log to stdout | SendGrid/Twilio integration |
| Push notifications | Polling (15s) with system-tray notifications via `NotificationCompat` | FCM (needs Firebase project) |
| Encrypted local DB | Plain Room (history & notifications stay on-device, excluded from backup) | SQLCipher |
| Release signing | Debug keystore | Real signing config + R8 verified pass |
| Crash reporting | None | Sentry or Crashlytics |
| Onboarding | English only | i18n strings |
| SMS auto-scan | Not implemented (deliberate — see Play policy on `READ_SMS`) | Notification Listener as the more general alternative |

## What I'd do differently next time

- Move scam DB / sender registry out of code into a remote-fetched JSON, with daily refresh.
- Build the on-device classifier as a Kotlin Multiplatform module so the iOS version can share it.
- Bake real email + SMS dispatchers behind the `Notifier` interface and drive selection via env, so beta and prod differ only in config.
- Add an Espresso end-to-end test that walks Welcome → Register → Scan and asserts on result card content.

## License

MIT — see [LICENSE](LICENSE).
