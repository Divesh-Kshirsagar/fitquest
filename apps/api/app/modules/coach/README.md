# AI Coach

## Overview
Grounded AI coaching module (Phases 4C.2, 4C.3A, Fix E, and M8.3A) that composes the Phase 4A deterministic recommendation engine, Phase 4C.1 pgvector RAG retrieval, and a configurable LLM provider (`gemini` or `agentrouter`) into both a pull endpoint (`GET /api/v1/coach`) and an event-driven real-time WebSocket push subscriber (`PushCoach`).

> **What does NOT exist yet:** TTS, conversation memory/multi-turn coaching, and prompt caching. Per SRS §13.4, a response is only flagged `grounded=True` when retrieval actually supplied knowledge chunks above the similarity threshold.

## Interface
- `cache.py`: `FINGERPRINT_VERSION` (`"fix-e-v1"`), `MAX_CACHED_USERS` (`200`), `context_fingerprint(context)`, `CoachCache` (`get_cached`, `store`, `clear`), `coach_cache`
- `llm.py`: `LLMProvider` (Protocol), `LLMProviderError`, `LLMProviderTimeout`, `LLMProviderNotConfigured`, `MalformedLLMResponse`, `GeminiLLMProvider`, `AgentRouterLLMProvider`, `get_llm_provider()`
- `prompt.py`: `build_coaching_prompt(context, recommendation, chunks, event_context=None)`, `build_retrieval_query(context, recommendation)`
- `push.py`: `COACHING_MESSAGE_TYPE` (`"coaching_message"`), `PUSH_KEY_VERSION` (`"m83a-push-v1"`), `describe_event_context(reasons)`, `push_generation_key(user_id, fingerprint, reasons)`, `serialize_coaching_message(trigger, response)`, `PushCoach` (`reset`, `handle_trigger`), `push_coach`
- `router.py`: `router` (`GET /api/v1/coach` → `coach_endpoint(db, current_user)`)
- `schemas.py`: `ChunkSummary`, `RetrievalInfo`, `CoachResponse`
- `service.py`: `MAX_MESSAGE_CHARS` (`4000`), `CoachValidationError`, `generate_coaching(db, *, user_id, embedding_provider, llm_provider, top_k=None, min_similarity=None, cache=None, event_context=None)`

## Invariants
- `[service.py:generate_coaching]` Phase 4A `recommend(context)` stays the sole authority for recommendation logic; the LLM only explains it, and `FitnessContext` is rebuilt fresh from DB on every call before checking `CoachCache`.
- `[service.py:generate_coaching]` `grounded` is `True` only when `retrieve_chunks` returns at least one chunk above `min_similarity`; when empty, `build_coaching_prompt` switches to `_FALLBACK_INSTRUCTIONS` and sets `grounded=False`.
- `[service.py:generate_coaching]` Generated messages must be non-empty and `<= MAX_MESSAGE_CHARS` (`4000`), else `CoachValidationError` is raised; failed generations are never cached.
- `[cache.py:CoachCache]` Cache keys are scoped per `user_id` and deterministic `context_fingerprint(context)` (LRU-bounded to `MAX_CACHED_USERS = 200`, thread-safe via `threading.Lock`).
- `[push.py:PushCoach]` `push_generation_key` uses a `"push:"` prefix and folded `reasons` so push entries never collide with pull entries in `coach_cache`; at most one generation per user is `armed` at a time, followed by `push_coach_cooldown_seconds` (`30.0s` default), and pushes are skipped if `ws.has_live_sessions(uid)` is false.
- `[llm.py:GeminiLLMProvider]`, `[llm.py:AgentRouterLLMProvider]` API keys (`GEMINI_API_KEY`, `AGENTIC_API_KEY`) travel only in outbound request headers (`x-goog-api-key` / `Authorization: Bearer`), are redacted by `_upstream_reason`, and never appear in errors, logs, or API responses. `GeminiLLMProvider` disables thinking (`thinkingBudget: 0`) and `AgentRouterLLMProvider` sends `User-Agent: claude-cli/1.0.0 (external, cli)`.
- `[router.py:coach_endpoint]` Upstream failures are never turned into HTTP `200`: `*NotConfigured` → `503`, `*Timeout` → `504`, provider/validation errors → `502`.

