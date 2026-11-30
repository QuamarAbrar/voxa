# Voxa Architecture Guide

## 1. Design Philosophy
Voxa separates **intent understanding**, **structured UI rendering**, and **device action execution** behind strict typed contracts:
- **No free-form HTML or arbitrary code execution** from LLMs. Every backend response must validate against `PayloadUnion` (`VoxaContract.kt` / `backend/schemas.py`).
- **Human-in-the-loop automation:** `AgentCommands` parses explicit device actions, and `AgentRunner` executes **one step per user tap on "Allow"**.

---

## 2. Typed GenUI Contract (`ResponseKind`)

| Kind | Purpose | Key Safety / Honesty Rule |
| :--- | :--- | :--- |
| `QUICK_ANSWER` | Direct answer with optional detail & example | Marked as general advice |
| `PLAN` | Editable checklist with highlighted *Next* step | Never drops user-added steps on shorten |
| `COMPARISON` | Multi-option table ranked by `FASTEST`, `CHEAPEST`, or `LEAST_EFFORT` | Lists unknowns explicitly |
| `DRAFT` | Unsent SMS/email/message with `WARM` / `BRIEF` / `FORMAL` tone chips | Never auto-sends without explicit user action |
| `FOCUS_TIMER` | Distraction-free countdown (`1..90` minutes) | Runs in-session; explicit start/pause/reset |
| `SCREEN_GUIDE` | On-screen target candidates with normalized `(anchorX, anchorY)` | Explains required access before acting |
| `CLARIFY` | Disambiguation options when confidence is low | Asks instead of guessing |

---

## 3. Data Structures & Algorithms (DSA)

1. **Fuzzy App & Intent Resolution (`ConnectionsStore.resolve`, `RuleFallbackEngine`):**
   - Cascading match order: exact label → prefix → substring → Jaccard token overlap → bounded **Levenshtein edit distance** (`similarity >= 0.58` for apps, `edit_distance <= 1` for typoed intent keywords).
2. **O(1) LRU + TTL Response Cache (`ResponseCache` in `backend/providers.py`):**
   - `OrderedDict` with `move_to_end()` and `popitem(last=False)` capped at `128` entries and `120s` TTL.
3. **Bounded Accessibility Tree BFS (`VoxaControlService.findTarget`):**
   - Breadth-first search capped at `2,500` nodes with multi-signal scoring: exact match (`100`) > word boundary (`70`) > substring (`48`) > token overlap (`40`) > resource-id tail (`35`/`22`), plus bonuses for clickable ancestors (`+18`) and enabled state (`+10`). Password nodes (`isPassword`) are always skipped.

---

## 4. Android OS Compatibility (API 26–35)

| API Range | Handling |
| :--- | :--- |
| **API 26–30 (Android 8–11)** | Standard `startForeground(17, notif)` and legacy `SmsManager.getDefault()` fallback (`OverlayService.kt`, `Sender.kt`). |
| **API 31–32 (Android 12–12L)** | `PendingIntent.FLAG_IMMUTABLE` and `getSystemService(SmsManager::class.java)`. |
| **API 33 (Android 13)** | `ContextCompat.registerReceiver(..., ContextCompat.RECEIVER_NOT_EXPORTED)`. |
| **API 34–35 (Android 14–15)** | `startForeground(17, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)` and `<queries>` for `RecognitionService`. |
