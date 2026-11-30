# Interaction recipes for training and prototyping

These are design rules inferred from sources, not assertions about any commercial product.

1. **Information → answer + evidence.** Say the answer and its uncertainty; expose source and freshness in a compact card. Ask for an entity if missing.
2. **Reminder → time confirmation + receipt.** Clarify missing/ambiguous time, resolve time zone, persist, then speak the saved reminder and show the exact details. If persistence fails, say not set.
3. **Calendar → event card or external draft.** Build typed fields from resolved slots. If using an external calendar intent, say draft opened, not event saved. If direct authorized write returns verified state, show a receipt.
4. **Routine → checklist + step state.** Preserve user-reported physical steps as unchecked until reported; keep scheduled reminders distinct from checklist completion.
5. **Message → exact draft + approval + receipt.** Speak recipient and exact message, wait for approval, then confirm only after a send receipt. An edit invalidates the prior approval. Never blindly retry a timeout.
6. **Research → progress + comparison.** State that work started, provide stop, cite current sources in the eventual answer, mark partial results incomplete if stopped.
7. **Memory → answer + provenance.** Keep source and uncertainty; permit correction. Do not create commitments from ambiguous speech.
8. **System action → verified status or handoff.** Check capabilities and permissions; do not claim unrestricted Android control. On a failure, offer an actionable next step.

For every recipe: answer by voice, retain optional details visually, accept spoken correction and interruptible output, and support screen-reader access. No UI animation or color should be the only way to understand the state.
