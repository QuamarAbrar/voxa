# Voxa — overlay UI prototype

Voxa is a native Kotlin / Jetpack Compose Android prototype. Open this folder in Antigravity. The two supplied ZIPs remain unchanged; their contents are under `references/`.

## Build and run

Install JDK 17 and Android SDK 35, then run `./gradlew assembleDebug`. Install `app/build/outputs/apk/debug/app-debug.apk` on an Android 8.0+ device or emulator. Run the instrumentation suite with `./gradlew connectedDebugAndroidTest`.

## Try the app

The main screen offers Morning plan, Focus timer, and a Quick answer as local samples. Tap the orb to start the morning plan, or tap a suggested prompt. Voxa shows simulated listening and thinking before presenting a response. Check plan steps, use the follow-up pills or tap the orb to refine the response, and try another prompt at any time. The timer is a preview with no alarm. No microphone, backend or persistent data is involved.

## Try the overlay

1. Open **Developer preview** from the main screen, grant **Display over other apps**, and pick Morning plan, Focus timer, Quick answer, or Screen cue.
2. Tap **Simulate “Hey Voxa” over Home**. A decorative droplet touches an invisible water plane and swells into a crystal-like orb. The replay icon restarts it. **Show sample** and dismiss work immediately. The trigger and thinking state are simulated; no microphone is active.
3. Use the floating **Answer**, **Cue**, **Plan**, and **Timer** controls to switch mock responses. Try the contextual follow-up pills: they update the current answer, example cue or task card in place. Check off plan items or run the preview timer.
4. Use the down arrow to collapse, the up arrow to reopen, or × to dismiss the overlay. The example cue disappears on collapse and dismissal.

The screen cue is a decorative marker at a fixed example screen position. It does not read the screen, identify controls, or point to a real detected target; the two follow-ups move it between sample positions. The marker is a separate non-touchable window, so the underlying app can remain usable.

The responses are typed mock data. The simulated spoken answer is text only; no audio plays. The timer does not set an alarm, and plan changes are not saved. There is no wake-word detection, speech recognition, audio playback, live model, backend, or external action. The previous full-screen demo remains accessible from setup.

## Material and constraints

The orb is a continuously reshaped vector with translucent highlights suggesting glass; it does **not** capture or refract pixels from other apps. Its separate full-screen visual window is non-touchable, with opacity kept below Android’s overlay touch-through threshold; the compact controls remain available while it plays. When Android animations are disabled, a still orb replaces the moving sequence. Protected screens may hide overlays, and apps can impose their own security restrictions. The floating response controls use tinted surfaces, not real cross-window blur, and are positioned above navigation/gesture insets on supported devices. Device performance, navigation modes, accessibility services, lock-screen and OEM behavior still need physical-device testing.

Visual reference: LazyInterface’s Dribbble shot “Ai app design” informed the orb’s pastel crystal light and material, not copied assets. Recent.design’s Agentic Toast Notifications and Inception AI Thinking States informed compact state transitions; Arcfront informed color and light. The extracted research and original archives remain in this folder. Colab is not needed for this mock UI.