## Side Effects
- `[llm.py:GeminiLLMProvider._post]`, `[llm.py:AgentRouterLLMProvider.generate]` Performs synchronous `httpx.post` calls to Gemini `generateContent` or AgentRouter `/chat/completions`, logging sanitized upstream error bodies on non-200 responses.
- `[push.py:trigger_engine.subscribe]` Importing `push.py` subscribes `push_coach.handle_trigger` to `trigger_engine` once at module import.
- `[push.py:PushCoach.handle_trigger]` Submits background generation jobs to a `ThreadPoolExecutor` (`max_workers=2` default), opens DB sessions via `session_factory`, calls embedding/LLM providers, mutates `coach_cache`, and sends `coaching_message` envelopes over `ws_manager.send_to_user`.
- `[cache.py:CoachCache.store]` Mutates the in-process `coach_cache` singleton.

## Verification
- Run: `pytest` (from `apps/api`)

---

## Developer Notes & Evaluation History

### Pipeline
```text
GET /api/v1/coach (authenticated user)
        │
        ▼
build_fitness_context (Phase 4A — REAL server data only:
        │             User lifetime steps, HexOwnership territory stats, UserDailyActivity)
        ▼
recommend (Phase 4A rules engine — UNCHANGED; it stays the
        │   authority for recommendation logic; the LLM only explains)
        ▼
build_retrieval_query (topical query from the recommendation)
        │
        ▼
GeminiEmbeddingProvider.embed_texts  (rag/providers.py)
        │
        ▼
rag.service.retrieve_chunks (pgvector cosine on PostgreSQL,
        │                       threshold + top_k + filters)
        ▼
build_coaching_prompt (context / retrieved knowledge / instructions)
        │
        ▼
GeminiLLMProvider / AgentRouterLLMProvider.generate (coach/llm.py,
        whichever the LLM_PROVIDER switch selects)
        │
        ▼
validation (non-empty, ≤ 4000 chars) → CoachResponse
```

### Configuration (names only — values live in backend `.env`)
| Env var | Purpose | Default |
|---|---|---|
| `GEMINI_API_KEY` | ONE key for embeddings AND (default) text generation | (unset → 503) |
| `LLM_PROVIDER` | text-generation backend: `gemini` or `agentrouter` | `gemini` |
| `AGENTIC_API_KEY` / `AGENTROUTER_BASE_URL` | AgentRouter key + base URL (e.g. `https://…/v1`) | (unset → 503 when `agentrouter`) |
| `AGENTROUTER_MODEL` | gateway model | `deepseek-v4-flash` |
| `GEMINI_EMBEDDING_MODEL` | embedding model | `gemini-embedding-001` |
| `GEMINI_LLM_MODEL` | LLM model | `gemini-2.5-flash` |
| `EMBEDDING_TIMEOUT_SECONDS` / `LLM_TIMEOUT_SECONDS` | upstream timeouts | `30.0` |
| `RAG_SIMILARITY_THRESHOLD` | minimum cosine similarity | `0.50` (calibrated 4C.3A — see `../rag/README.md`) |
| `COACH_TOP_K` | chunks retrieved per coaching call | `4` |

### Scenario coverage (4C.3A) & known Phase 4A quirk
All five recommendation scenarios are tested through the REAL Phase 4A machinery (`build_fitness_context` + `recommend`) with mocked providers (`tests/test_coach_scenarios.py`): cold start, lapsed/recovery, territory defense, consistent/progress, maintain/default.
- **Known Phase 4A quirk (documented, not changed):** `TERRITORY_AT_RISK` (`DEFENSE`) is unreachable through `build_fitness_context` from stored data — it needs `recent_captures_7d == 0` while `last_capture_at` is within 2 days, but any hex captured within 2 days necessarily also counts in the 7-day window. The scenario test drives `recommend()` with an explicitly constructed context instead.

### Live smoke evaluation (4C.3A, 2026-09-06) & device re-verification (4C.3B)
- `tools/evaluate_live_coach.py` (manual, never in pytest) runs the real pipeline for 5 synthetic scenario contexts + 1 real dev-user case (6 LLM calls + 2 embedding batches; read-only).
- Coaching output is general fitness guidance only; it has NOT been clinically evaluated and must not be presented as medically safe or clinically validated advice.
- Live end-to-end verification (2026-09-05) and real-device Android re-verification with `LLM_PROVIDER=agentrouter` (2026-09-06) both passed.
