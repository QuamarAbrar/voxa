# Voxa Open-Source Backend

FastAPI multi-model GenUI orchestrator for the Voxa Android app.

## Features
- **Strict `VoxaContract` JSON validation** across all 7 `ResponseKind` intents (`QUICK_ANSWER`, `PLAN`, `COMPARISON`, `DRAFT`, `FOCUS_TIMER`, `SCREEN_GUIDE`, `CLARIFY`) plus `AgentStep` planning.
- **Multi-provider open-source adapters**:
  - **Ollama** (`OLLAMA_URL`, default `http://localhost:11434`) — `qwen2.5:7b-instruct`, `llama3.1:8b`, `mistral:7b-instruct`, `gemma2:9b`
  - **OpenAI-compatible local servers** (`OPENAI_COMPAT_URL`, default `http://localhost:8001/v1`) — `vLLM`, `llama.cpp server`, `LM Studio`, `LocalAI`
  - **Ensemble mode (`model="ensemble"`)** — queries multiple available open-source models concurrently, validates against `VoxaContract`, scores richness/confidence, and picks the best output.
  - **Deterministic rule fallback** — guarantees valid `VoxaContract` responses even when no LLM daemon is running.

## Quickstart
```bash
cd backend
python3 -m venv .venv && source .venv/bin/activate
pip install -r requirements.txt
uvicorn main:app --host 0.0.0.0 --port 8000
```

From the Android emulator (`VoxaPreview`), connect to `http://10.0.2.2:8000` (configured in Voxa → Preferences → Open-source backend).
