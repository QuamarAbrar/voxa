# Android hackathon architecture and action map

This is a proposed architecture, not a working application or a guarantee of permissions, offline support or safety. Product sources and Android documentation are linked by IDs in `../sources.csv`. Research as of 2026-11-28.

## Feasible MVP

1. Foreground, explicitly started push-to-talk captures audio with microphone permission and a visible listening state. Do not assume third-party always-on wake word, locked-device control or background microphone access: Android restricts background foreground-service starts and while-in-use microphone permissions (S24–S25).
2. **Online input:** choose either the user-installed Wispr Flow bubble in a text field, or a separately authorized Wispr Voice Interface API integration (S18–S19). They are different integration paths; do not assume the consumer app itself supplies a developer SDK or autonomous control. Keep long-lived keys on a trusted backend and check current access, pricing, data handling and latency.
3. **Offline input:** Wispr Android explicitly says it needs internet (S18). Independently feature-detect Android on-device recognition (`isOnDeviceRecognitionAvailable` / `createOnDeviceSpeechRecognizer`), check relevant language support/downloads, and test airplane mode on each target phone (S20). Default SpeechRecognizer can send audio remotely; it is not an offline guarantee. Its docs caution against continuous recognition; destroy resources when finished.
4. Feed recognized text and limited relevant context into an intent/slot parser. For an offline MVP use a deliberately bounded local parser and local data store. A cloud model is not an offline fallback. Show or speak exactly what can and cannot work in each mode.
5. Orchestrator validates slots, account, permissions and risk. A tool adapter returns structured results with `requested`, `in_progress`, `confirmed`, `failed` or `unknown`; speech and allowlisted UI components are produced from that state. Do not let generated content trigger a side effect by itself.
6. Prefer Android TextToSpeech with installed offline voices **only after testing availability**; otherwise state audio output is unavailable and offer an alternative. Optional visual components include text labels and accessible controls.

## Action mapping

| Request | Practical path | Confirmation and constraint |
|---|---|---|
| Set local reminder | App-owned local persistence and a tested local scheduling implementation | Persist and verify before saying set; alarm permission, Doze and reboot handling depend on chosen API and OS. Not verified as implemented. |
| Add calendar event | `ACTION_INSERT` with `CalendarContract.Events.CONTENT_URI`, begin/end/title (S22–S23) | External app presents a draft. Handoff is not proof of save or invite. Direct provider access requires the relevant permissions. |
| Draft message | Appropriate SMS share/compose intent when a compatible handler exists (S23) | Show recipient and text, obtain approval; do not claim sent from launch. Provider or app-specific APIs have separate permissions/terms. |
| Make a call | `ACTION_DIAL` handoff (S23) | A dialer view is not a completed call; no blanket claim about lock screen behavior. |
| Torch | Device camera/torch API when hardware is available, with state callback | Check camera access and conflicts; say on only after observed state. Test on targets. |
| System setting | Appropriate Settings intent or supported system API | Some settings cannot be changed by a normal app. Opening settings is a handoff, not a successful change. |
| Third-party app | Supported intents, deep links or official integrations | Scope and permissions vary; there is no universal API for control. Avoid covert or policy-violating accessibility automation. |
| App Actions | Expose supported app capability to Google Assistant using built-in intents (S21) | This integrates your app with Google Assistant; it does not grant your agent unrestricted control of all apps. |

## State and privacy

- For multi-step requests, track each step separately; a reminder can be saved while a message remains a draft. Ask approval for an exact external message, purchase or destructive selection.
- On timeout, mark outcome unknown and inspect state before retrying non-idempotent actions. Never hide failures, duplicate sends or represent a launched activity as a receipt.
- Store minimum data locally; use encryption, retention/deletion controls and explicit choices about cloud processing. Never record without the right consent, never collect secrets. Do not claim that speech is always faster or safe while driving: test safety, support eyes-free flow and follow local laws.
- Before a demo, test microphone denied, no internet, missing offline model, no intent handler, canceled external UI, time zone/DST, lock state, interruption, TalkBack and reduced motion. Verify supported device, OS, target SDK, app store policy and actual permissions.
