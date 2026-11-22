# Implementation Plan: Offline Frontend Sprint

## 1. Local Database & Domain Persistence Layer
- [x] Create `UserProfileEntity`, `RunSessionEntity`, `DailyQuestEntity`, and `AchievementEntity`
- [x] Create DAOs: `UserDao`, `RunSessionDao`, `QuestDao`, `AchievementDao`
- [x] Update `FitQuestDatabase` to version 2 with all entities and DAOs
- [x] Implement `UserProfileRepository`, `RunSessionRepository`, `QuestRepository`, `AchievementRepository`
- [x] Wire repositories into Koin `AppModule.kt`

## 2. Onboarding & Profile Setup Flow
- [x] Build interactive Onboarding carousel (`OnboardingScreen.kt` with 3 feature slides)
- [x] Build Permission explainer step
- [x] Build Profile Setup step with avatar picker, codename input, daily step goal chips
- [x] Update `MainActivity.kt` router to check `isOnboardingCompleted` and route dynamically

## 3. Home Dashboard (`HomeTab.kt`)
- [x] Build circular daily activity card (steps, goal, calories, distance)
- [x] Build Territory Dominance banner (hex count, area covered km²)
- [x] Build Daily Quests list card with progress and XP reward display
- [x] Build Recent Sessions list with visual summaries
- [x] Connect with Room repository reactive flows

## 4. Enhanced Run & Post-Run Experience (`CurrentRunScreen.kt`)
- [x] Add live HUD metrics (formatted timer `HH:MM:SS`, distance km, live steps, current hex, session captured hexes)
- [x] Add Pause / Resume / Stop session controls
- [x] Build Post-Run Victory Dialog showing XP gain, captured hexes breakdown, calories, and persistence
- [x] Update `CaptureScreenModel.kt` to trigger level/XP gains, quest progress updates, and achievement unlocks upon run completion

## 5. Leaderboard & District Rankings (`LeaderboardTab.kt`)
- [x] Build District Tier progression card (Novice -> Scout -> Pioneer -> Sovereign -> Hex Master)
- [x] Build simulated Local Champions leaderboard table with active player ranking and score

## 6. Profile, Achievements & Settings (`ProfileTab.kt` & `AchievementsTab.kt`)
- [x] Build Profile Header with Avatar, Codename, Level, XP bar, Streak badge
- [x] Build Lifetime Stats matrix (Hexes, Steps, Distance, Calories, Longest Streak)
- [x] Build Achievement Badges tab (`AchievementsTab.kt`) with category filters and progress bars
- [x] Build Territory Vault list displaying owned hexes
- [x] Build Settings / Edit Profile Dialog with avatar picker and codename changes

## 7. Verification & Testing
- [x] Run `./gradlew :app:test` to ensure all tests pass (57 tasks executed successfully)
- [x] Verify clean app compilation and zero stub states
- [x] Update ledger and architecture decision records

---

# Branch Todos: Runtime-Configurable Backend URL (2026-10-14)

Implementation is complete and verified locally; these are the steps that were
deliberately left for owner approval (Gate D — no Supabase objects, migrations,
commits, pushes or deploys were performed).

- [x] Design approved (Gate A) and implemented (Gate B): `core/config/`, the request
      rewriter, `CoachingWsClient.urlProvider`, DI + startup wiring, per-flavour build fields.
- [x] Gate C verification: `:app:testLocalDebugUnitTest` and `:app:testRailwayDebugUnitTest`
      both 396 passed / 0 failed; `:app:assembleRailwayDebug` BUILD SUCCESSFUL.
- [x] Mechanism chosen and the schema written (Gate D, 2026-10-14): **Alembic migration**, not the
      dashboard — `apps/api/alembic/versions/0005_app_config.py` (`down_revision = "0004"`) with the
      reviewed schema, the HTTPS-prefix CHECK, the seed row, and the PostgreSQL-only RLS / policy /
      REVOKE+GRANT steps. SQLite-compatible, pinned by `apps/api/tests/test_migration_0005.py`
      (2 tests, green) plus the 4 existing tests that run `upgrade head` / `downgrade base`.
- [ ] **Apply migration `0005` to the Supabase database** and run the verification queries in
      `docs/docs/config/0002-app-config-table.md` (rows, RLS, exactly one SELECT policy, SELECT-only
      privileges for `anon`/`authenticated`, the REST read returning the array). Not applied to any
      database yet: the target is still at `0004` and `public.app_config` does not exist.
- [ ] Device-verify a live override on a `railway` debug build: the app adopts it, the
      REST interceptor and the coaching socket both follow it, and an invalid value is ignored
      while the previous host stays in force.
- [ ] Flip `REMOTE_CONFIG_ENABLED_IN_RELEASE` in `AppModule.kt` to `true` so release builds
      honour the remote value.
- [ ] Commit the working tree (refused under Gate D; AGENTS.md §6 requires a commit per change).

# Branch Todos: Final Thesis NFT Revision (2026-11-16)

- [x] Inventory the thesis, template, guide, resolution, architecture, marketplace source, application source and available visuals.
- [x] Preserve the selected source thesis and revise a separate editable DOCX.
- [x] Apply guide items C-01–C-42 with the audited-baseline/supplemental-evidence distinction.
- [x] Add the NFT authority, wallet/skin state, marketplace and appendix material without fabricating absent implementation details.
- [x] Refresh Word fields, export the PDF, validate OOXML structure, render all pages and inspect the result.
- [x] Create the revision report and update the cumulative review log.
- [ ] Replace remaining institutional placeholders and obtain department approval before official submission.

# Branch Todos: Final Camera-Ready Paper Audit (2026-11-22)

- [x] Audit the current paper, official template text, latest thesis decisions, core implementation, marketplace source, and stored experiment artifacts.
- [x] Correct the NFT/wallet evidence boundary: marketplace source verified; SIWE, PostgreSQL applied-skin state, and captured-cell rendering remain author-reported supplemental implementation.
- [x] Correct the temporal-evaluation description by disclosing the missing validation/test embargo and overlapping target windows.
- [x] Narrow territory and coaching claims to the implemented paths and disclose material limitations.
- [x] Add and verify SIWE/IPFS references; confirm every bibliography entry is cited.
- [x] Regenerate the DOCX and PDF, validate A4/template/page-limit/package integrity, and visually inspect all six PDF pages.
- [ ] Submitting authors must confirm the venue portal requirements, author metadata, and required submission forms before upload.
