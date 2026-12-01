# Permissions (`core/permissions`)

## Overview
Runtime permission manifest and check helper for location, activity recognition, and foreground-service notifications.

## Interface
- `PermissionManager` ([PermissionManager.kt](./PermissionManager.kt)): Exposes `REQUIRED_PERMISSIONS: Array<String>` and `hasAllPermissions(context): Boolean`.

## Invariants
- `[PermissionManager.kt:REQUIRED_PERMISSIONS]`: Always requires `ACCESS_FINE_LOCATION` and `ACCESS_COARSE_LOCATION`; conditionally adds `ACTIVITY_RECOGNITION` on API 29+ (`Q`) and `POST_NOTIFICATIONS` on API 33+ (`TIRAMISU`).

## Side Effects
- None

## Verification
- Run: `./gradlew :app:testLocalDebugUnitTest` (from `apps/app`)
