# Core (`core`)

## Overview
Core infrastructure and domain modules for the FitQuest Android app, covering authentication, runtime configuration, local Room persistence, networking, geospatial hex indexing, sensors, active-run lifecycle, territory capture, account-scope isolation, telemetry, permissions, TTS, and dev simulators.

## Subdirectories & Boundaries
- `auth`: [./auth/README.md](./auth/README.md) — Supabase authentication, Keystore-backed token storage, `IdentityProvider`, bearer interceptor, and 401 refresh authenticator.
- `capture`: [./capture/README.md](./capture/README.md) — Real-time hex territory capture engine fusing step deltas and GPS hexes.
- `config`: [./config/README.md](./config/README.md) — Runtime backend URL resolution, allowlist policy, and device-scoped config cache.
- `data`: [./data/README.md](./data/README.md) — Local persistence subsystem grouping (`./data/local/README.md`).
- `dev`: [./dev/README.md](./dev/README.md) — Synthetic location and step simulators for emulator/desk testing.
- `geo`: [./geo/README.md](./geo/README.md) — Uber H3 hex indexing and MapLibre GeoJSON mappers.
- `model`: [./model/README.md](./model/README.md) — Shared core value types (`GeoPoint`).
- `network`: [./network/README.md](./network/README.md) — Authenticated REST/WebSocket clients, sealed-outcome fetchers, run reconciler, and coach caches (`./network/models/README.md`).
- `permissions`: [./permissions/README.md](./permissions/README.md) — Runtime permission list and check helper.
- `run`: [./run/README.md](./run/README.md) — Active run controller, wall-clock timing, metrics, notifications, and foreground tracking service.
- `sensors`: [./sensors/README.md](./sensors/README.md) — Fused location and hardware step sensor `Flow` wrappers.
- `session`: [./session/README.md](./session/README.md) — Fail-closed account-scope guard and coordinator for process-lifetime caches and live runs.
- `telemetry`: [./telemetry/README.md](./telemetry/README.md) — Device-local daily activity snapshot builder for run syncs.
- `tts`: [./tts/README.md](./tts/README.md) — Native Android TTS synthesizer, deduplicating speech gate, and live coaching speech controller.
