# EGM Drift Report (2026-12-01)

Scope: All 60 EGM-compliant `README.md` contracts generated/updated by `egm-bootstrap` across `/home/dsk/Projects/fitquest`.
Only genuine symbol/file citation mismatches and unreferenced public interface/route/DTO symbols are listed below; remaining contracts have no drift detected.

## apps/api/app/modules/map/README.md

- Unreferenced FastAPI route handler symbols in `router.py`: `get_hex_endpoint`, `get_user_hexes_endpoint` (routes are documented by HTTP path, not handler function name).

## apps/api/app/modules/quests/README.md

- Unreferenced FastAPI route handler symbols in `router.py`: `get_quest_endpoint`, `get_quests_endpoint` (routes are documented by HTTP path, not handler function name).

## apps/api/app/modules/rag/README.md

- Unreferenced FastAPI route handler symbols in `router.py`: `documents_endpoint`, `retrieve_endpoint` (routes are documented by HTTP path, not handler function name).

## apps/api/app/modules/users/README.md

- Unreferenced FastAPI route handler symbol in `router.py`: `get_users_endpoint` (route is documented by HTTP path, not handler function name).

## apps/api/tools/synthetic_fitness/README.md

- Unreferenced module-level configuration constants:
  - `features.py`: `DEFAULT_INPUT`, `DEFAULT_MANIFEST`, `DEFAULT_OUTPUT`, `TOOL_DIR`
  - `generator.py`: `BOUT_SHARE_HI`, `BOUT_SHARE_LO`, `DATASET_START_DATE`, `DEFAULT_DAYS`, `DEFAULT_OUTPUT`, `DEFAULT_PROFILE_WEIGHTS`, `DEFAULT_SEED`, `DEFAULT_USERS`, `TOOL_DIR`
  - `real_telemetry_export.py`: `DAILY_CSV`, `DEFAULT_OUT_DIR`, `DENSIFIED_FLAG`, `FEATURES_CSV`, `HONESTY_NOTE`, `KNOWN_FLAGS`, `MANIFEST_JSON`, `RAW_CSV`, `TOOL_DIR`
  - `target.py`: `DEFAULT_INPUT`, `TOOL_DIR`
  - `xgboost_experiment.py`: `CALIBRATION_BIN_EDGES`, `DEFAULT_DATASET`, `DEFAULT_FEATURES`, `DEFAULT_RESULTS`, `THRESHOLD_GRID`, `TOOL_DIR`

## apps/app/fitquest/src/main/java/com/example/mobileapp/core/auth/README.md

- Unreferenced internal/public symbols in `SupabaseAuthApi.kt`: `PasswordGrantBody`, `RefreshGrantBody`, `SignUpBody`, `SupabaseAuthApi`, `SupabaseAuthErrorDto`, `SupabaseSignUpDto`, `SupabaseTokenDto`, `SupabaseUserDto`.
- Unreferenced internal/public symbols in `SupabaseProjectUrl.kt`: `supabaseAuthBaseUrl`, `supabaseProjectRoot`, `supabaseRestBaseUrl`.

## apps/app/fitquest/src/main/java/com/example/mobileapp/core/config/README.md

- Unreferenced internal/public symbols in `SupabaseBackendConfigSource.kt`: `AppConfigRowDto`, `SupabaseConfigApi`.

## apps/app/fitquest/src/main/java/com/example/mobileapp/core/data/local/README.md

- Cited filename mismatch: `[RoomUserProfileRepository.kt:saveProfile]` — `RoomUserProfileRepository` is defined in `UserProfileRepository.kt` (`RoomUserProfileRepository.kt` does not exist).
- Cited filename mismatch: `[RoomRunSessionRepository.kt:saveSession]` — `RoomRunSessionRepository` is defined in `RunSessionRepository.kt` (`RoomRunSessionRepository.kt` does not exist).
- Cited filename mismatch: `[RoomActiveRunRepository.kt:saveActiveRun]` — `RoomActiveRunRepository` is defined in `ActiveRunRepository.kt` (`RoomActiveRunRepository.kt` does not exist).
- Cited filename mismatch: `[RoomQuestRepository.kt:recordActivity]` — `RoomQuestRepository` is defined in `QuestRepository.kt` (`RoomQuestRepository.kt` does not exist).
- Cited filename mismatch: `[RoomAchievementRepository.kt:evaluateAchievements]` — `RoomAchievementRepository` is defined in `AchievementRepository.kt` (`RoomAchievementRepository.kt` does not exist).
- Unreferenced symbols in `OwnerScope.kt`: `OWNER_LOG_TAG`, `ownerlessRefusal`.

## apps/app/fitquest/src/main/java/com/example/mobileapp/core/network/README.md

- Cited filename mismatch: `[CoachingWsMessageParser.kt:parse]` — `CoachingWsMessageParser` is defined in `CoachingWsClient.kt` (`CoachingWsMessageParser.kt` does not exist).
- Unreferenced symbol in `CoachDisplaySelector.kt`: `generatedAtSortKey`.

## Remaining 51 README.md Contracts

- No drift detected.
