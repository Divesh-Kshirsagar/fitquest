# Main Hub UI

## Overview
Hosts the authenticated root navigation container (`MainHubScreen`) using Voyager's `TabNavigator` and Material 3 `Scaffold` with a 4-item bottom `NavigationBar`.

## Interface
- `MainHubScreen : Screen` (`MainHubScreen.kt:MainHubScreen`): Voyager `Screen` hosting `HomeTab`, `LeaderboardTab`, `AchievementsTab`, and `ProfileTab`.

## Invariants
- Initializes `TabNavigator` with `HomeTab` as the default active tab (`MainHubScreen.kt:MainHubScreen`).
- Bottom navigation bar exposes `HomeTab`, `LeaderboardTab`, `AchievementsTab`, and `ProfileTab` in fixed order (`MainHubScreen.kt:MainHubScreen`).

## Side Effects
- Mutates `tabNavigator.current` when a bottom navigation item is selected (`MainHubScreen.kt:MainHubScreen`).

## Verification
- Run: `./gradlew :app:testLocalDebugUnitTest` (from `apps/app`)
