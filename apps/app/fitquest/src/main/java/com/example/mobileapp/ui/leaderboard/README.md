# Leaderboard UI

## Overview
Implements the server-backed Territory Leaderboard tab (`LeaderboardTab`), fetching rankings via `LeaderboardFetcher` and rendering loading, error/retry, empty, and ranked standings states alongside the user's division tier and rank summary.

## Interface
- `data class Contender(val name: String, val avatar: String, val hexCount: Int, val isUser: Boolean = false)` (`LeaderboardTab.kt:Contender`): UI model representing a leaderboard row.
- `LeaderboardTab : Tab` (`LeaderboardTab.kt:LeaderboardTab`): Voyager `Tab` (`index = 1u`, `title = "Rank"`) rendering the leaderboard states.

## Invariants
- Uses only server-returned leaderboard entries with no local or fake rival generation (`LeaderboardTab.kt:LeaderboardTab`).
- If `current_user_entry` is outside `leaderboard.entries`, it is appended with its server-assigned `rank` (`LeaderboardTab.kt:LeaderboardContent`).

## Side Effects
- Executes `fetcher.fetchLeaderboard()` via `produceState` keyed on `retryKey` (`LeaderboardTab.kt:LeaderboardTab`).

## Verification
- Run: `./gradlew :app:testLocalDebugUnitTest` (from `apps/app`)
