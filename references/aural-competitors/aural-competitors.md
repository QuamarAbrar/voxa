# Aural Competitor Research
Voice-first personal assistant for Android  
Generated: 2026-11-29

Focus: products similar in shape (voice primary, phone control, multi-turn dialogue, and/or privacy/on-device). GitHub and open-source projects listed first where feature overlap is strongest.

---

## Tier 1 — Closest direct competitors

### 1. Sanna
- **Repo:** https://github.com/sannabotdev/sannabotapp
- **Why similar:** Explicitly “voice-first AI assistant for Android that actually controls your phone.” Wake word → STT → LLM → TTS, agent loop, device actions.
- **Shared features:** Voice-first flow, multi-step agent reasoning, messaging/email, schedules, notifications, hands-free use (driving mode).
- **Unique features:**
  - Android Accessibility UI automation (works even when apps have no API)
  - Learns app-specific UI flows over time
  - Markdown skills (SKILL.md) + editable SOUL personality
  - Background sub-agents for schedules and notifications
  - No own backend (BYO OpenAI/Claude keys); React Native + Kotlin

### 2. Dicio
- **Repo:** https://github.com/DicioTeam/dicio-android (~1.6k stars, GPL-3.0)
- **Why similar:** Mature FOSS Android voice assistant; on-device by design; skills; wake word; can be set as default assistant.
- **Shared features:** Wake word (“Hey Dicio”), Vosk STT, on-device interpretation, timers/alarms, open apps, calls, notifications, flashlight, media, multi-language.
- **Unique features:**
  - Fully on-device skill engine (privacy by design)
  - OpenWakeWord integration
  - Broad language pack (many EU languages)
  - Skill + graphical feedback model (speech and UI cards)
  - Strong F-Droid / privacy community positioning
- **Gap vs Aural vision:** Weaker multi-step LLM agent and deep app automation (e.g. limited messaging/email via pure voice).

### 3. FoneClaw
- **Repo:** https://github.com/FoneClaw-AI/foneclaw-android
- **Why similar:** “AI agent that actually controls your Android phone” — 120+ voice actions, Accessibility, natural language.
- **Shared features:** Voice commands → real device actions, mail, maps, SMS, calendar, settings, multi-step tasks.
- **Unique features:**
  - Risk-graded tool policy (read-only auto; send/delete needs confirm)
  - Community Skills + installable plugin APKs
  - Workflow templates (record once, replay without LLM)
  - Transparent tool logs and approval UI
  - Multilingual product surface

### 4. Vela / EdgeMind
- **Repo:** https://github.com/IgnacioLD/edgemind (GPL-3.0)
- **Why similar:** Privacy-first on-device Android voice assistant; tool calling; can replace system assistant.
- **Shared features:** Speak → answer or act (timer, calendar, music, contacts, flashlight, volume, open app, web search).
- **Unique features:**
  - Gemma 4 on-device with native audio in (no separate cloud STT step)
  - No account, no telemetry, no cloud for core path
  - Registers as VoiceInteractionService (default assistant gesture)
  - GPU-oriented on-device inference
- **Gap:** Always-on listening not shipped; push-to-talk / assist gesture only.

### 5. OpenPaw
- **Repo:** https://github.com/Hamido212/OpenPaw
- **Why similar:** Voice-first agent that reads the screen and taps through apps via Accessibility.
- **Shared features:** Speak a request → open apps, send WhatsApp, timers, Spotify-style flows.
- **Unique features:**
  - Floating bubble overlay from any screen
  - Uses native Android SpeechRecognizer + offline TTS
  - Explicit “works while another app is in the foreground”

### 6. DeVA
- **Repo:** https://github.com/Devanshupardeshi/DeVA
- **Why similar:** Voice + visual UI automation: “operates your phone for you.”
- **Shared features:** Natural language → open Messages, type, send, control arbitrary apps without per-app APIs.
- **Unique features:**
  - Any-app control via visual/Accessibility automation (not just intent APIs)
  - Positioned as “phone operator,” not chat bubble

### 7. Aria
- **Repo:** https://github.com/BigWizard94/aria-voice-assistant
- **Why similar:** Explicit Google Assistant replacement; offline STT; default digital assistant.
- **Shared features:** Offline speech (Vosk), no Google account, works on low-end / Android Go, set as default assistant.
- **Unique features:**
  - Optimized for 1–2 GB RAM / Android Go
  - Strong “no cloud speech” privacy claim
  - Android 8.0+ coverage focus

### 8. Naomi (Personal-AI-Assistant)
- **Repo:** https://github.com/mukeshchandu/Personal-AI-Assistant
- **Why similar:** Always-on, offline-first phone control + optional cloud brain.
- **Shared features:** Wake word, timers, calls, WhatsApp, SMS, music, maps, notes, Wi-Fi/Bluetooth, open app — many offline.
- **Unique features:**
  - Keyword router on-device for common commands (fast, offline)
  - Cloud (e.g. Groq) only when needed; optional fully on-device LLM fallback
  - Voice-profile style “responds only to your voice” framing

### 9. Jarvis (chrisgwynne/Jarvis)
- **Repo:** https://github.com/chrisgwynne/Jarvis
- **Why similar:** Persistent foreground service, wake word, device control, multi-turn, smart home lean.
- **Shared features:** Wake word, STT/TTS, calls/SMS, device settings, calendar, navigation, tools suite.
- **Unique features:**
  - Barge-in with intent classification (urgent / correction / continuation)
  - Speaker recognition + per-speaker permissions
  - Piper ONNX TTS; Home Assistant vocabulary biasing
  - Proactive suggestions + large tool catalog (40+)

