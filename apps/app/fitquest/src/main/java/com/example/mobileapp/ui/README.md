# UI

## Overview
Jetpack Compose presentation layer for FitQuest, organized by Voyager screens, bottom-navigation tabs, and Material 3 theme definitions.

## Subdirectories & Boundaries
- `achievements`: [`./achievements/README.md`](./achievements/README.md) - Badges & Trophies tab displaying unlocked milestones and category-filtered achievement progress.
- `auth`: [`./auth/README.md`](./auth/README.md) - Welcome, Supabase sign-in/sign-up screens, signup validation, and 4-step onboarding flow.
- `capture`: [`./capture/README.md`](./capture/README.md) - Live territory-capture run screen with permission gate, MapLibre hex layers, recovery prompt, and summary dialog.
- `friends`: [`./friends/README.md`](./friends/README.md) - Out-of-scope placeholder tab delegating to `AchievementsTab`.
- `home`: [`./home/README.md`](./home/README.md) - Home dashboard tab with daily run-step progress, AI/rules coach card, territory summary, quests, and recent runs.
- `leaderboard`: [`./leaderboard/README.md`](./leaderboard/README.md) - Server-backed Territory Leaderboard tab with division tier and ranked standings.
- `main`: [`./main/README.md`](./main/README.md) - Root authenticated `MainHubScreen` hosting the 4-tab Voyager `TabNavigator`.
- `profile`: [`./profile/README.md`](./profile/README.md) - Explorer Profile tab with level progress, career stats, daily goal picker, territory vault, profile editor, and sign-out.
- `theme`: [`./theme/README.md`](./theme/README.md) - Material 3 color tokens, typography scale, and `MobileAppTheme` composable.
