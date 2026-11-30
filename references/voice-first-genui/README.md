# Voice-first GenUI research dataset

A research and design seed for an Android hackathon assistant: spoken conversation is primary; the screen offers optional task-specific support. The full original ChatGPT thread was reviewed on 2026-11-28. Its priorities include HeyClicky, Omi, Wispr Flow, both generative UI and voice agents, real screenshot references, detailed product analyses, Android action mapping and offline/on-device goals.

## Contents

- `img/`: 14 publisher-supplied images representing seven products and a separate research experience. Most are Google Play promotional composites containing UI; they are **not independent live captures**, and the Alexa artwork has iPhone-style hardware despite appearing on an Android listing. `img/IMAGE_INDEX.csv` has exact image URLs, source pages, transformations and attribution.
- `txt/`: eight product and research analyses describing the corresponding images, evidence, useful patterns, limitations and synthetic example interactions.
- `dataset.jsonl`: 45 structured synthetic scenarios. `dataset.csv` is the spreadsheet-friendly version of the same records; JSONL is authoritative. `schema.json` defines record shape. Each row maps a request to a simulated tool outcome, spoken response, supporting UI, follow-ups, evidence IDs and a guardrail.
- `sources.csv`, `RESEARCH.md`: evidence registry and detailed distinction between product behavior, general guidance, studio/award inspiration and proposals.
- `DESIGN_GUIDE.md`, `EVALUATION.md`, `model_training/ANDROID_ARCHITECTURE.md`, `model_training/TRAINING_PROTOCOL.md`: interaction contract, technical feasibility and evaluation.

## Important boundaries

The utterances, names, events, prices and tool outcomes are **synthetic fixtures**, not actual user transcripts or live tool calls. A row’s cited sources inform a design decision; they do not establish that the exact interaction or UI exists in a cited product. Vendor claims are attributed, not independently audited. The images are publisher-provided representations of product UI and can contain staged content; no claim is made that they are licensed for model training or further distribution. Obtain rights or replace them with licensed/own captures before reuse. No real account data or secrets are included.

**Wispr caveat:** Wispr says Android dictation needs internet (S18). The user’s offline goal therefore requires a separate on-device recognition path and local action implementation, subject to device/language support; the pack does not assert a working offline product. Android APIs, background microphone, unlock states and third-party app control have restrictions; see the architecture note.

## Using the examples

1. For a model or prototype, provide the user utterance, explicit context and simulated tool result. Produce the spoken response and a typed UI object; never infer successful external action from a planned action.
2. Render speech first, then optional visual detail. The example `voice_followups` are suggestions, not an exhaustive command grammar. All essential information must be understandable without looking at the screen.
3. Validate with `schema.json` and check behavior with `EVALUATION.md`; for training/evaluation separation and image-rights cautions read `model_training/TRAINING_PROTOCOL.md`.
4. Treat the pack as a small hand-authored design seed, not comprehensive production training data, a benchmark, a tested app, or a claim about real-world user safety. Obtain real consented data and accessibility research before deployment.

Research accessed 2026-11-28. Information and product UI can change.