### 10. Kenji (Assistant-AI-Code)
- **Repo:** https://github.com/001kenji/Assistant-AI-Code
- **Why similar:** Wake-word assistant that does real phone actions, not only Q&A.
- **Shared features:** Calls, WhatsApp, settings, navigation, floating UI, session context.
- **Unique features:**
  - On-device semantic intent classifier (ONNX + MiniLM) decides actions without cloud LLM
  - Cloud LLM only for open Q&A
  - Floating glassmorphic bubble UI
  - “Understood but not built yet” logging for missing skills

### 11. Yunto
- **Repo:** https://github.com/lovisschmidt/yunto
- **Why similar:** Voice-first companion for hands-free use while moving.
- **Shared features:** Hands-free talk, BYO keys, local conversation storage, STT → LLM → TTS.
- **Unique features:**
  - Headphone-button capture model (press to talk / press to send)
  - Explicitly no backend / model-agnostic
  - Designed for cycling/walking/commuting more than deep OS automation

---

## Tier 2 — Commercial / platform incumbents

| Product | Similarity | Unique vs Aural |
|--------|------------|-----------------|
| Google Gemini | Default Android assistant (replaced Assistant in 2026) | Deep system integration, Gemini Live, Gmail/Calendar/Docs, “Hey Google” hardware path |
| Samsung Bixby | Device control on Galaxy | Deep One UI / settings control; often paired with Gemini |
| Amazon Alexa | Voice + routines + smart home | Best smart-home ecosystem; weaker as pure phone OS controller |
| ChatGPT / Claude apps | Strong voice conversation | Excellent dialogue; weak as default system assistant / deep Accessibility control |
| Proton Lumo | Privacy-oriented assistant client | Privacy brand + polished app; less of an open “control any app” agent |

These win on distribution and integrations, not on open, inspectable, local-first phone agency.

---

## Tier 3 — Related OSS (partial overlap / building blocks)

| Project | Repo | Role vs Aural |
|--------|------|----------------|
| Sapphire | https://github.com/hikari-tadashi/Sapphire | FOSS Assistant replacement + STT/TTS services; framework-style |
| LocalAssistant | https://github.com/smoluu/LocalAssistant | 100% local STT→LLM→TTS; user-recorded wake phrases; overlay |
| NOVA | https://github.com/Aniketsingh2104/NOVA | Fully offline stack built in-house (wake/STT/NLU/TTS); Accessibility + PC/Home Assistant |
| OpenVoiceOS / Mycroft | https://github.com/OpenVoiceOS , https://github.com/MycroftAI/Mycroft-Android | Skills/privacy voice platform; mainly Linux/Pi; Android often a client |
| Leon | https://github.com/leon-ai/leon (~17k stars) | Self-hosted personal assistant (server + skills); not native Android-first |
| Droid | https://droid.withaster.dev/ | On-phone agent controlled via chat (WhatsApp/Telegram etc.); approval before risky acts |
| Opedrgent | https://github.com/HaohanHe/Opedrgent | Local-first agent; Sherpa-ONNX ASR; barge-in / interview mode |
| ai-assistant-android | https://github.com/souravanand001/ai-assistant-android | Compose + on-device ML + encrypted history + screen read |
| sherpa-onnx | https://github.com/k2-fsa/sherpa-onnx | Not a product competitor — critical STT/TTS/VAD building block many apps use |
| openWakeWord ports | e.g. https://github.com/msnilsen/openwakeword-android | Wake-word libraries, not full assistants |
| LibreWakeWord | https://github.com/w1b/LibreWakeWord | Hardware DSP wake words (incl. GrapheneOS); triggers other apps |

---

## Competitive pattern

Almost every close rival converges on this stack:

1. Wake word (OpenWakeWord / custom / system assist gesture)
2. STT (Vosk, Sherpa-ONNX, system recognizer, or native audio→LLM)
3. Brain (cloud LLM or on-device Gemma/Qwen)
4. Actions (Intents + Accessibility Service)
5. TTS (system, Piper, Sherpa/VITS)
6. Privacy story (on-device, BYOK, no mandatory account)

### Differentiation axes

| Axis | Who leads today |
|------|-----------------|
| Pure FOSS + polished daily use | Dicio |
| Agent that operates arbitrary apps | Sanna, FoneClaw, OpenPaw, DeVA |
| Fully local model (no cloud STT) | Vela, LocalAssistant, NOVA |
| Safety / approval before side effects | FoneClaw, Droid |
| Low-end / de-Google | Aria, Dicio |
| Barge-in + speaker ID | chrisgwynne/Jarvis |
| Default system assistant slot | Gemini (closed); Dicio / Vela / Aria (open attempts) |

---

## Practical takeaway for Aural

- **Closest product twins on GitHub:** Sanna, FoneClaw, OpenPaw/DeVA (agent + Accessibility), and Dicio (mature FOSS assistant).
- **Closest privacy/on-device twins:** Vela, Aria, LocalAssistant, NOVA.
- **Must-beat incumbent:** Gemini (distribution + system hooks).
- **Building blocks to reuse, not compete with:** sherpa-onnx, openWakeWord, Accessibility Service patterns from Sanna/FoneClaw.
