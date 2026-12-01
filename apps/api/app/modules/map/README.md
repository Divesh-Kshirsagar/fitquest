# Map Module

## Overview
Territory ownership and H3-native viewport query module. Manages the `HexOwnership` ("King of the Hill") table and serves zoom-aware viewport queries for the Android map client.

## Interface
- `models.py`: `HexOwnership`
- `router.py`: `router` (`GET /api/v1/map/viewport`, `GET /api/v1/map/{hex_id}`, `GET /api/v1/map/user/{user_id}`, `POST /api/v1/map`, `PATCH /api/v1/map/{hex_id}`)
- `schemas.py`: `ViewportQuery`, `HexDetailResponse`, `HeatmapResponse`, `MapViewportResponse`, `HexResponse`, `HexCreate`, `HexUpdate`
- `service.py`: `MIN_DETAIL_ZOOM` (`14.0`), `H3_RESOLUTION` (`10`), `KM_PER_DEGREE_LAT` (`110.574`), `get_hex_by_id(db, hex_id)`, `get_hexes_for_viewport(db, query, current_user_id)`, `get_hexes_for_user(db, user_id)`, `create_hex(db, hex_id, king_id, defense_score_steps=0)`, `update_hex(db, hex_id, payload)`

## Invariants
- `[service.py:get_hexes_for_viewport]` Returns an empty aggregated placeholder (`is_aggregated=True, hexes=[], heatmaps=[]`) when `query.zoom_level < MIN_DETAIL_ZOOM` (`14.0`).
- `[service.py:get_hexes_for_viewport]` Recovers hex lat/lng from `hex_id` via `h3.cell_to_latlng`, pads the bounding box by one resolution-10 hex edge, supports antimeridian-crossing bboxes (`min_lng > max_lng`), and skips malformed H3 indexes.
- `[router.py:viewport_endpoint]` Rejects `min_lat > max_lat` with HTTP `400`.
- `[router.py:create_hex_endpoint]` Enforces `str(payload.king_id) == current_user["id"]` (HTTP `403` otherwise) and rejects duplicate `hex_id` with HTTP `409`.
- `[router.py:update_hex_endpoint]` Known game-integrity gap (documented in code): authenticated, not identity-scoped, and allows `HexUpdate.king_id` reassignment.

## Side Effects
- `[service.py:create_hex]`, `[service.py:update_hex]` Inserts or updates `HexOwnership` rows and commits to the database.

## Verification
- Run: `pytest` (from `apps/api`)
