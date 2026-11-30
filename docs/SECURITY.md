# Security Hardening Guide (CompTIA Security+ / OWASP)

Voxa is engineered with defense-in-depth across both the Android client and FastAPI backend.

---

## 1. Android Client Controls

| Control | Implementation | Threat Mitigated |
| :--- | :--- | :--- |
| **Strict Transport & URL Validation** | `VoxaBackendClient.validateBackendUrl` + `network_security_config.xml` | Cleartext transmission (`CWE-319`), embedded credentials, non-HTTP schemes |
| **No Redirects & Bounded Reads** | `instanceFollowRedirects = false`, `MAX_RESPONSE_CHARS = 256 * 1024` | Open redirects, response-body OOM |
| **USSD / MMI Dial Sanitization** | `AgentCommands.sanitizeDialNumber` blocks `*` and `#` | Telephony USSD/MMI injection (`*#06#`, call-forwarding codes) |
| **Dangerous URI Rejection** | `AgentCommands.parse` & `AgentRunner.openLink` enforce `http`/`https` | `javascript:`, `file:`, `intent:`, `content:` URI abuse |
| **Password Field Redaction** | `VoxaControlService.findTarget` & `labelOf` skip `isPassword` nodes | Accessibility credential leakage (`CWE-200`) |
| **Per-Step Consent & Sensitive Warnings** | `AgentRunner` waits for user tap; `isSensitive` flags destructive verbs | Unintended purchases, deletions, or message sends |
| **Release Binary Hardening** | `isMinifyEnabled = true`, `isShrinkResources = true` in `build.gradle.kts` | Reverse-engineering & dead-code exposure |

---

## 2. FastAPI Backend Controls

| Control | Implementation | Threat Mitigated |
| :--- | :--- | :--- |
| **Explicit CORS Allowlist** | `VOXA_CORS_ORIGINS` (loopback/emulator defaults), `GET`/`POST` only | Cross-origin local-service probing (`API8:2023`) |
| **Security Headers** | `nosniff`, `DENY`, `no-store`, `no-referrer`, `default-src 'none'` | Clickjacking, MIME confusion, response caching |
| **Rate & Size Limits** | `MAX_BODY_BYTES = 32 KB` (`413`), per-IP rate limit (`429`), Pydantic `max_length` | DoS / ReDoS / resource exhaustion (`API4:2023`) |
| **Optional Constant-Time Auth** | `VOXA_API_TOKEN` checked via `hmac.compare_digest` | Unauthorized remote API access (`API2:2023`) |
| **SSRF & Prompt-Injection Framing** | `_validated_http_url`, `follow_redirects=False`, `<user_utterance>` tags | SSRF (`API10:2023`), control-char & prompt injection (`LLM01`) |
