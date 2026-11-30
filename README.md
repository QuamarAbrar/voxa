# Voxa — Voice-First GenUI Android Assistant

Voxa is a native Android (**Kotlin + Jetpack Compose**) voice-first assistant paired with an **open-source FastAPI multi-model backend** (Ollama, vLLM / llama.cpp, ensemble scoring, and deterministic rule fallback). Instead of plain chat bubbles, every request renders as the **exact interactive UI component** the intent calls for—backed by real on-device voice recognition, spoken feedback, and per-step consented device automation.

---

## Key Capabilities

- **Live Voice Input & Spoken Output (`VoxaVoice.kt`)**
  - On-device `SpeechRecognizer` with live partial transcripts, runtime `RECORD_AUDIO` permission flow, and `TextToSpeech` spoken summaries.
  - Tap the mic icon in the Ask bar or voice sheet to speak naturally; quick-pick starters remain available as fallback.
- **7 Strict GenUI Response Kinds (`VoxaContract.kt`, `VoxaStage.kt`)**
  - `QUICK_ANSWER`, `PLAN`, `COMPARISON`, `DRAFT`, `FOCUS_TIMER`, `SCREEN_GUIDE`, and `CLARIFY`.
  - Unknown or ambiguous utterances route safely to `CLARIFY` instead of hallucinating.
- **Open-Source Multi-Model Backend (`backend/`)**
  - Auto-discovers local **Ollama** (`qwen2.5:7b-instruct`, `llama3.1:8b`, `mistral:7b-instruct`, `gemma2:9b`) and **OpenAI-compatible** (`vLLM`, `llama.cpp`, `LM Studio`) models.
  - Supports `auto`, `ensemble` (multi-model scoring), and deterministic `RuleFallbackEngine` with fuzzy Levenshtein-1 intent matching and an O(1) LRU + TTL response cache.
- **Real On-Device App Control With Per-Step Consent (`AgentCommands.kt`, `AgentRunner.kt`, `VoxaControlService.kt`)**
  - Discovers installed launchable apps and browsers (`ConnectionsStore`).
  - Executes multi-step tasks (`open`, `tap`, `type`, `scroll`, `back`, `search`, `text`, `email`, `whatsapp`, `call`, `alarm`, `timer`) **one user-approved step at a time**—highlighting targets on screen, blocking password fields and unconnected apps, and warning strongly on sensitive actions (`send`, `buy`, `delete`, `erase`, `authorize`).
- **Hardened Security (CompTIA Security+ / OWASP Mobile & API)**
  - HTTPS enforcement for remote backends, USSD/MMI dial-code sanitization, dangerous URI scheme blocking (`javascript:`, `file:`, `intent:`), Accessibility password-node redaction, backend CORS allowlisting, security headers, rate limiting, payload size caps, optional `X-Voxa-Token` auth, SSRF protection, and prompt-injection delimiter framing.
- **Gamified Focus & Progress (`Game.kt`, `GameUi.kt`)**
  - 9 water levels (*Droplet → Abyss*), daily streaks, rotating daily quests, 90-second action combos, and 13 local badges.

---

## Architecture Overview

```text
┌─────────────────────────── Android App (Kotlin / Compose) ───────────────────────────┐
│                                                                                      │
│  VoxaVoiceInput (STT) ──▶ IntentRouter / AgentCommands ──▶ VoxaBackendClient         │
│         │                                                         │                  │
│         ▼                                                         ▼                  │
│   VoxaSpeaker (TTS) ◀── VoxaStage (7 GenUI Views) ◀── FastAPI /v1/ask (HTTPS/Local)  │
│                                                                                      │
│  AgentRunner ──(per-step Allow)──▶ VoxaControlService (Accessibility) / Sender       │
└──────────────────────────────────────────────────────────────────────────────────────┘
                                           │
                                           ▼
┌─────────────────────────── FastAPI Backend (Python) ─────────────────────────────────┐
│  Security Middleware (CORS, Headers, Rate Limit, 32KB Cap, Optional Bearer Token)    │
│         │                                                                            │
│         ▼                                                                            │
│  MultiModelOrchestrator ──▶ O(1) LRU+TTL Cache                                       │
│         ├── OllamaAdapter (localhost:11434)                                          │
│         ├── OpenAICompatAdapter (localhost:8001/v1)                                  │
│         └── RuleFallbackEngine (Levenshtein-1 + deterministic typed JSON)            │
└──────────────────────────────────────────────────────────────────────────────────────┘
```

---

## Quick Start

### 1. Start the Open-Source Backend
```bash
cd backend
python3 -m venv .venv
source .venv/bin/activate
pip install -r requirements.txt
uvicorn main:app --host 0.0.0.0 --port 8000
```
*(Optional)* Pull a local open-source model with Ollama:
```bash
ollama pull qwen2.5:7b-instruct
```

### 2. Build & Install the Android App
```bash
./gradlew assembleDebug testDebugUnitTest
adb install -r app/build/outputs/apk/debug/app-debug.apk
```
> **Note:** Use `adb install -r` so existing app preferences and connections are preserved.

### 3. Run Verification Suites
- **Backend (72 tests — API, 56 usability utterances, 3 A/B tests, 7 Security+ checks):**
  ```bash
  cd backend && .venv/bin/pytest -v
  ```
- **Android JVM Unit Tests (24 test methods — routing, commands, game rules, DSA, Security+):**
  ```bash
  ./gradlew testDebugUnitTest
  ```

---

## Documentation & Studio Guides

| Guide | Description |
| :--- | :--- |
| [Architecture Guide](docs/ARCHITECTURE.md) | System design, `VoxaContract` schema allowlist, DSA internals, and Accessibility pipeline |
| [Backend & LLM Setup](docs/BACKEND_SETUP.md) | FastAPI endpoints, Ollama/vLLM configuration, Docker Compose, and environment variables |
| [Voice & Testing Guide](docs/VOICE_AND_TESTING.md) | Live voice testing on physical devices & emulator, plus usability, A/B, and unit test suites |
| [Security Hardening Guide](docs/SECURITY.md) | CompTIA Security+ / OWASP Mobile & API controls across client and server |

---

## Repository Layout

```text
voxa/
├── app/                     # Native Android app (Kotlin, Jetpack Compose, Accessibility, Voice)
├── backend/                 # FastAPI multi-model orchestrator, schemas, Docker, pytest suites
├── brand/                   # Calligraphic wordmark SVGs, orb assets, and identity studies
├── docs/                    # Architecture, backend, voice/testing, and security guides
├── gradle/                  # Gradle wrapper and version catalog
└── build.gradle.kts         # Root Gradle configuration
```
