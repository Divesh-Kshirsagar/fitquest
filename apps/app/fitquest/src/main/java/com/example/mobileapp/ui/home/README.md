# Home UI

## Overview
Implements the Home dashboard tab (`HomeTab`) in the main hub, displaying the explorer header, daily run-step progress, a "Start Run" banner pushing `CurrentRunScreen`, a two-part Coach card (rules-engine recommendation and freshness-selected AI advice), territory dominance summary, daily quests, and recent run sessions.

## Interface
- `HomeTab : Tab` (`HomeTab.kt:HomeTab`): Voyager `Tab` (`index = 0u`, `title = "Home"`) rendering the scrollable dashboard.

## Invariants
- Today's step count is computed across all local sessions via `DailyActivitySnapshotBuilder.daySteps(allSessions, System.currentTimeMillis())` rather than the `LIMIT 3` recent-sessions query, keeping Home consistent with backend telemetry (`HomeTab.kt:HomeTab`).
- The AI coach section selects between `LiveCoachStore` and `CoachCache` via `CoachDisplaySelector.select(livePush, pullAiOutcome)` and renders independently of the rules-engine `RecommendationFetcher` outcome (`HomeTab.kt:HomeTab`, `HomeTab.kt:CoachCard`).
- Retrieval internals (scores, query text, sources) are never surfaced in `CoachCard`; only user-facing message text and a grounded/general-guidance indicator are shown (`HomeTab.kt:CoachCard`).

## Side Effects
- Calls `questRepo.ensureTodayQuests()` and `coachCache.ensureLoaded()` on composition via `LaunchedEffect(Unit)` (`HomeTab.kt:HomeTab`).
- Fetches rules-engine recommendations via `recommendationFetcher.fetchRecommendation()` and triggers manual AI coach refreshes via `coachCache.refresh()` (`HomeTab.kt:HomeTab`).
- Observes reactive flows from `UserProfileRepository`, `QuestRepository`, `RunSessionRepository`, `HexRepository`, `CoachCache`, and `LiveCoachStore` (`HomeTab.kt:HomeTab`).
- Pushes `CurrentRunScreen` onto the root Voyager navigator when "Start Run" is tapped (`HomeTab.kt:HomeTab`).

## Verification
- Run: `./gradlew :app:testLocalDebugUnitTest` (from `apps/app`)
