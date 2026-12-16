# Car Assistant (Android Auto)

A custom Android Auto companion app built with the **Android for Cars App Library (`androidx.car.app`)** and **Kotlin**. Designed as a driving-safe in-car assistant for spoken drive briefings, Gemini-powered voice Q&A, one-tap home navigation, and smart home quick actions—without requiring a dedicated home server or Home Assistant instance.

---

## Features

- **Spoken Drive Briefing (`PaneTemplate` + `TextToSpeech`)**
  - Automatically reads your drive summary on startup (home ETA, weather status, and your next calendar event within 24 hours).
  - Includes a top-right **Replay** action to re-trigger the spoken brief at any time.
- **Voice Q&A with Gemini (`TalkActivity` + OkHttp)**
  - Tapping **Talk** posts a high-priority phone notification (`PendingIntent`) to safely launch speech recognition (`RecognizerIntent.ACTION_RECOGNIZE_SPEECH`) without triggering Android background activity-start restrictions.
  - Sends your spoken question to the Gemini API (`gemini-3.8-flash` with `thinkingBudget = 0` for fast ~1–2s replies) and speaks the 1–2 sentence response aloud in the car.
- **One-Tap Home Navigation (`CarContext.ACTION_NAVIGATE`)**
  - **Take Me Home** launches turn-by-turn Google Maps navigation directly on the car head unit using coordinates or an address configured locally in `local.properties`.
- **Smart Home Quick Triggers (`ListTemplate`)**
  - **Home & Nav** lists quick controls for smart plugs, lights, and arrival routines (e.g., laptop charger smart plug, office light, AC smart plug, ground lights) with spoken feedback and phone fallback handling.

---

## Privacy & Safety Design

- **No Messaging Access:** Never reads, accesses, or speaks WhatsApp or SMS messages aloud.
- **Secrets Kept Local:** Your Gemini API key and home coordinates live exclusively in `local.properties` (ignored by Git) and are injected at build time via `BuildConfig`.
- **Driver-First UI:** Uses distraction-optimized Android Auto templates (`PaneTemplate` and `ListTemplate`) with concise 1–2 sentence audio responses.
- **Test Safely:** Always validate changes on the Android Auto Desktop Head Unit (DHU) or in a parked vehicle—never interact with phone prompts while driving.

---

## Tech Stack

- **Language:** Kotlin (JVM 17)
- **Android SDK:** Compile / Target SDK 35, Min SDK 29
- **Car Library:** `androidx.car.app:app:1.7.0` (`IOT` category `CarAppService`)
- **Networking & Async:** `OkHttp 4.12.0`, Kotlin Coroutines (`kotlinx-coroutines-android`)
- **AI & Speech:** Gemini REST API (`generateContent`), Android `TextToSpeech`, `RecognizerIntent`

---

## Setup & Build

1. **Clone the repository:**
   ```bash
   git clone https://github.com/sumitrmalik/car-assistant.git
   cd car-assistant
   ```

2. **Configure local secrets:**
   Copy `local.properties.example` to `local.properties` in the project root and add your own values (never commit `local.properties`):
   ```properties
   GEMINI_API_KEY=your_google_ai_studio_api_key
   HOME_NAV_QUERY=XX.XXXXXX,YY.YYYYYY
   ```

3. **Open & Build in Android Studio:**
   - Open `car-assistant/` in Android Studio (JDK 17+, Android SDK 35).
   - Click **Sync Now** to sync Gradle dependencies.
   - Connect your Android phone via USB debugging and click **Run (`▶`)** to install `app`.
   - On your phone, grant **Notifications**, **Microphone**, and **Calendar** permissions to **Car Assistant**.

---

## Testing with Desktop Head Unit (DHU)

1. Forward the Android Auto port via ADB:
   ```bash
   adb forward tcp:5277 tcp:5277
   ```
2. Start the Android Auto Desktop Head Unit (`desktop-head-unit.exe`) from your Android SDK `extras/google/auto` folder.
3. Open **Car Assistant** from the app launcher on the DHU screen.