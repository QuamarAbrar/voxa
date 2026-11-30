# Research: what is documented vs. proposed

Research date: 2026-11-28. Sources are in `sources.csv`, with stable IDs referenced below and in the dataset. Observations are attributed to their authors; product copy is not a substitute for testing a particular account or version.

## Product behavior

### HeyClicky — S01–S03

- The official site describes an out-loud interface that sees the screen when invoked, guides the user and launches background agents. It distinguishes talk from agent work (S01).
- The official changelog describes proactive suggestions with a plan and adjustment/decline paths, plus next-step suggestions and drawings that track page scrolling (S02).
- The Chrome extension listing describes visible background browser activity, a stop control and handing password, verification-code and payment-card entry to the person (S03).
- **Design translation:** speak an immediate acknowledgment, show a lightweight job state, and keep stop and secret-entry handoff visible. Example job cards and approval rules in this dataset are proposed patterns, not claims that HeyClicky displays these exact cards.

### Omi — S04–S06

- Omi’s developer docs describe capture from wearables, phones or Macs; transcription; and searchable summaries, memories and action items (S04). Its data model describes action/event extraction and memories linked back to a conversation, with review, edit and delete controls (S05).
- Omi’s app catalog describes integrations including Google Calendar voice commands (S06). Catalog descriptions can depend on installation, provider access and account configuration.
- **Design translation:** distinguish extracted possibilities from verified external writes, show source provenance for memory, and offer correction. Dataset examples are not transcripts from Omi or evidence of exact Omi UI.

## Design inspiration, not product evidence

| Reference | Observed source material | Dataset interpretation |
|---|---|---|
| Fantasy, Priceline Penny (S10–S11) | Expressive visual/motion identity and distinct listening, thinking and generating states. | Show distinct states; pair any animation with text and speech. |
| Instrument, assistant experience (S12) | Calls for an intentional sensory experience across motion, voice and tone. | Keep persona consistent and terse, while prioritizing clarity. |
| Instrument, Microsoft Unlocked (S13) | Interactive storytelling including a rainforest bioacoustics story. | Use layered detail and audio purposefully; avoid decorative sound masking content. |
| OFF+BRAND., Lando Norris (S14–S15) | Awwwards identifies Lando Norris as Site of the Year; a third-party teardown describes a helmet-led narrative and interaction. | Use one coherent visual motif; avoid copying effects into task-critical UI. Award recognition is not a usability test. |
| abeto, Messenger (S14, S17) | Awwwards lists it as Developer Site of the Year and highlights character navigation and configuration. | Explore distinctive state cues, but keep task-critical paths simple; no voice-agent capability is established. |
| Work & Co, Lyft (S16) | Case study describes distinct navigation for rider and driver needs. | Separate competing intents and action paths; do not equate an editorial website with a voice assistant. |

## Conversation guidance

Google’s confirmation guidance distinguishes parameter/action confirmation and explicit versus implicit confirmation (S07). Its Conversational Actions platform is deprecated; the document is used only as general design guidance. Google also emphasizes cooperative, transparent and context-specific error recovery (S08). ElevenLabs documents configurable turn-taking and interruptions (S09): exact timeouts should be tested for the target population, language and context rather than treated as a universal rule.

## Evidence and design boundaries

1. **Documented:** the observations above, to the extent described in the linked pages.
2. **Inference:** design translations and visual motifs are our interpretation; an award is recognition, not evidence of accessibility, effectiveness or conversational functionality.
3. **Proposed:** every utterance, event, message, value, card, control and state in `dataset.jsonl` is illustrative. Even a successful tool result is a simulated fixture.
4. **Not evaluated:** live product performance, latency, user preference, real integration reliability, and privacy/legal compliance. The images are publisher-provided screenshots or marketing compositions, not live captures; see `img/IMAGE_INDEX.csv` and `txt/`. Use research and usability testing before shipping.

Coverage includes reminders, calendar, routines, background research, source-linked memory, messaging, connectivity, secrets, deletion, purchases, interruption, screen guidance and accessibility. Negative/uncertain cases are intentionally present: missing fields, ambiguity, conflicts, failure and unknown send outcomes. Android-specific cases additionally cover intent handoffs, unavailable handlers, online-to-offline transitions and conditional on-device speech.

## Wispr and Android feasibility

Wispr’s Android product says its dictation requires internet and works through a floating text-input bubble (S18); its Voice Interface API separately documents streaming and REST transcription (S19). This is not evidence that Wispr alone supplies offline recognition, a natural-language agent, or universal device control. Android's speech API distinguishes an on-device recognizer from a default recognizer that may send audio remotely (S20); availability depends on the device and language. Calendar intents delegate to an external calendar UI (S22–S23), and microphone capture and background service starts are constrained (S24–S25). See the architecture note for concrete choices and failure modes.

Google Research documents experimental custom generated interfaces and notes latency and inaccuracies (S26); ChatGPT Voice documents spoken conversations and account-dependent visual results (S27). Perplexity describes linked citations (S28). These sources motivate response patterns but do not validate the synthetic dataset.
