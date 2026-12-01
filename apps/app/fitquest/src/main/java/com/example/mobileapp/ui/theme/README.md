# Theme UI

## Overview
Defines the Material 3 design system tokens and theme wrapper for FitQuest, including base color palette constants, typography scale, and dynamic/light/dark color scheme selection.

## Interface
- `val Purple80`, `val PurpleGrey80`, `val Pink80`, `val Purple40`, `val PurpleGrey40`, `val Pink40` (`Color.kt`): Material 3 color palette constants.
- `val Typography` (`Type.kt:Typography`): Material 3 `Typography` configuration.
- `MobileAppTheme(darkTheme: Boolean = isSystemInDarkTheme(), dynamicColor: Boolean = true, content: @Composable () -> Unit)` (`Theme.kt:MobileAppTheme`): Root `@Composable` theme wrapper applying `MaterialTheme`.

## Invariants
- Dynamic color schemes are used only when `dynamicColor` is true and `Build.VERSION.SDK_INT >= Build.VERSION_CODES.S`; otherwise falls back to `DarkColorScheme` or `LightColorScheme` (`Theme.kt:MobileAppTheme`).

## Side Effects
- None.

## Verification
- Run: `./gradlew :app:testLocalDebugUnitTest` (from `apps/app`)
