# Friends UI

## Overview
Placeholder Voyager tab for the Friends feature, which is out of scope for the offline sprint and currently delegates its content directly to `AchievementsTab`.

## Interface
- `FriendsTab : Tab` (`FriendsTab.kt:FriendsTab`): Voyager `Tab` (`index = 2u`, `title = "Trophies"`) whose `Content()` delegates to `AchievementsTab.Content()`.

## Invariants
- `FriendsTab.Content()` delegates directly to `AchievementsTab.Content()` (`FriendsTab.kt:FriendsTab`).

## Side Effects
- Inherits side effects from `AchievementsTab.Content()` (`FriendsTab.kt:FriendsTab`).

## Verification
- Run: `./gradlew :app:testLocalDebugUnitTest` (from `apps/app`)
