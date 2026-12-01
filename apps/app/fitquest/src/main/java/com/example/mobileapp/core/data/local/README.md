# Local Data (`core/data/local`)

## Overview
Room persistence layer for FitQuest, storing per-account user profiles, completed run sessions, active-run recovery checkpoints, captured territory hexes, daily quests, and achievements. Every table is scoped by `ownerSubject` (resolved from `IdentityProvider`) so multi-account sign-in on a single device remains strictly isolated.

## Interface
- `FitQuestDatabase` ([FitQuestDatabase.kt](./FitQuestDatabase.kt)): Room database (v6) exposing `hexDao()`, `userDao()`, `runSessionDao()`, `dailyQuestDao()`, `achievementDao()`, `activeRunDao()`, and migrations `MIGRATION_2_3`, `MIGRATION_3_4`, `MIGRATION_4_5`, `MIGRATION_5_6`.
- `LEGACY_UNOWNED_SUBJECT` ([OwnerScope.kt](./OwnerScope.kt)): Sentinel subject used to quarantine pre-v6 unowned rows and as default entity constructor placeholder.
- Entities: `UserProfileEntity`, `RunSessionEntity`, `ActiveRunEntity`, `CapturedHexEntity`, `DailyQuestEntity`, `AchievementEntity`.
- DAOs: `UserDao`, `RunSessionDao`, `ActiveRunDao`, `HexDao`, `DailyQuestDao`, `AchievementDao`.
- Repositories & Implementations:
  - `UserProfileRepository` / `RoomUserProfileRepository` ([UserProfileRepository.kt](./UserProfileRepository.kt))
  - `RunSessionRepository` / `RoomRunSessionRepository` ([RunSessionRepository.kt](./RunSessionRepository.kt))
  - `ActiveRunRepository` / `RoomActiveRunRepository` ([ActiveRunRepository.kt](./ActiveRunRepository.kt))
  - `HexRepository` / `RoomHexRepository` ([HexRepository.kt](./HexRepository.kt))
  - `QuestRepository` / `RoomQuestRepository` ([QuestRepository.kt](./QuestRepository.kt))
  - `AchievementRepository` / `RoomAchievementRepository` ([AchievementRepository.kt](./AchievementRepository.kt))

## Invariants
- `[OwnerScope.kt:ownedFlow]`: Reactive observers switch subscriptions via `flatMapLatest` on `IdentityProvider.subject`, emitting the caller's empty sentinel when signed out so prior-account rows are never delivered after an account switch.
- `[RoomUserProfileRepository.kt:saveProfile]`, `[RoomRunSessionRepository.kt:saveSession]`, `[RoomActiveRunRepository.kt:saveActiveRun]`: Repository writes always stamp `ownerSubject` from `IdentityProvider.currentSubject()` rather than trusting entity defaults, and refuse writes when unauthenticated (logging under `FitQuestOwner`).
- `[UserDao.kt]`, `[RunSessionDao.kt]`, `[ActiveRunDao.kt]`, `[HexDao.kt]`, `[DailyQuestDao.kt]`, `[AchievementDao.kt]`: Every `@Query` filters by `ownerSubject = :owner` (with `owner` as the first parameter); composite primary keys `(ownerSubject, id)` or `(ownerSubject, hexId)` prevent cross-account collisions on shared IDs.
- `[FitQuestDatabase.kt:MIGRATION_5_6]`: Pre-v6 rows are quarantined under `LEGACY_UNOWNED_SUBJECT` rather than deleted or guessed.
- `[ActiveRunEntity.kt]`: At most one `active_run` row exists per account; signing out preserves the checkpoint for that account.

## Side Effects
- Disk I/O: Reads and writes SQLite database tables (`user_profile`, `run_sessions`, `active_run`, `captured_hexes`, `daily_quests`, `achievements`) via Room.
- `[RoomQuestRepository.kt:recordActivity]` & `[RoomAchievementRepository.kt:evaluateAchievements]`: Award bonus XP and update level on `UserProfileRepository` when quests complete or achievements unlock.
- `[RoomAchievementRepository.kt:evaluateAchievements]`: Uses `kotlinx.coroutines.runBlocking` inside its inner `check` helper for synchronous evaluation.
- Logging: Writes warnings to Android `Log.w` with tag `FitQuestOwner` when an operation is attempted without an authenticated subject.

## Verification
- Run: `./gradlew :app:testLocalDebugUnitTest` (from `apps/app`)
