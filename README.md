# Car Assistant (Android Auto, Option B)

Personal Android Auto companion app for Google Home controls. No home server. No Home Assistant token.

## Scope now
- Android Auto app category: **IOT** (car templates).
- Controls (all tap-to-confirm): Office light, mobile charger, AC smart plug, Ground lights, Smart fan.
- Planned: heading-home prompt (3 km, ask first), Take me home (Maps), drive brief (time to home + weather), one-tap Google Assistant/Gemini, driver display card.

## Safety rules
- Car tap only changes car screen. House changes only after explicit confirm tap.
- No WhatsApp/SMS read aloud. No home address on driver display.
- Test on Desktop Head Unit first, then in parked car. Never while driving.

## Build
1. Open `car-assistant/` in Android Studio (JDK 17+, Android SDK 34).
2. Sync Gradle.
3. Run `app` on Samsung S24+.

## DHU test
```bash
adb forward tcp:5277 tcp:5277
# start DHU from Android Auto desktop-head-unit
```
Then open Android Auto and select **Car Assistant**.
