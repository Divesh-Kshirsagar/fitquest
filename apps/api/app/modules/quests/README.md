# Quests Module

## Overview
Global challenge definitions (`Quest`) and per-user quest enrollment and progress tracking (`UserQuest`).

## Interface
- `models.py`: `Quest`, `UserQuest`
- `router.py`: `router` (`POST /api/v1/quests`, `GET /api/v1/quests`, `GET /api/v1/quests/{quest_id}`, `GET /api/v1/quests/{user_id}/quests`, `POST /api/v1/quests/{user_id}/quests/{quest_id}`, `PATCH /api/v1/quests/{user_id}/quests/{quest_id}`)
- `schemas.py`: `QuestCreate`, `QuestResponse`, `UserQuestCreate`, `UserQuestUpdate`, `UserQuestResponse`
- `service.py`: `create_quest(db, payload)`, `get_quest_by_id(db, quest_id)`, `get_all_quests(db)`, `get_user_quests(db, user_id)`, `get_user_quest(db, user_id, quest_id)`, `create_user_quest(db, user_id, quest_id)`, `update_user_quest(db, user_id, quest_id, payload)`

## Invariants
- `[router.py:create_quest_endpoint]` Restricted to administrators via `Depends(require_admin)` (HTTP `403` if subject not in `settings.admin_user_id_set`).
- `[router.py:get_user_quests_endpoint]`, `[router.py:enroll_user_quest_endpoint]`, `[router.py:update_user_quest_endpoint]` Self-scoped via `Depends(require_own_identity)` so callers can only view, enroll in, or update their own quests.
- `[router.py:enroll_user_quest_endpoint]` Returns HTTP `404` if quest does not exist and HTTP `409` if already enrolled.
- `[service.py:update_user_quest]` Sets `completed_at = datetime.utcnow()` the first time `is_completed` becomes `True` without overwriting an existing `completed_at`.

## Side Effects
- `[service.py:create_quest]`, `[service.py:create_user_quest]`, `[service.py:update_user_quest]` Inserts or updates `Quest` and `UserQuest` rows and commits to the database.

## Verification
- Run: `pytest` (from `apps/api`)
