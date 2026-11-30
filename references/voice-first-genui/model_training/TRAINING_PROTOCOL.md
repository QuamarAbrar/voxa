# Data and evaluation protocol

## What this pack is

The JSONL records are 45 manually authored, synthetic design fixtures; they are not real-user observations and are too small to establish production model performance. The pack has no audio, labeled speech, consented user recordings or proof of actual Android execution. Sources explain patterns; they are not ground truth for invented utterances or tool outcomes. Images are cited for visual research only, not automatically licensed for training, redistribution or replication. Check rights, vendor terms and privacy before use; replace with your own consented material where necessary.

## Record use and safe targets

Input: user utterance + context assumptions + mocked tool result. Target: interaction state + spoken response + schema-conforming UI + permissible follow-up + guardrail. Do not train the model to hallucinate a tool result. Keep tool execution in a separate deterministic policy layer. Normalize date/time zones only with explicit clock/context, and mask private content in logs.

## Example grouped holdout

`split_manifest.csv` groups whole scenario families: R/T/J/M/D/A families are development examples; C/P/X families are holdout examples. This intentionally holds out whole categories and preserves related multi-turn examples together; it tests generalization but is small and distribution-shifted. Do not use holdout examples for prompt tuning or synthetic expansion. For a meaningful evaluation, gather consented examples, add paraphrases and distinct devices, group by conversation and user, split before augmentation, and create a second independent test set. Inspect train/test duplication and report the number of unique families and examples; no statistical claims are warranted from this tiny seed.

## Evaluation

Use the case-specific tests in `../EVALUATION.md`. Log tool calls, state transitions, speech, UI and accessibility outcomes. Separate unit tests on schema from behavioral tests of side effects and from human usability studies. Fail critical cases for unauthorized sends, purchases, destructive actions, secret capture, or false success claims. Test audible comprehension when the visual surface is absent, real noisy speech and interruptions, TalkBack and varying motor/vision needs, connection loss, timeouts and supported Android versions.

## Dataset improvements

Recruit with informed consent and demographic/accessibility diversity. Record language, accent, device, noise, context, consent and annotator agreement. Remove identifying information; specify retention and deletion. Include real failure logs only with permission and rights. Maintain source/date provenance, a versioned schema, annotation rubric, held-out scenarios and a policy for correcting or removing records.
