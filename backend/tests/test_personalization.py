import sys
from pathlib import Path

from fastapi.testclient import TestClient

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
import main as backend_main  # noqa: E402


client = TestClient(backend_main.app)


def test_personalization_varies_plan_and_basis_by_connected_apps(monkeypatch):
    async def no_models():
        return {"ollama": [], "openai_compat": []}

    monkeypatch.setattr(backend_main.orchestrator, "discover", no_models)

    r_plain = client.post("/v1/ask", json={"utterance": "Plan my day"})
    assert r_plain.status_code == 200
    d_plain = r_plain.json()["payload"]
    assert d_plain["title"] == "Morning plan"
    assert "personalized" not in d_plain["meta"]["basis"]

    r_pers = client.post(
        "/v1/ask",
        json={
            "utterance": "Plan my day",
            "userContext": {
                "connectedApps": ["WhatsApp", "Google Keep"],
                "appCategories": ["messaging", "productivity"],
                "preferredBrowser": "Chrome",
                "timeOfDay": "evening",
            },
        },
    )
    assert r_pers.status_code == 200
    d_pers = r_pers.json()["payload"]
    assert d_pers["title"] == "Evening plan"
    assert "personalized from 2 connected app(s)" in d_pers["meta"]["basis"]
    assert "WhatsApp" in d_pers["steps"][1]["label"]
    assert "Google Keep" in d_pers["steps"][3]["label"]


def test_personalization_respects_opt_out_preference(monkeypatch):
    async def no_models():
        return {"ollama": [], "openai_compat": []}

    monkeypatch.setattr(backend_main.orchestrator, "discover", no_models)

    r = client.post(
        "/v1/ask",
        json={
            "utterance": "Plan my day",
            "preferences": {"personalizeFromApps": False},
            "userContext": {
                "connectedApps": ["WhatsApp"],
                "appCategories": ["messaging"],
                "timeOfDay": "evening",
            },
        },
    )
    assert r.status_code == 200
    d = r.json()["payload"]
    assert "personalized" not in d["meta"]["basis"]
    assert d["title"] == "Morning plan"
