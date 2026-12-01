# Model (`core/model`)

## Overview
Core domain value types shared across FitQuest's geospatial, capture, and UI layers.

## Interface
- `GeoPoint` ([GeoPoint.kt](./GeoPoint.kt)): Immutable latitude/longitude pair (`latitude: Double`, `longitude: Double`).

## Invariants
- None

## Side Effects
- None

## Verification
- Run: `./gradlew :app:testLocalDebugUnitTest` (from `apps/app`)
