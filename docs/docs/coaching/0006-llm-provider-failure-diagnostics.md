# 0006 — Log the sanitized upstream reason for a rejected LLM call

## Context

On 2026-10-14 the Railway debug APK showed **"AI tip unavailable"** while
every other backend surface (feed, map, recommendations, live-coaching
socket) worked. The AI-tip card renders that string for any of
`HttpError` / `NetworkError` / `MalformedResponse`
(`ui/home/HomeTab.kt`), so the displayed text carried no cause.

Tracing pull-side only: `GET /api/v1/coach` → `coach_endpoint` →
`get_llm_provider()` → `AgentRouterLLMProvider.generate()`. The backend was
configured `LLM_PROVIDER=agentrouter`, and every gateway call returned
**HTTP 401** whose body was

```json
{"error":{"message":"该令牌已过期 (request id: …)","type":"new_api_error"}}
```

— "this token has expired". `AgentRouterLLMProvider` raised
`LLMProviderError`, `coach_endpoint` mapped it to **502**, `CoachFetcher`
turned that into `Outcome.HttpError(502)`, and the card rendered the
generic unavailable state. Embeddings (Gemini, 1536 dims) and the Gemini
LLM path were both verified healthy in the same probe, so the failure was
isolated to the AgentRouter credential.

The diagnostic gap: the provider raised a **status-only** message
(`AgentRouter LLM API returned HTTP 401 (model …)`), so the cause lived
only in the response body, which the code discarded. Nothing was logged.
An operator reading the Railway log — or a client reading the 502 detail —
could not distinguish an expired token from a rate limit or a bad request.
A bare `401`/`502` is not an actionable signal.

## Decision

On a non-200 provider response, log the upstream reason at `WARNING`
through the module logger, sanitized by `_upstream_reason(response, api_key)`:

- the API key is redacted (`<redacted>`) **before** anything else, so a body
  that echoes the credential cannot leak it into the log;
- the body is whitespace-collapsed and truncated to 200 characters, keeping
  log lines single-line and bounded;
- an empty body logs as `<empty body>`.

The **raised error, and therefore the 502 detail the router forwards to the
Android client, stays status-only.** The reason is operator-facing
diagnostics, not an API contract: upstream error bodies are third-party
internals (gateway names, request ids, support links) and must not become
client-visible text or be parsed by the app. The invariant in the module
docstring — keys never appear in errors, logs, or responses — still holds.

Applied to both providers (`GeminiLLMProvider._post`,
`AgentRouterLLMProvider.generate`) so the behaviour is uniform across
`LLM_PROVIDER` values.

## Alternatives considered

- **Include the reason in the exception / 502 detail.** Rejected: exposes
  upstream internals to authenticated clients and would tempt the Android
  layer to match on provider strings, plus it changes an established
  status-only error convention that six API tests pin.
- **Have the router log the mapped exception.** Rejected: the router only
  sees the already-sanitized, status-only message; the body is gone by then.
  The logging has to happen where the body still exists.
- **Surface a cause code to the UI ("expired credential").** Rejected as
  scope: it changes the AI-tip presentation contract (ADR D-016 adjacent)
  and the manual-Retry UX, and no such mapping is needed to operate the
  system — the log is sufficient.

## Affected components

- `app/modules/coach/llm.py` — `_upstream_reason()` helper, module logger,
  both non-200 branches.
- `tests/test_coach_llm.py` — `FakeResponse.text`, two new tests.

## Validation implications

- `test_agentrouter_http_error_logs_upstream_reason` pins the live incident:
  the expired-token message reaches the log, the key does not, and the
  exception message stays status-only.
- `test_http_error_log_redacts_key_echoed_by_provider` pins the redaction
  path for a body that echoes the credential.
- No behaviour change on the success path, no change to HTTP status
  mapping, no new dependency, no client-visible change. The six existing
  502/503/504 mapping tests in `tests/test_coach_api.py` still pass
  unchanged.

## Operational note (not addressed by this change)

This decision makes the *next* occurrence diagnosable. It does not renew the
credential: with `LLM_PROVIDER=agentrouter` and an expired `AGENTIC_API_KEY`,
the AI-tip pull and the coaching push share one provider factory, so both
fail until the key is renewed or `LLM_PROVIDER` is switched. Renewing it is
a backend environment change, not a code change.
