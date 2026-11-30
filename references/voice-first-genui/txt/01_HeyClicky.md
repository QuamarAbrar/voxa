# HeyClicky — voice, contextual help and background jobs

**Evidence:** official product FAQ S01, changelog S02, Chrome extension listing S03. The company describes hotkey-triggered screen context, spoken guidance, and background agents. The extension listing describes observable jobs and a stop control; secrets are handed back to the person. This is desktop/browser behavior, not proof of an Android implementation.

**Image: `img/heyclicky/jobs.png`.** Publisher-supplied Chrome Web Store screenshot, not a live capture. The page headline says “see what each job is doing. stop it anytime.” On the right, a dark extension panel lists two jobs with names, work summaries and indented browser tabs; a prominent Stop jobs control sits underneath. The underlying browser page stays visible. Contrast and hierarchy make active work and its scope apparent without replacing the user’s task.

**Voice and context:** The product FAQ describes asking out loud about what is on screen. The changelog describes suggestions and plans. Exact conversational memory duration and success rates were not verified.

**Adopt:** For Android, acknowledge a long task aloud, then show a small job card with name, meaningful state and stop; distinguish stopped from completed. **Avoid:** assuming desktop screen-reading or browser automation has equivalent Android permissions. **Synthetic test:** “Find my invoice” → “I’ll look for it” + working card → stop acknowledged or verified file receipt. This is a proposal, not a HeyClicky transcript.
