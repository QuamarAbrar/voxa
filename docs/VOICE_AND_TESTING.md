# Voice & Testing Guide

## 1. Testing Voxa With Live Voice

### Physical Android Device
1. Install the debug APK (`adb install -r app/build/outputs/apk/debug/app-debug.apk`).
2. Tap the **mic icon** on the left side of the *"Ask Voxa or tap mic…"* bar.
3. Grant **Microphone (`RECORD_AUDIO`)** permission when prompted.
4. Speak a natural request or command:
   - *"Plan my morning"*
   - *"Start a 15 minute focus timer"*
   - *"Compare tea or coffee right now"*
   - *"Open Settings"*
5. Voxa displays live partial speech recognition, routes/executes the request, and speaks `spokenSummary` aloud via Android `TextToSpeech`.

### Android Emulator (`VoxaPreview`)
1. Ensure the emulator was started **without** `-no-audio` (host audio enabled).
2. Open Emulator **Extended Controls (`⋯`) → Microphone**.
3. Enable **"Virtual microphone uses host audio input"** and grant macOS microphone permission to the emulator if prompted.
4. Tap the mic icon inside Voxa and speak into your Mac's microphone.

---

## 2. Automated Test Suites

### Backend Suite (`pytest` — 72 tests)
```bash
cd backend
.venv/bin/pytest -v
```
Includes:
- `tests/test_api.py` (6 tests): health/models, all 7 intents, agent step extraction, refine, ensemble selection, fuzzy typo routing.
- `tests/test_usability_ab.py` (59 tests): 56 natural utterances + edge cases (prompt injection, XSS, empty strings) and 3 A/B comparisons (fuzzy vs exact router, ensemble vs weak model, cold vs warm cache).
- `tests/test_security.py` (7 tests): security headers, CORS blocking, oversized payloads (`413`/`422`), bearer token auth (`401`/`200`), rate limiting (`429`), SSRF scheme rejection, and prompt-injection delimiter framing.

### Android JVM Unit Suite (`24` test methods)
```bash
./gradlew assembleDebug testDebugUnitTest
```
Includes:
- `UsabilityAndRoutingTest` (62 assertions across 35 intent cases, 20 `AgentCommands` checks, 7 `ConnectionsStore.resolve` DSA checks).
- `SecurityHardeningTest` (backend URL validation, USSD/MMI blocking, dangerous URI scheme rejection, sensitive tap detection).
- `AgentCommandsTest`, `GameRulesTest`, and `IntentRouterTest`.
