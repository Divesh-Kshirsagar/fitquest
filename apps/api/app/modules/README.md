# Domain Modules

## Overview
Feature-sliced domain modules for the FitQuest backend, each encapsulating its own SQLModel models, Pydantic schemas, service logic, and FastAPI router (`__init__.py` is an empty package marker).

## Interface
- `__init__.py` (empty package marker)
- [coach](./coach/README.md) - Grounded AI coaching pipeline (pull endpoint, context-fingerprint cache, Gemini/AgentRouter LLM providers, and M8.3A real-time WebSocket push subscriber).
- [leaderboard](./leaderboard/README.md) - Territory leaderboard ranking users by owned H3 hex count.
- [map](./map/README.md) - H3 territory ownership (`HexOwnership`) and zoom-aware viewport queries.
- [quests](./quests/README.md) - Global challenges (`Quest`) and per-user quest enrollment/progress (`UserQuest`).
- [rag](./rag/README.md) - Curated fitness knowledge base, deterministic chunking, Gemini embeddings, and pgvector/portable cosine retrieval.
- [recommendations](./recommendations/README.md) - Deterministic rules-first fitness recommendation engine and `FitnessContext` builder.
- [runs](./runs/README.md) - Run sync, turf-war hex capture/steal/reinforce, daily telemetry upsert, replay idempotency, and trigger emission.
- [triggers](./triggers/README.md) - In-process trigger dedupe/cooldown engine (M8.1) and authenticated WebSocket transport (M8.2).
- [users](./users/README.md) - User profile, friendship models, and M11 Supabase subject-to-internal-UUID provisioning.

## Invariants
- None

## Side Effects
- None

## Verification
- Run: `pytest` (from `apps/api`)
