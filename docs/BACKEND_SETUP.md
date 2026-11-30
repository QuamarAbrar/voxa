# Backend & Open-Source Model Setup Guide

Voxa's backend (`backend/`) is a FastAPI service that orchestrates local open-source LLMs and falls back deterministically to `RuleFallbackEngine` when no model daemon is running.

---

## 1. Local Python Setup

```bash
cd backend
python3 -m venv .venv
source .venv/bin/activate
pip install -r requirements.txt
uvicorn main:app --host 0.0.0.0 --port 8000
```

On the Android emulator, Voxa connects to `http://10.0.2.2:8000` by default (configurable in **Voxa → Preferences**).

---

## 2. Connecting Open-Source Models

### Option A: Ollama (Recommended)
```bash
ollama serve
ollama pull qwen2.5:7b-instruct
# Optional additional models for ensemble mode:
ollama pull llama3.1:8b
ollama pull mistral:7b-instruct
```

### Option B: vLLM / llama.cpp / LM Studio (OpenAI-Compatible)
Set `OPENAI_COMPAT_URL` before starting `uvicorn`:
```bash
export OPENAI_COMPAT_URL="http://localhost:8001/v1"
uvicorn main:app --host 0.0.0.0 --port 8000
```

### Option C: Docker Compose
```bash
cd backend
docker compose up --build
```

---

## 3. Environment Variables

| Variable | Default | Description |
| :--- | :--- | :--- |
| `OLLAMA_URL` | `http://localhost:11434` | Local Ollama endpoint (`http://` or `https://`) |
| `OPENAI_COMPAT_URL` | `http://localhost:8001/v1` | OpenAI-compatible server endpoint |
| `VOXA_API_TOKEN` | *(unset)* | Optional shared bearer token (`Authorization: Bearer` or `X-Voxa-Token`) |
| `VOXA_CORS_ORIGINS` | `http://localhost,http://127.0.0.1,http://10.0.2.2` | Comma-separated allowed CORS origins |
| `VOXA_RATE_LIMIT_PER_MIN` | `120` | Sliding-window per-IP request limit (`0` disables) |

---

## 4. API Endpoints

- `GET /v1/health` — Returns provider status and discovered models.
- `GET /v1/models` — Lists supported modes (`auto`, `ensemble`), recommended tags, and live models.
- `POST /v1/ask` — Classifies/generates a `PayloadUnion` response + optional `agentSteps`.
- `POST /v1/refine` — Refines an existing response (`detailed`, `brief`, `shorten`, `tone:WARM`, `priority:CHEAPEST`).
- `POST /v1/stt` — Placeholder endpoint (`501`) for optional `faster-whisper` server-side STT.
