# Profile UI

## Overview
Implements the Explorer Profile tab (`ProfileTab`), displaying the user's level/XP progress, career statistics matrix, daily step target selector, captured territory vault (top 10 hexes), profile editor dialog, and sign-out confirmation flow.

## Interface
- `ProfileTab : Tab` (`ProfileTab.kt:ProfileTab`): Voyager `Tab` (`index = 3u`, `title = "Profile"`) rendering profile, stats, settings, and account sign-out controls.

## Invariants
- Level progress bar computes `xpInCurrentLevel = profile.xp % 250` over a 250 XP level window (`ProfileTab.kt:ProfileHeroCard`).
- `TerritoryVaultSection` displays at most the first 10 entries from `capturedHexes` (`ProfileTab.kt:TerritoryVaultSection`).
- Signing out calls `authSession.signOut()` without navigating directly; `MainActivity` observes the session state and handles routing to login (`ProfileTab.kt:ProfileTab`).

## Side Effects
- Observes reactive flows from `UserProfileRepository`, `HexRepository`, and `RunSessionRepository` (`ProfileTab.kt:ProfileTab`).
- Persists daily goal changes via `userProfileRepo.updateDailyGoal` and profile edits via `userProfileRepo.saveProfile` (`ProfileTab.kt:ProfileTab`).
- Clears the active authentication session via `authSession.signOut()` on confirmation (`ProfileTab.kt:ProfileTab`).

## Verification
- Run: `./gradlew :app:testLocalDebugUnitTest` (from `apps/app`)
