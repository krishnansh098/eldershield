# ElderShield — Beta Testing Guide

You have:
- `ElderShield-beta.apk` — the installable Android app (debug-signed)
- `start_backend.ps1` — launches the API the app talks to
- `build_apk.ps1` — rebuilds the APK after changing `mobile\local.properties`

## TL;DR — fastest path to "working on my phone"

1. **Start the backend, with ngrok** (one terminal):
   ```powershell
   .\start_backend.ps1 -Ngrok
   ```
   It prints something like `ngrok URL: https://abc123.ngrok-free.app/`

2. **Edit `mobile\local.properties`** (create from `local.properties.example` if it doesn't exist):
   ```
   ELDERSHIELD_BASE_URL_DEV=https://abc123.ngrok-free.app/
   ```

3. **Rebuild the APK:**
   ```powershell
   .\build_apk.ps1
   ```

4. **Install on your phone** (USB cable + USB debugging enabled):
   ```powershell
   . .\_build_env.ps1
   adb install -r ElderShield-beta.apk
   ```
   …or email the `.apk` to yourself, open it on the phone, tap *Install*.

5. **Open ElderShield → Get started → Create account.** That's it.

## If you don't have ngrok

Same WiFi as your laptop will work too:

1. Run `.\start_backend.ps1` (no `-Ngrok`)
2. It prints `LAN (phone): http://192.168.x.y:8000/`
3. Set that in `mobile\local.properties` → `ELDERSHIELD_BASE_URL_DEV`
4. `.\build_apk.ps1` → install
5. Make sure your laptop's firewall allows inbound on port 8000 (Windows Defender will prompt the first time)

## What to test

### Flow 1 — Onboarding + account
- See the 3-slide onboarding swipe on first install
- Tap *Create account* → enter your email + 8+ char password → land on Home
- Sign out from Settings → see Welcome again
- Sign back in via *Sign in*

### Flow 2 — Forgot password
- *Sign in* → *Forgot password?*
- Enter your email → see "Check your email"
- Get the dev reset token from the backend terminal:
  ```
  === DEV PASSWORD RESET token for you@email: <TOKEN> (valid 1800s) ===
  ```
- Tap *I have a code* → paste the token + new password → land on Home

### Flow 3 — Scan a message
- Home → *Check a message* → paste:
  ```
  URGENT: Your SBI account is blocked. Share OTP 472819 to reactivate.
  ```
  With From = `VM-5BIBNK` → expect **SCAM**, "Pretending to be State Bank of India" chip
- Try with no sender → expect SUSPICIOUS or SCAM with classifier-only reasoning
- Try with `hdfc.support@gmail.com` as From → expect **SCAM**, "Free email pretending to be HDFC"

### Flow 4 — Check a link
- Home → *Check a link*
- `http://0nlinesbi.sbi/login` → DANGER (homoglyph)
- `https://www.onlinesbi.sbi/` → SAFE, "Real State Bank of India website"
- `https://bit.ly/anything` → SUSPICIOUS (shortener)

### Flow 5 — Guardian (needs 2 accounts)
- Sign in as account A → Settings → Guardians → *Add a guardian* → write down the 6-digit code
- Sign out → sign in as account B (different email) → Settings → Guardians → *Link with a code* → enter the code
- See A in "I'm protecting"; see B in A's "My guardians"
- Sign back in as A → run a dangerous scan (Flow 3) → notification fans out to B
- Sign in as B → Settings → Notifications → see the alert with redacted body
- B taps *Got it* on the alert card

### Flow 6 — Offline mode
- Turn airplane mode ON on your phone
- Home → *Check a message* → paste any scammy text → after ~15s timeout, see the **"Offline scan"** amber chip
- Turn airplane mode OFF → same text → online verdict with sender verify + reasoning

### Flow 7 — History + Notifications
- Home → recent activity card shows latest 3 scans → tap to open History
- Search the history, filter by Safe / Be careful / Danger
- Settings → Notifications → see the inbox (only populated on the guardian side)

### Flow 8 — Accessibility
- Settings → toggle Elder Mode OFF → all type shrinks ~17%
- Scan result card → *Read aloud* → device reads the verdict + reasons aloud

## What's NOT in this beta

- Real email delivery (reset tokens print to backend terminal)
- Real SMS delivery (mock dispatcher logs only)
- Firebase Cloud Messaging (we use a 15-sec polling loop + local system notifications)
- Encrypted local DB (Room is plain — promote to SQLCipher before Play prod)
- Crashlytics / Sentry hookup
- App icon adaptive monochrome (it's the colored shield for now)

## Resetting

To wipe everything and start fresh:

```powershell
# Backend DB:
del backend\scam_detection.db

# App data on the phone:
adb shell pm clear com.eldershield.ai.debug
```

Then `.\start_backend.ps1` and reinstall / relaunch the app.
