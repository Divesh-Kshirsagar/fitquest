# Triggers & Coaching WebSocket Module

## Overview
Real-time coaching trigger evaluation engine (M8.1) and authenticated WebSocket push transport (M8.2). `TriggerEngine` deduplicates and rate-limits domain events (`WORKOUT_COMPLETED`, `TERRITORY_CAPTURED`, `ACTIVITY_MILESTONE`) and fans accepted triggers out to subscribers, including `CoachingSessionManager` over `/api/v1/ws/coaching`.

## Interface
- `__init__.py`: Re-exports `ACTIVITY_MILESTONE_STEPS`, `DEFAULT_COOLDOWN_SECONDS`, `CoachingTrigger`, `TriggerDecision`, `TriggerEngine`, `TriggerType`, `canonical_key`, `highest_milestone_crossed`, `trigger_engine`
- `engine.py`: `TriggerType`, `TriggerDecision`, `CoachingTrigger`, `ACTIVITY_MILESTONE_STEPS` (`(5000, 10000, 15000, 20000)`), `highest_milestone_crossed(previous, current, ladder)`, `canonical_key(*parts)`, `DEFAULT_COOLDOWN_SECONDS`, `DEDUPE_CAPACITY` (`100_000`), `ACCEPTED_LOG_SIZE` (`250`), `TriggerEngine` (`subscribe`, `default_cooldown_seconds`, `accepted`, `clear`, `accept`), `trigger_engine`
- `ws.py`: `ENVELOPE_TYPE` (`"coaching_trigger"`), `SESSION_QUEUE_SIZE` (`256`), `WS_CLOSE_POLICY_VIOLATION` (`1008`), `WS_CLOSE_INTERNAL_ERROR` (`1011`), `serialize_trigger(trigger)`, `authenticate_handshake(websocket)`, `CoachingSessionManager` (`register`, `disconnect`, `clear`, `active_sessions`, `has_live_sessions`, `send_to_user`, `handle_trigger`), `manager`, `router` (`WS /coaching`)

## Invariants
- `[engine.py:TriggerEngine.accept]` Thread-safe via `threading.RLock`; checks `DUPLICATE` (bounded LRU `OrderedDict` of capacity `100_000`) before `COOLDOWN` (`(user_id, trigger_type)` elapsed `< cooldown_seconds`). Subscribers are invoked outside the lock and any subscriber exception is swallowed so run-sync callers never fail.
- `[engine.py:highest_milestone_crossed]` Strictly checks `previous < milestone <= current` and returns only the highest crossed rung.
- `[ws.py:authenticate_handshake]` Authenticates strictly via the `Authorization: Bearer` handshake header using `decode_supabase_jwt`; missing/invalid tokens close with `1008` before `accept()`, and `JwksUnavailable` closes with `1011`.
- `[ws.py:CoachingSessionManager]` Producer threads never perform socket I/O directly; `_fanout` snapshots sessions under `RLock` and schedules non-blocking `put_nowait` onto each session's bounded (`256`) `asyncio.Queue` via `loop.call_soon_threadsafe`.

## Side Effects
- `[ws.py:trigger_engine.subscribe]` Importing `ws.py` subscribes `manager.handle_trigger` to `trigger_engine` once at module import.
- `[ws.py:authenticate_handshake]` Opens a DB session to provision/resolve the `User` row on first WebSocket connect.
- `[ws.py:coaching_ws]` Accepts WebSocket connections, registers/unregisters sessions in `manager`, and streams serialized JSON envelopes to connected clients.

## Verification
- Run: `pytest` (from `apps/api`)
