# Achievements UI

## Overview
Renders the Badges & Trophies tab in the main navigation hub, displaying unlocked milestone counts, category filter chips (`ALL`, `CONQUEST`, `ENDURANCE`, `STREAK`), and per-achievement progress cards backed by `AchievementRepository`.

## Interface
- `AchievementsTab : Tab` (`AchievementsTab.kt:AchievementsTab`): Voyager `Tab` (`index = 2u`, `title = "Trophies"`) providing `options` and `Content()`.

## Invariants
- `AchievementsTab.Content()` injects `AchievementRepository` via Koin (`AchievementsTab.kt:AchievementsTab`).
- Progress bar fraction is clamped to `[0f, 1f]` via `(currentProgress.toFloat() / maxProgress.toFloat()).coerceIn(0f, 1f)` (`AchievementsTab.kt:AchievementCard`).

## Side Effects
- Calls `achievementRepo.ensureDefaultAchievements()` on composition via `LaunchedEffect(Unit)` (`AchievementsTab.kt:AchievementsTab`).
- Collects `achievementRepo.observeAchievements()` as Compose state (`AchievementsTab.kt:AchievementsTab`).

## Verification
- Run: `./gradlew :app:testLocalDebugUnitTest` (from `apps/app`)
