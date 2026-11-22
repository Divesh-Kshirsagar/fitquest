# Feature Sprint Requirements: Full Local Frontend Experience

## Branch Scope
This sprint focuses exclusively on completing the frontend application as a standalone, rich, and responsive gamified fitness game using local device persistence (Room DB + Preferences). Backend integration and the social Friends feature are explicitly out of scope for this sprint.

---

## 1. Onboarding & Identity Flow
- **R1.1 Feature Intro Pager:** 3 interactive onboarding slides explaining:
  1. *Walk & Explore:* Physical steps map to real-world movement.
  2. *Conquer Hexagons:* Uber H3 spatial grid partitions the world into capture zones.
  3. *Level Up & Defend:* Earn XP, unlock badges, and build daily streaks.
- **R1.2 Pre-Permission Explainer:** Clear visual cards explaining why Location (`ACCESS_FINE_LOCATION`) and Physical Activity (`ACTIVITY_RECOGNITION`) permissions are needed before triggering system dialogs.
- **R1.3 Profile Creation:** User inputs codename/username, selects an avatar (from preset runner avatars), and sets daily step goals (e.g., 6,000 / 8,000 / 10,000 / custom).
- **R1.4 Onboarding State Persistence:** Onboarding is only shown once; subsequent app launches route directly to the Main Hub.

---

## 2. Home Dashboard (`HomeTab.kt`)
- **R2.1 Daily Step & Activity Ring:** Dynamic progress arc tracking today's steps against the user's daily goal, displaying calculated active calories (~0.04 kcal/step) and distance (~0.75 m/step).
- **R2.2 Territory Dominance Card:** Total captured hexes count, today's newly claimed hexes, and total conquered area (in m² / km²).
- **R2.3 Daily Quests:** 3 auto-generated daily challenges (e.g. *"Walk 5,000 Steps"*, *"Capture 3 New Hexes"*, *"Complete a 15-Minute Walk"*), with live progress bars, XP rewards, and claimable state.
- **R2.4 Quick Start Capture CTA:** Prominent floating/featured button to launch `CurrentRunScreen`.
- **R2.5 Recent Sessions Carousel:** Visual history of recent run/walk sessions with timestamp, duration, steps, and conquered hexes.

---

## 3. Enhanced Run & Post-Run Experience (`CurrentRunScreen.kt`)
- **R3.1 Active Session HUD:**
  - Live session timer (HH:MM:SS format).
  - Real-time step counter & estimated distance (km).
  - Current Hex ID & defense score accumulation indicator.
  - Total session hexes conquered counter.
- **R3.2 Session Controls:** Toggle start, pause, resume, and finish.
- **R3.3 Post-Run Victory Modal / Summary Dialog:**
  - Shows total session steps, elapsed duration, distance (km), active calories burned, and total hexes captured.
  - Displays earned XP breakdown (e.g., +50 XP per new hex, +10 XP per defended hex, +1 XP per 100 steps).
  - Automatically records the session in local Room database and triggers profile XP/level updates.

---

## 4. Leaderboard & Territory Rankings (`LeaderboardTab.kt`)
- **R4.1 District / League Tiers:** Tier progression system based on total hexes conquered (e.g. *Novice Scout*, *District Pioneer*, *Urban Conqueror*, *Regional Sovereign*, *Hex Master*).
- **R4.2 Simulated Local Champions Leaderboard:** Local district ranking table with AI contender personas showing step counts and controlled territory, giving competitive single-player feedback.

---

## 5. Profile & Achievements Tab (`ProfileTab.kt`)
- **R5.1 Profile Header & Level Progress:** User avatar, codename, current level (e.g., Level 5), current XP, XP required for next level, and streak flame badge.
- **R5.2 Lifetime Stats Grid:** Total lifetime steps, total distance covered, total territories owned, total runs completed, best daily step record, longest streak.
- **R5.3 Territory Vault:** Interactive list of conquered hexes with coordinates and step investment.
- **R5.4 Achievement Badges:** 8+ unlockable badges across Conquest, Endurance, and Streak categories with progress trackers.
- **R5.5 Settings & Dev Tools Dialog:** Allow editing daily step goals, resetting local data for testing, and quick toggles for Dev Location/Step Simulators.

---

## 6. Local Offline Persistence Layer
- **R6.1 User Profile Entity & DAO:** Full profile state (username, avatar, goals, level, XP, streaks, onboarding state).
- **R6.2 Run Session Entity & DAO:** Historical run logs (duration, steps, distance, calories, captured hexes list, XP).
- **R6.3 Daily Quests Entity & DAO:** Local dynamic quests generated per calendar day with progress tracking.
- **R6.4 Achievement Entity & DAO:** Milestone tracking evaluated after each run session.

---

# Branch Requirements: Runtime-Configurable Backend URL (2026-10-14)

