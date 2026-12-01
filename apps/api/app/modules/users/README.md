# Users Module

## Overview
User profile, friendship models, and M11 identity resolution (`resolve_or_provision_user`) mapping verified Supabase Auth `sub` claims (`auth_subject`) to FitQuest's internal `User.id` UUIDs.

## Interface
- `models.py`: `Friendship`, `User`
- `router.py`: `router` (`POST /api/v1/users`, `GET /api/v1/users`, `GET /api/v1/users/{user_id}`, `PATCH /api/v1/users/{user_id}`)
- `schemas.py`: `UserCreate`, `UserUpdate`, `UserProfileResponse`, `FriendListResponse`, `UserResponse`
- `service.py`: `create_user(db, payload)`, `get_user_by_id(db, user_id)`, `get_user_by_username(db, username)`, `get_all_users(db)`, `update_user(db, user_id, payload)`, `get_user_by_auth_subject(db, subject)`, `resolve_or_provision_user(db, *, subject, claims=None)`

## Invariants
- `[models.py:User]` Internal `User.id` is kept strictly separate from external `User.auth_subject` (`auth.users.id`); `NULL` `auth_subject` rows (seeded dev/test users) never match `get_user_by_auth_subject`.
- `[service.py:resolve_or_provision_user]` Idempotent under concurrent first logins: catches `IntegrityError` on unique `auth_subject`/`username`, rolls back, and re-reads the winning row.
- `[router.py:get_user_endpoint]`, `[router.py:update_user_endpoint]` Self-scoped via `Depends(require_own_identity)` (HTTP `403` if `user_id != current_user["id"]`).
- `[router.py:create_user_endpoint]` Returns HTTP `409` if `username` already exists; creates rows with `auth_subject=None` (flagged for API review).

## Side Effects
- `[service.py:create_user]`, `[service.py:update_user]`, `[service.py:resolve_or_provision_user]` Inserts or updates `User` rows and commits to the database.

## Verification
- Run: `pytest` (from `apps/api`)
