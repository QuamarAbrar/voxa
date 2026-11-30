import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent.parent))

from fastapi.testclient import TestClient
from main import app, orchestrator
from schemas import (
    Confidence,
    QuickAnswerData,
    ResponseKind,
    ResponseMeta,
)

client = TestClient(app)


def test_health_and_models():
    r = client.get("/v1/health")
    assert r.status_code == 200
    body = r.json()
    assert body["status"] == "ok"
    assert body["providers"]["rule_fallback"] is True

    m = client.get("/v1/models")
    assert m.status_code == 200
    assert "auto" in m.json()["modes"]
    assert "ensemble" in m.json()["modes"]


def test_all_seven_intents_via_fallback():
    cases = [
        ("How do I get back into focus after a break?", ResponseKind.QUICK_ANSWER.value),
        ("Plan my morning", ResponseKind.PLAN.value),
        ("Walk or bus? Walk is 25m, bus is 18m.", ResponseKind.COMPARISON.value),
        ("Draft a reply to Sam saying I am late", ResponseKind.DRAFT.value),
        ("Start a 15 minute focus timer", ResponseKind.FOCUS_TIMER.value),
        ("Where do I turn on dark theme on this screen?", ResponseKind.SCREEN_GUIDE.value),
        ("Help me with this afternoon", ResponseKind.CLARIFY.value),
        ("blargle unknown xyzzy", ResponseKind.CLARIFY.value),
    ]
    for utterance, expected_kind in cases:
        r = client.post("/v1/ask", json={"utterance": utterance})
        assert r.status_code == 200, f"Failed for {utterance}"
        data = r.json()
        assert data["payload"]["kind"] == expected_kind, f"{utterance} -> {data['payload']['kind']}"


def test_agent_step_extraction():
    r = client.post("/v1/ask", json={"utterance": "Open Clock and tap Stopwatch"})
    assert r.status_code == 200
    steps = r.json()["agentSteps"]
    assert len(steps) == 2
    assert steps[0]["action"] == "open_app"
    assert steps[1]["action"] == "tap"


def test_refine_endpoint():
    r = client.post(
        "/v1/refine",
        json={
            "utterance": "How do I focus?",
            "kind": "QUICK_ANSWER",
            "refinement": "detailed",
            "preferences": {"detailedAnswers": True, "focusMinutes": 20, "draftTone": "WARM"},
        },
    )
    assert r.status_code == 200
    assert r.json()["payload"]["kind"] == "QUICK_ANSWER"
    assert r.json()["payload"]["detailed"] is True


def test_ensemble_picks_highest_scoring_mock_model(monkeypatch):
    async def mock_list_ollama():
        return ["qwen2.5:7b-instruct", "llama3.1:8b"]

    async def mock_list_compat():
        return []

    async def mock_generate(model: str, user_prompt: str, timeout_s: float = 18.0):
        if model == "qwen2.5:7b-instruct":
            return QuickAnswerData(
                title="Quick answer",
                spokenSummary="Start with a 10-minute focus sprint and silence alerts.",
                meta=ResponseMeta(confidence=Confidence.HIGH, basis="ollama"),
                answer="Pick one task and run a 10-minute sprint.",
                detail=["Close extra tabs.", "Mute notifications."],
                example="Draft one paragraph before checking messages.",
                detailed=False,
                showExample=False,
            )
        return QuickAnswerData(
            title="Short",
            spokenSummary="Ok.",
            meta=ResponseMeta(confidence=Confidence.LOW, basis="ollama"),
            answer="Focus.",
            detail=[],
            example="",
            detailed=False,
            showExample=False,
        )

    monkeypatch.setattr(orchestrator.ollama, "list_models", mock_list_ollama)
    monkeypatch.setattr(orchestrator.openai_compat, "list_models", mock_list_compat)
    monkeypatch.setattr(orchestrator.ollama, "generate", mock_generate)

    r = client.post("/v1/ask", json={"utterance": "How do I focus?", "model": "ensemble"})
    assert r.status_code == 200
    body = r.json()
    assert body["provider"] == "ollama"
    assert body["modelUsed"] == "qwen2.5:7b-instruct"
    assert "(ensemble)" in body["payload"]["meta"]["basis"]


def test_fuzzy_typo_routing_and_natural_agent_steps():
    r1 = client.post("/v1/ask", json={"utterance": "compair bus or walk"})
    assert r1.status_code == 200
    assert r1.json()["payload"]["kind"] == ResponseKind.COMPARISON.value

    r2 = client.post("/v1/ask", json={"utterance": "Launch Clock and switch to the Stopwatch tab"})
    assert r2.status_code == 200
    steps = r2.json()["agentSteps"]
    assert len(steps) == 2
    assert steps[0]["action"] == "open_app"
    assert steps[0]["target"] == "Clock"
    assert steps[1]["action"] == "tap"
    assert steps[1]["target"] == "Stopwatch"