Derived from the owner-approved Gate A design. Acceptance criteria, in the owner's words
and the design's terms.

- **R7.1 Runtime resolution.** A `railway` build resolves its backend base URL at runtime; changing it
  must not require rebuilding or redistributing the APK.
- **R7.2 Separately-sourced configuration.** The value lives in a Supabase configuration source that is
  separate from user and session tables, and is read with the publishable anon key only — never a
  service-role key, and with no user bearer token on that request.
- **R7.3 Validation.** https is enforced where the build forbids cleartext; the host must match an
  allowlist compiled into the APK; userinfo, query, fragment and non-default ports are refused. A
  refused value is ignored and the previous value stays in force.
- **R7.4 No unrelated fallback.** The app never falls back to a development server or to any host other
  than the cached last-known-good and the compiled default.
- **R7.5 Ordering.** Configuration is obtained before the backend API can be used, with no circular
  dependency on the session or on the backend itself.
- **R7.6 One URL for both transports.** HTTP and WebSocket use the same resolved value.
- **R7.7 Caching.** The last known-good URL is cached locally (device state, not account state) and is
  used when the remote source is unavailable.
- **R7.8 Preserved behaviour.** JWT auth, token refresh, account isolation and the fail-closed
  account-scope guards are unchanged; both the `local` and `railway` flavours still build.
- **R7.9 Tests.** Focused unit tests cover URL validation, fetch failures, the cached configuration,
  remote URL changes, and HTTP/WebSocket consistency.
- **R7.10 The configuration source is migration-managed (Gate D, 2026-10-14).** The table behind
  R7.2 is created by a tracked Alembic revision (`0005`), not by hand, and the migration runs on
  both PostgreSQL and SQLite with every PostgreSQL-only statement guarded. It grants clients read
  access only — RLS enabled, a single `FOR SELECT` policy for `anon`/`authenticated`, and no
  INSERT/UPDATE/DELETE policy or privilege — enforces an `https://` prefix, seeds
  `backend_base_url` without overwriting an existing value, and changes no other table.
- **R7.11 Release builds stay inert (unchanged by Gate D).** `REMOTE_CONFIG_ENABLED_IN_RELEASE`
  remains `false`: no release build honours the remote value until device verification is complete.

# Branch Requirements: Final Thesis NFT Revision (2026-11-16)

- **R8.1 Preserve the reproducible baseline.** Commit `3d15a3d61e5f4b0f80e7af35da776bb348c79d5b` remains the audited application baseline and is not rewritten to include post-baseline NFT work.
- **R8.2 Classify the source conflict.** SIWE, PostgreSQL linked-wallet/applied-skin storage and captured-cell cosmetic skins are author-confirmed supplemental implementation because the inspected Android/FastAPI source does not contain the bridge.
- **R8.3 Preserve optionality.** NFT skins have no effect on territory, XP or fitness data, and essential fitness functionality does not require cryptocurrency, NFT purchase or public-wallet disclosure.
- **R8.4 Keep marketplace claims bounded.** Document source-described routes, contracts, addresses and mint flow without claiming deployment, live transactions, a live subgraph or a passing Foundry suite.
- **R8.5 Preserve Word quality.** The final DOCX remains editable and retains institutional page setup, styles, page numbering, captions, fields, title/front matter and appendix structure; the final PDF must be exported from that DOCX and visually audited.
- **R8.6 Do not alter application behavior.** This task changes thesis/report/protocol files only and runs no blockchain transaction or deployment operation.

# Branch Requirements: Final Camera-Ready Paper Audit (2026-11-22)

- **R9.1 Evidence hierarchy.** Current application source and stored reproducible experiment artifacts govern implementation and numeric claims; author confirmation may support supplemental implementation wording but not independent test/deployment claims.
- **R9.2 NFT classification.** The separate marketplace source may be described as implementing ERC-721 ownership/metadata retrieval. SIWE linking, PostgreSQL linked-wallet/applied-skin persistence, and captured-cell artwork must be labelled author-reported supplemental implementation until inspectable source/runtime evidence is supplied.
- **R9.3 Scientific integrity.** The stored XGBoost metrics may be reported only with synthetic-data qualification and disclosure that validation target windows overlap the first three test dates because there is no validation/test embargo.
- **R9.4 Scope implementation claims.** Territory transitions are the run-sync state machine, not the only API mutation path; coaching grounding and output validation must not be overstated.
- **R9.5 Template and deliverables.** The final DOCX/PDF must be A4, two-column, within the documented eight-page maximum, visually inspected page by page, and accompanied by editable TeX and a verification report.
- **R9.6 No application or infrastructure mutation.** This paper task changes manuscript/report/protocol files only and performs no database write, deploy, blockchain transaction, provider call, or product behavior change.
