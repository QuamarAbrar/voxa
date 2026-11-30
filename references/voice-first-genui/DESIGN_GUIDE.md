# Voice-first interaction contract

## Speech leads; UI supports

Give the answer or next question in a short natural sentence. The card persists exact details that are cumbersome to remember: dates, time zones, chosen options, source, status, and the next available action. Essential meaning—including uncertainty and whether anything was saved—must be audible without seeing the card. The UI may offer more detail, but must not contradict the voice. Do not read an entire long interface aloud unless asked.

## State model

- `needs_input`: a necessary field or target is missing or ambiguous. Ask the smallest useful question; do not write.
- `needs_confirmation`: show the exact consequential action and its current draft status. Wait for clear approval; editing resets approval for changed content.
- `in_progress`: a request is underway; acknowledge progress, offer stop and never imply completion.
- `waiting_for_user`: the user must perform a step such as credential entry. Keep the task pending; never collect their secrets.
- `blocked`: a permission or integration is missing; no write occurred. Explain a concrete way forward.
- `completed`: an actual tool receipt or reliable read-back confirms the change. Speak the result and present an optional route to inspect or correct it.
- `informational`: an answer or local plan is available; no external write is implied.
- `failed`: the tool confirmed failure. Say what did not happen and offer a sensible recovery.
- `uncertain`: evidence or a tool outcome is ambiguous. State uncertainty; check before trying a non-idempotent action again.
- `stopped`: stopping has been acknowledged. Distinguish partial results from complete results.

A valid route is request → needs input/confirmation where necessary → in progress → completed, failed, uncertain or stopped. An approval card is not a receipt. A timeout is not proof of failure or success. A recurring reminder is not proof a physical routine ran.

## Component vocabulary

Use compact `reminder_card`, `event_card`, `checklist_card`, `routine_card`, `progress_card`, `comparison_card`, `memory_card`, `evidence_card`, `approval_card`, `connection_card`, `handoff_card`, `error_card`, `status_card`, `guidance_card`, `question_card`, `choice_card`, `selection_card` and `receipt_card`. These are proposed semantic types rather than claims about existing libraries. Cards need a title, readable fields, unambiguous action labels and spoken equivalents. Only show links, item IDs or buttons that actually work in the host application.

## Proposed visual direction

- A quiet, anchored surface that does not cover the target, with an outcome-first title and a restrained accent per state; never rely on color alone.
- A single clear state cue for listening, working, waiting, success, error or uncertainty; reduced-motion equivalents and accessible names are mandatory.
- One primary next action where sensible, secondary actions plainly labeled; defer dense details to an expandable view. Match voice and displayed wording.
- Source snippets for memory or research; identify when data was checked where freshness matters. Avoid presenting illustrative records as evidence.
- On interruption, stop speaking and process the correction; show working until an updated result is verified. Treat background cancellation as a request until acknowledged.

## Safety and real-world semantics

Show the exact recipient and message before an external send; require confirmation of the final content. Confirm purchase amount and order before spending. For deletion, identify the exact items and get a clear instruction. Respect privacy and applicable consent laws for recording. Never invent time, time zone, duration, attendee, account, source or completed write. Require account/integration context where needed; avoid blind retries for messages or purchases. If the user asks to review private information in a public setting, offer a private display or lower-disclosure response as appropriate.

Dates in records are fixed test fixtures, not instructions to calculate from today. Real implementations must resolve relative dates against a known clock, locale and time zone and handle DST and ambiguity. Source S09 documents configurable turn timing; collect user research rather than making universal latency claims.
